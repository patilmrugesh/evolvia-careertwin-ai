/**
 * Central API client for Evolvia.
 *
 * Security & resilience design:
 * - The JWT access token is held strictly in module memory (never localStorage
 *   or sessionStorage) to eliminate XSS token-exfiltration via Web Storage.
 * - Page refresh restores the access token via the HttpOnly refresh cookie.
 * - Safe/idempotent reads (GET/HEAD/OPTIONS) use bounded retries with backoff
 *   for transient 502/503/504 cold-start responses.
 * - Non-idempotent writes (POST/PUT/PATCH/DELETE) are never blindly retried.
 */

import {
  ApiError,
  type ApiErrorResponse,
  type AssessmentAttempt,
  type AssessmentCoverage,
  type AssessmentHistoryItem,
  type AssessmentResult,
  type AssessmentScopeType,
  type CareerRole,
  type HealthResponse,
  type LoginRequest,
  type LoginResponse,
  type ProfileRequest,
  type ProfileResponse,
  type RecommendationsResponse,
  type RegisterRequest,
  type RegisterResponse,
  type SkillGapAnalysisResponse,
  type StartAssessmentRequest,
  type SubmitAssessmentRequest,
} from '../types/api.ts'

const BASE_URL = import.meta.env?.VITE_API_BASE_URL ?? ''

export const SERVER_WAKING_MESSAGE =
  'Evolvia is waking up. Our server may take a minute to start. Please try again shortly.'

const TRANSIENT_GATEWAY_STATUSES = new Set([502, 503, 504])
const SAFE_RETRY_METHODS = new Set(['GET', 'HEAD', 'OPTIONS'])
const RETRY_DELAYS_MS = [1500, 3000]

function sleep(ms: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

export interface RefreshAttemptResult {
  session: LoginResponse | null
  transientFailure: boolean
}

let accessToken: string | null = null
let unauthorizedHandler: (() => void) | null = null
let refreshInFlight: Promise<RefreshAttemptResult> | null = null

export function setAccessToken(token: string | null): void {
  accessToken = token
}

export function getAccessToken(): string | null {
  return accessToken
}

export function setUnauthorizedHandler(handler: (() => void) | null): void {
  unauthorizedHandler = handler
}

async function executeRefreshRequest(): Promise<RefreshAttemptResult> {
  for (let attempt = 0; attempt <= 1; attempt++) {
    const controller = new AbortController()
    const timeoutId = setTimeout(() => controller.abort(), 60_000)
    try {
      const response = await fetch(`${BASE_URL}/api/v1/auth/refresh`, {
        method: 'POST',
        credentials: 'include',
        signal: controller.signal,
        headers: {
          'Content-Type': 'application/json',
          Accept: 'application/json',
          'X-Requested-With': 'XMLHttpRequest',
        },
      })
      if (TRANSIENT_GATEWAY_STATUSES.has(response.status)) {
        if (attempt === 0) {
          await sleep(1500)
          continue
        }
        return { session: null, transientFailure: true }
      }
      if (response.status >= 500) {
        return { session: null, transientFailure: true }
      }
      if (!response.ok) {
        accessToken = null
        return { session: null, transientFailure: false }
      }
      const data = (await response.json()) as LoginResponse
      accessToken = data.accessToken
      if (typeof BroadcastChannel !== 'undefined') {
        const ch = new BroadcastChannel('evolvia-auth')
        ch.postMessage({ type: 'SESSION_REFRESHED', accessToken: data.accessToken, email: data.email ?? null })
        ch.close()
      }
      return { session: data, transientFailure: false }
    } catch {
      if (attempt === 0) {
        await sleep(1500)
        continue
      }
      return { session: null, transientFailure: true }
    } finally {
      clearTimeout(timeoutId)
    }
  }
  return { session: null, transientFailure: true }
}

/**
 * Single-flight + cross-tab coordinated refresh token exchange using the HttpOnly refresh cookie.
 * Distinguishes transient cold-start/network failures from invalid refresh credentials.
 */
export async function refreshAccessToken(): Promise<RefreshAttemptResult> {
  if (refreshInFlight) {
    return refreshInFlight
  }

  const tokenBeforeLock = accessToken

  refreshInFlight = (async (): Promise<RefreshAttemptResult> => {
    if (typeof navigator !== 'undefined' && 'locks' in navigator && navigator.locks) {
      return navigator.locks.request('evolvia-refresh-lock', async () => {
        if (accessToken && accessToken !== tokenBeforeLock) {
          return { session: { accessToken, tokenType: 'Bearer', expiresIn: 900 }, transientFailure: false }
        }
        return executeRefreshRequest()
      })
    }
    return executeRefreshRequest()
  })().finally(() => {
    refreshInFlight = null
  })

  return refreshInFlight
}

async function request<T>(
  path: string,
  options: RequestInit = {},
  requiresAuth = false,
  isRetry = false
): Promise<T> {
  const url = `${BASE_URL}${path}`
  const method = (options.method ?? 'GET').toUpperCase()
  const canRetryTransient = SAFE_RETRY_METHODS.has(method)
  const maxAttempts = canRetryTransient ? RETRY_DELAYS_MS.length + 1 : 1

  const headers = new Headers(options.headers)
  headers.set('Content-Type', 'application/json')
  headers.set('Accept', 'application/json')

  if (requiresAuth && accessToken) {
    headers.set('Authorization', `Bearer ${accessToken}`)
  }

  let response: Response | null = null

  for (let attempt = 0; attempt < maxAttempts; attempt++) {
    const controller = new AbortController()
    const timeoutId = setTimeout(() => controller.abort(), 60_000)

    try {
      response = await fetch(url, { ...options, headers, signal: options.signal ?? controller.signal })
    } catch (err) {
      clearTimeout(timeoutId)
      const isAbort = err instanceof DOMException && err.name === 'AbortError'
      if (!isAbort && attempt + 1 < maxAttempts) {
        await sleep(RETRY_DELAYS_MS[attempt])
        continue
      }
      throw new ApiError({
        status: isAbort ? 504 : 503,
        code: isAbort ? 'REQUEST_TIMEOUT' : 'NETWORK_UNAVAILABLE',
        message: SERVER_WAKING_MESSAGE,
        isTransient: true,
      })
    } finally {
      clearTimeout(timeoutId)
    }

    if (TRANSIENT_GATEWAY_STATUSES.has(response.status)) {
      if (attempt + 1 < maxAttempts) {
        await sleep(RETRY_DELAYS_MS[attempt])
        continue
      }
      throw new ApiError({
        status: response.status,
        code: 'SERVER_WAKING_UP',
        message: SERVER_WAKING_MESSAGE,
        isTransient: true,
      })
    }

    break
  }

  if (!response) {
    throw new ApiError({
      status: 503,
      code: 'SERVER_WAKING_UP',
      message: SERVER_WAKING_MESSAGE,
      isTransient: true,
    })
  }

  if (response.status === 401 && requiresAuth && !isRetry) {
    const { session, transientFailure } = await refreshAccessToken()
    if (session) {
      return request<T>(path, options, requiresAuth, true)
    }
    if (transientFailure) {
      throw new ApiError({
        status: 503,
        code: 'BACKEND_UNAVAILABLE',
        message: SERVER_WAKING_MESSAGE,
        isTransient: true,
      })
    }
    if (unauthorizedHandler) {
      unauthorizedHandler()
    }
  } else if (response.status === 401 && requiresAuth && unauthorizedHandler) {
    unauthorizedHandler()
  }

  if (!response.ok) {
    let errorBody: ApiErrorResponse
    try {
      errorBody = (await response.json()) as ApiErrorResponse
    } catch {
      errorBody = {
        status: response.status,
        code: 'UNKNOWN_ERROR',
        message: `HTTP ${response.status} ${response.statusText}`,
      }
    }
    throw new ApiError(errorBody)
  }

  const contentType = response.headers.get('Content-Type') ?? ''
  if (!contentType.includes('application/json')) {
    return undefined as T
  }

  return response.json() as Promise<T>
}

// ── Health ────────────────────────────────────────────────────────────────

export async function fetchHealth(): Promise<HealthResponse> {
  return request<HealthResponse>('/actuator/health')
}

// ── Auth ──────────────────────────────────────────────────────────────────

export async function registerUser(payload: RegisterRequest): Promise<RegisterResponse> {
  return request<RegisterResponse>('/api/v1/auth/register', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export async function loginUser(payload: LoginRequest): Promise<LoginResponse> {
  return request<LoginResponse>('/api/v1/auth/login', {
    method: 'POST',
    credentials: 'include',
    body: JSON.stringify(payload),
  })
}

export async function logoutUser(): Promise<void> {
  await fetch(`${BASE_URL}/api/v1/auth/logout`, {
    method: 'POST',
    credentials: 'include',
    headers: {
      'X-Requested-With': 'XMLHttpRequest',
    },
  })
}

// ── Profile ───────────────────────────────────────────────────────────────

export async function fetchProfile(): Promise<ProfileResponse> {
  return request<ProfileResponse>('/api/v1/profile', { method: 'GET' }, true)
}

export async function saveProfile(payload: ProfileRequest): Promise<ProfileResponse> {
  return request<ProfileResponse>(
    '/api/v1/profile',
    {
      method: 'PUT',
      body: JSON.stringify(payload),
    },
    true
  )
}

// ── Careers & Assessments (V0.3) ──────────────────────────────────────────

export async function fetchCareers(): Promise<CareerRole[]> {
  return request<CareerRole[]>('/api/v1/careers', { method: 'GET' }, true)
}

export async function fetchAssessmentCoverage(
  scopeType: AssessmentScopeType,
  scopeId?: string | null
): Promise<AssessmentCoverage> {
  const params = new URLSearchParams({ scopeType })
  if (scopeId) {
    params.set('scopeId', scopeId)
  }
  return request<AssessmentCoverage>(`/api/v1/assessments/coverage?${params.toString()}`, {}, true)
}

export async function startAssessment(
  payload: string | null | StartAssessmentRequest
): Promise<AssessmentAttempt> {
  const body =
    typeof payload === 'object' && payload !== null ? payload : { roleId: payload }
  return request<AssessmentAttempt>(
    '/api/v1/assessments/start',
    {
      method: 'POST',
      body: JSON.stringify(body),
    },
    true
  )
}

export async function fetchAssessmentAttempt(attemptId: string): Promise<AssessmentAttempt> {
  return request<AssessmentAttempt>(`/api/v1/assessments/${attemptId}`, { method: 'GET' }, true)
}

export async function submitAssessment(
  payload: SubmitAssessmentRequest
): Promise<AssessmentResult> {
  return request<AssessmentResult>(
    '/api/v1/assessments/submit',
    {
      method: 'POST',
      body: JSON.stringify(payload),
    },
    true
  )
}

export async function fetchAssessmentResults(attemptId: string): Promise<AssessmentResult> {
  return request<AssessmentResult>(
    `/api/v1/assessments/${attemptId}/results`,
    { method: 'GET' },
    true
  )
}

export async function fetchAssessmentHistory(): Promise<AssessmentHistoryItem[]> {
  return request<AssessmentHistoryItem[]>('/api/v1/assessments', { method: 'GET' }, true)
}

// ── Career Intelligence & Skill Gaps (V0.4) ───────────────────────────────

export async function fetchRecommendations(): Promise<RecommendationsResponse> {
  return request<RecommendationsResponse>('/api/v1/recommendations', { method: 'GET' }, true)
}

export async function fetchSkillGaps(roleId: string): Promise<SkillGapAnalysisResponse> {
  return request<SkillGapAnalysisResponse>(`/api/v1/skill-gaps/${roleId}`, { method: 'GET' }, true)
}

// ── Roadmap & Integrated Dashboard (V0.5) ─────────────────────────────────

export async function generateRoadmap(payload: import('@/types/api').GenerateRoadmapRequest): Promise<import('@/types/api').RoadmapDetail> {
  return request<import('@/types/api').RoadmapDetail>(
    '/api/v1/roadmaps',
    {
      method: 'POST',
      body: JSON.stringify(payload),
    },
    true
  )
}

export async function fetchRoadmaps(): Promise<import('@/types/api').RoadmapSummary[]> {
  return request<import('@/types/api').RoadmapSummary[]>('/api/v1/roadmaps', { method: 'GET' }, true)
}

export async function fetchRoadmap(roadmapId: string): Promise<import('@/types/api').RoadmapDetail> {
  return request<import('@/types/api').RoadmapDetail>(`/api/v1/roadmaps/${roadmapId}`, { method: 'GET' }, true)
}

export async function updateTaskStatus(
  roadmapId: string,
  itemId: string,
  payload: import('@/types/api').UpdateTaskStatusRequest
): Promise<import('@/types/api').RoadmapItem> {
  return request<import('@/types/api').RoadmapItem>(
    `/api/v1/roadmaps/${roadmapId}/items/${itemId}`,
    {
      method: 'PATCH',
      body: JSON.stringify(payload),
    },
    true
  )
}

export async function fetchLearningPrompt(
  roadmapId: string,
  skillId: string
): Promise<import('@/types/api').LearningPromptResponse> {
  return request<import('@/types/api').LearningPromptResponse>(
    `/api/v1/roadmaps/${roadmapId}/prompts/${skillId}`,
    { method: 'GET' },
    true
  )
}

export async function regenerateRoadmap(roadmapId: string): Promise<import('@/types/api').RoadmapDetail> {
  return request<import('@/types/api').RoadmapDetail>(
    `/api/v1/roadmaps/${roadmapId}/regenerate`,
    { method: 'POST' },
    true
  )
}

export async function fetchDashboard(): Promise<import('@/types/api').DashboardResponse> {
  return request<import('@/types/api').DashboardResponse>('/api/v1/dashboard', { method: 'GET' }, true)
}

// ── Skill Taxonomy & Prerequisite DAG (V1.1) ─────────────────────────────

export async function fetchSkills(): Promise<import('@/types/api').SkillSummary[]> {
  return request<import('@/types/api').SkillSummary[]>('/api/v1/skills', { method: 'GET' }, true)
}

export async function fetchSkillTaxonomy(skillId: string): Promise<import('@/types/api').SkillTaxonomy> {
  return request<import('@/types/api').SkillTaxonomy>(`/api/v1/skills/${skillId}/taxonomy`, { method: 'GET' }, true)
}

export async function fetchTopicDetail(topicId: string): Promise<import('@/types/api').TopicDetail> {
  return request<import('@/types/api').TopicDetail>(`/api/v1/taxonomy/topics/${topicId}`, { method: 'GET' }, true)
}

export async function fetchSubtopicDetail(subtopicId: string): Promise<import('@/types/api').SubtopicDetail> {
  return request<import('@/types/api').SubtopicDetail>(`/api/v1/taxonomy/subtopics/${subtopicId}`, { method: 'GET' }, true)
}

// ── Longitudinal Competency Tracking (V1.3) ──────────────────────────────

export async function fetchCompetencyOverview(): Promise<import('@/types/api').CompetencyOverviewResponse> {
  return request<import('@/types/api').CompetencyOverviewResponse>('/api/v1/competencies/overview', { method: 'GET' }, true)
}

export async function fetchSkillCompetency(skillId: string): Promise<import('@/types/api').CompetencyDetailResponse> {
  return request<import('@/types/api').CompetencyDetailResponse>(`/api/v1/competencies/skills/${skillId}`, { method: 'GET' }, true)
}

export async function fetchTopicCompetency(topicId: string): Promise<import('@/types/api').CompetencyDetailResponse> {
  return request<import('@/types/api').CompetencyDetailResponse>(`/api/v1/competencies/topics/${topicId}`, { method: 'GET' }, true)
}

export async function fetchCompetencyEvents(
  granularity?: import('@/types/api').ConceptGranularity,
  page = 0,
  size = 20
): Promise<import('@/types/api').CompetencyEventPageResponse> {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  if (granularity) {
    params.set('granularity', granularity)
  }
  return request<import('@/types/api').CompetencyEventPageResponse>(`/api/v1/competencies/events?${params.toString()}`, { method: 'GET' }, true)
}

// ── Diagnostic Weakness Detection & Targeted Reassessment (V1.4) ────────

export async function fetchWeaknesses(
  roleId?: string | null,
  page = 0,
  size = 20
): Promise<import('@/types/api').WeaknessOverviewResponse> {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  if (roleId) params.set('roleId', roleId)
  return request<import('@/types/api').WeaknessOverviewResponse>(`/api/v1/diagnostics/weaknesses?${params.toString()}`, { method: 'GET' }, true)
}

export async function fetchReassessmentRecommendations(
  roleId?: string | null
): Promise<import('@/types/api').ReassessmentRecommendationsResponse> {
  const params = new URLSearchParams()
  if (roleId) params.set('roleId', roleId)
  const qs = params.toString()
  return request<import('@/types/api').ReassessmentRecommendationsResponse>(
    `/api/v1/reassessments/recommendations${qs ? `?${qs}` : ''}`,
    { method: 'GET' },
    true
  )
}

export async function createReassessmentPlan(body: {
  roleId?: string | null
  targets: Array<{ granularity: import('@/types/api').ConceptGranularity; conceptId: string }>
  questionCount?: number
}): Promise<import('@/types/api').ReassessmentPlan> {
  return request<import('@/types/api').ReassessmentPlan>(
    '/api/v1/reassessments/plans',
    { method: 'POST', body: JSON.stringify(body) },
    true
  )
}

export async function startReassessmentPlan(planId: string): Promise<import('@/types/api').AssessmentAttempt> {
  return request<import('@/types/api').AssessmentAttempt>(
    `/api/v1/reassessments/plans/${planId}/start`,
    { method: 'POST' },
    true
  )
}

// ── V1.5: Adaptive Learning & Sessions ─────────────────────────────────────

export async function fetchAdaptiveRecommendations(
  roleId?: string | null,
  availableMinutes?: number,
  includeExternal = false
): Promise<import('@/types/api').AdaptiveRecommendationResponse> {
  const params = new URLSearchParams()
  if (roleId) params.set('roleId', roleId)
  if (availableMinutes) params.set('availableMinutes', String(availableMinutes))
  if (includeExternal) params.set('includeExternal', 'true')
  const qs = params.toString()
  return request<import('@/types/api').AdaptiveRecommendationResponse>(
    `/api/v1/adaptive/recommendations${qs ? `?${qs}` : ''}`,
    { method: 'GET' },
    true
  )
}

export async function fetchSkillAdaptiveResources(
  skillId: string
): Promise<import('@/types/api').RankedResource[]> {
  return request<import('@/types/api').RankedResource[]>(
    `/api/v1/adaptive/skills/${skillId}/resources`,
    { method: 'GET' },
    true
  )
}

export async function createLearningSession(body: {
  roleId?: string | null
  granularity: import('@/types/api').ConceptGranularity
  conceptId: string
  selectedStrategy?: import('@/types/api').LearningStrategy
  curatedResourceId?: string | null
  discoveredResourceId?: string | null
  availableMinutes?: number
  clientRequestId?: string
}): Promise<import('@/types/api').LearningSessionResponse> {
  return request<import('@/types/api').LearningSessionResponse>(
    '/api/v1/learning-sessions',
    { method: 'POST', body: JSON.stringify(body) },
    true
  )
}

export async function fetchLearningSessions(page = 0, size = 10): Promise<{
  content: import('@/types/api').LearningSessionResponse[]
  totalElements: number
}> {
  return request(
    `/api/v1/learning-sessions?page=${page}&size=${size}`,
    { method: 'GET' },
    true
  )
}

export async function updateLearningSession(
  sessionId: string,
  body: {
    status: import('@/types/api').LearningSessionStatus
    reportedMinutes?: number
    practiceNotes?: string
    linkedReassessmentPlanId?: string
  }
): Promise<import('@/types/api').LearningSessionResponse> {
  return request<import('@/types/api').LearningSessionResponse>(
    `/api/v1/learning-sessions/${sessionId}`,
    { method: 'PATCH', body: JSON.stringify(body) },
    true
  )
}

export async function submitResourceFeedback(body: {
  granularity: import('@/types/api').ConceptGranularity
  conceptId: string
  curatedResourceId?: string | null
  discoveredResourceId?: string | null
  rating: import('@/types/api').FeedbackRating
  comment?: string
}): Promise<unknown> {
  return request(
    '/api/v1/resources/feedback',
    { method: 'POST', body: JSON.stringify(body) },
    true
  )
}

export async function fetchAdaptiveTutorPrompt(
  sessionId: string
): Promise<import('@/types/api').AdaptiveTutorPromptResponse> {
  return request<import('@/types/api').AdaptiveTutorPromptResponse>(
    `/api/v1/adaptive/sessions/${sessionId}/tutor-prompt`,
    { method: 'GET' },
    true
  )
}

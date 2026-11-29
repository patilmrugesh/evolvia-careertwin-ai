/**
 * Central API client for Evolvia.
 *
 * Security design:
 * - The JWT access token is held strictly in module memory (never localStorage
 *   or sessionStorage) to eliminate XSS token-exfiltration via Web Storage.
 * - Page refresh clears the in-memory token and requires signing in again.
 */

import {
  ApiError,
  type ApiErrorResponse,
  type AssessmentAttempt,
  type AssessmentHistoryItem,
  type AssessmentResult,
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
  type SubmitAssessmentRequest,
} from '@/types/api'

const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? ''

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
    return { session: null, transientFailure: true }
  } finally {
    clearTimeout(timeoutId)
  }
}

/**
 * Single-flight + cross-tab coordinated refresh token exchange using the HttpOnly refresh cookie.
 * Distinguishes transient cold-start/network failures from invalid refresh credentials.
 */
export async function refreshAccessToken(): Promise<RefreshAttemptResult> {
  if (refreshInFlight) {
    return refreshInFlight
  }

  refreshInFlight = (async (): Promise<RefreshAttemptResult> => {
    if (typeof navigator !== 'undefined' && 'locks' in navigator && navigator.locks) {
      return navigator.locks.request('evolvia-refresh-lock', async () => {
        if (accessToken) {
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

  const headers = new Headers(options.headers)
  headers.set('Content-Type', 'application/json')
  headers.set('Accept', 'application/json')

  if (requiresAuth && accessToken) {
    headers.set('Authorization', `Bearer ${accessToken}`)
  }

  const controller = new AbortController()
  const timeoutId = setTimeout(() => controller.abort(), 60_000)

  let response: Response
  try {
    response = await fetch(url, { ...options, headers, signal: options.signal ?? controller.signal })
  } catch (err) {
    clearTimeout(timeoutId)
    if (err instanceof DOMException && err.name === 'AbortError') {
      throw new ApiError({
        status: 504,
        code: 'REQUEST_TIMEOUT',
        message: 'The server is waking up or taking longer than expected. Please try again in a few seconds.',
      })
    }
    throw new ApiError({
      status: 503,
      code: 'NETWORK_UNAVAILABLE',
      message: 'Unable to reach the Evolvia backend. Please check your connection or retry shortly.',
    })
  } finally {
    clearTimeout(timeoutId)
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
        message: 'Backend is waking up or temporarily unreachable. Your session was not cleared—please retry in a few seconds.',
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

export async function startAssessment(roleId: string | null): Promise<AssessmentAttempt> {
  return request<AssessmentAttempt>(
    '/api/v1/assessments/start',
    {
      method: 'POST',
      body: JSON.stringify({ roleId }),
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

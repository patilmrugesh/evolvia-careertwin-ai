/**
 * Central API client for Evolvia.
 *
 * Security design:
 * - The JWT access token is held strictly in module memory (never localStorage
 *   or sessionStorage) to eliminate XSS token-exfiltration via Web Storage.
 * - Page refresh clears the in-memory token and requires signing in again.
 * - An unauthorized handler can be registered so expired tokens (401 on
 *   protected routes) automatically reset auth state.
 */

import {
  ApiError,
  type ApiErrorResponse,
  type HealthResponse,
  type LoginRequest,
  type LoginResponse,
  type ProfileRequest,
  type ProfileResponse,
  type RegisterRequest,
  type RegisterResponse,
} from '@/types/api'

const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? ''

let accessToken: string | null = null
let unauthorizedHandler: (() => void) | null = null

export function setAccessToken(token: string | null): void {
  accessToken = token
}

export function getAccessToken(): string | null {
  return accessToken
}

export function setUnauthorizedHandler(handler: (() => void) | null): void {
  unauthorizedHandler = handler
}

async function request<T>(
  path: string,
  options: RequestInit = {},
  requiresAuth = false
): Promise<T> {
  const url = `${BASE_URL}${path}`

  const headers = new Headers(options.headers)
  headers.set('Content-Type', 'application/json')
  headers.set('Accept', 'application/json')

  if (requiresAuth && accessToken) {
    headers.set('Authorization', `Bearer ${accessToken}`)
  }

  const response = await fetch(url, { ...options, headers })

  if (!response.ok) {
    if (response.status === 401 && requiresAuth && unauthorizedHandler) {
      unauthorizedHandler()
    }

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
    body: JSON.stringify(payload),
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

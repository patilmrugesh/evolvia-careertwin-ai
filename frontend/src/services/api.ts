/**
 * Central API client for Evolvia.
 *
 * Design decisions:
 * - Base URL read from VITE_API_BASE_URL env var, defaulting to empty string.
 *   An empty string means requests are relative to the current origin, which
 *   works with the Vite dev-server proxy (/actuator → localhost:8080) and
 *   with a same-origin production deployment.
 * - In development, Vite proxies /api and /actuator to the Spring Boot backend
 *   (see vite.config.ts), so no CORS preflight is needed during development.
 * - In production, CORS headers on the Spring Boot side handle cross-origin
 *   requests from the deployed frontend origin.
 * - JWT auth header will be injected here in V0.2 from an in-memory token store.
 * - Errors are always thrown as ApiError so callers receive typed, parseable
 *   rejection reasons.
 */

import { ApiError, type ApiErrorResponse, type HealthResponse } from '@/types/api'

const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? ''

// ── Core fetch wrapper ────────────────────────────────────────────────────

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const url = `${BASE_URL}${path}`

  const headers: HeadersInit = {
    'Content-Type': 'application/json',
    'Accept': 'application/json',
    ...options.headers,
  }

  // V0.2: inject Authorization: Bearer <token> here from token store.

  const response = await fetch(url, { ...options, headers })

  if (!response.ok) {
    // Attempt to parse a structured error body from the backend.
    let errorBody: ApiErrorResponse
    try {
      errorBody = (await response.json()) as ApiErrorResponse
    } catch {
      // Non-JSON error body (e.g., network error HTML page).
      errorBody = {
        status: response.status,
        code: 'UNKNOWN_ERROR',
        message: `HTTP ${response.status} ${response.statusText}`,
      }
    }
    throw new ApiError(errorBody)
  }

  // Handle 204 No Content or other empty-body success responses.
  const contentType = response.headers.get('Content-Type') ?? ''
  if (!contentType.includes('application/json')) {
    return undefined as T
  }

  return response.json() as Promise<T>
}

// ── Health ────────────────────────────────────────────────────────────────

/**
 * Calls GET /actuator/health and returns the health status object.
 * This is the only endpoint that is publicly accessible in V0.1.
 */
export async function fetchHealth(): Promise<HealthResponse> {
  return request<HealthResponse>('/actuator/health')
}


/**
 * Shared TypeScript types for Evolvia API contracts.
 * Mirrors the contracts documented in docs/API.md.
 *
 * Rules:
 * - Types are derived from API responses, never from database entities.
 * - All IDs are strings (UUID).
 * - All timestamps are ISO-8601 UTC strings.
 */

// ── Health ────────────────────────────────────────────────────────────────

export type HealthStatus = 'UP' | 'DOWN' | 'OUT_OF_SERVICE' | 'UNKNOWN'

export interface HealthResponse {
  status: HealthStatus
}

// ── Error ─────────────────────────────────────────────────────────────────

export interface ApiErrorResponse {
  status: number
  code: string
  message: string
  fieldErrors?: Record<string, string>
}

export class ApiError extends Error {
  public readonly status: number
  public readonly code: string
  public readonly fieldErrors?: Record<string, string>

  constructor(response: ApiErrorResponse) {
    super(response.message)
    this.name = 'ApiError'
    this.status = response.status
    this.code = response.code
    this.fieldErrors = response.fieldErrors
  }
}


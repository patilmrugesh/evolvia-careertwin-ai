/**
 * Shared TypeScript types for Evolvia API contracts.
 * Mirrors docs/API.md.
 */

export type HealthStatus = 'UP' | 'DOWN' | 'OUT_OF_SERVICE' | 'UNKNOWN'

export interface HealthResponse {
  status: HealthStatus
}

export type Role = 'STUDENT' | 'TPO' | 'ADMIN'

export interface RegisterRequest {
  email: string
  password: string
}

export interface RegisterResponse {
  id: string
  email: string
  role: Role
}

export interface LoginRequest {
  email: string
  password: string
}

export interface LoginResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
}

export interface ProfileRequest {
  fullName: string
  college: string
  branch: string
  academicYear: number
  interests: string[]
  selfReportedSkills: string[]
  goals: string
}

export interface ProfileResponse {
  userId: string
  fullName: string
  college: string
  branch: string
  academicYear: number
  interests: string[]
  selfReportedSkills: string[]
  goals: string
  createdAt: string
  updatedAt: string
}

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

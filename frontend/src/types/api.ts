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

// ── V0.3: Careers & Assessments ───────────────────────────────────────────

export interface CareerSkillSummary {
  skillId: string
  skillName: string
  category: string
  weight: number
  requiredLevel: number
}

export interface CareerRole {
  id: string
  name: string
  description: string
  questionCount: number
  skills: CareerSkillSummary[]
}

export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD'
export type AttemptStatus = 'STARTED' | 'SUBMITTED'

export interface QuestionOption {
  id: string
  text: string
}

export interface AssessmentQuestion {
  id: string
  skillId: string
  skillName: string
  difficulty: Difficulty
  prompt: string
  options: QuestionOption[]
}

export interface AssessmentAttempt {
  attemptId: string
  roleId: string | null
  roleName: string
  status: AttemptStatus
  startedAt: string
  questions: AssessmentQuestion[]
}

export interface SubmitAnswerItem {
  questionId: string
  optionId: string | null
}

export interface SubmitAssessmentRequest {
  attemptId: string
  answers: SubmitAnswerItem[]
}

export interface SkillScore {
  skillId: string
  skillName: string
  score: number
  questionCount: number
}

export interface QuestionReview {
  questionId: string
  skillId: string
  skillName: string
  difficulty: Difficulty
  prompt: string
  options: QuestionOption[]
  selectedOptionId: string | null
  correctOptionId: string
  correct: boolean
  unanswered: boolean
  explanation: string
}

export interface AssessmentResult {
  attemptId: string
  roleId: string | null
  roleName: string
  status: AttemptStatus
  startedAt: string
  submittedAt: string
  totalQuestions: number
  correctCount: number
  unansweredCount: number
  overallScore: number
  skillScores: SkillScore[]
  questionReviews: QuestionReview[]
}

export interface AssessmentHistoryItem {
  attemptId: string
  roleId: string | null
  roleName: string
  status: AttemptStatus
  startedAt: string
  submittedAt: string | null
  totalQuestions: number
  correctCount: number
  overallScore: number | null
  skillScores: SkillScore[]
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

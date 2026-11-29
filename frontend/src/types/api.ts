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

// ── V0.4: Recommendations & Skill Gaps ────────────────────────────────────

export type RoleEvidenceStatus = 'SUFFICIENT_EVIDENCE' | 'INSUFFICIENT_EVIDENCE'
export type SkillGapStatus = 'REQUIREMENT_MET' | 'NEEDS_IMPROVEMENT' | 'UNKNOWN'

export interface CareerRecommendationItem {
  roleId: string
  roleName: string
  description: string
  measuredMatch: number | null
  assessmentCoverage: number
  coverageAdjustedScore: number | null
  eligibleForRanking: boolean
  rank: number | null
  evidenceStatus: RoleEvidenceStatus
  measuredSkillCount: number
  requiredSkillCount: number
  interestAligned: boolean
  strengths: string[]
  improvementAreas: string[]
  unassessedSkills: string[]
  summary: string
}

export interface RecommendationsResponse {
  minimumCoverageThreshold: number
  rankingBasis: string
  hasAnyMeasuredSkills: boolean
  recommendations: CareerRecommendationItem[]
}

export interface SkillGapItem {
  skillId: string
  skillName: string
  category: string
  requiredLevel: number
  measuredScore: number | null
  weight: number
  status: SkillGapStatus
  gap: number | null
  priority: number | null
  sourceAttemptId: string | null
  assessedAt: string | null
  recommendationNote: string
}

export interface SkillGapAnalysisResponse {
  roleId: string
  roleName: string
  description: string
  measuredMatch: number | null
  assessmentCoverage: number
  evidenceStatus: RoleEvidenceStatus
  measuredSkillCount: number
  requiredSkillCount: number
  requirementMetCount: number
  needsImprovementCount: number
  unassessedCount: number
  skills: SkillGapItem[]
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

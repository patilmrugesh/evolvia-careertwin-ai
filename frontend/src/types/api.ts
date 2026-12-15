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
  email?: string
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

export type AssessmentScopeType =
  | 'COMPREHENSIVE'
  | 'ROLE'
  | 'SKILL'
  | 'TOPIC'
  | 'SUBTOPIC'
  | 'TARGETED_REASSESSMENT'

export interface StartAssessmentRequest {
  roleId?: string | null
  scopeType?: AssessmentScopeType
  scopeId?: string | null
  questionCount?: number | null
}

export interface AssessmentCoverage {
  scopeType: AssessmentScopeType
  scopeId: string | null
  scopeName: string
  availableQuestions: number
  easyCount: number
  mediumCount: number
  hardCount: number
  coveredTopics: number
  totalTopics: number
  minimumRecommendedForMeasured: number
  canStart: boolean
}

export interface AssessmentAttempt {
  attemptId: string
  roleId: string | null
  roleName: string
  scopeType?: AssessmentScopeType
  scopeId?: string | null
  scopeLabel?: string | null
  requestedQuestionCount?: number | null
  availableQuestionCount?: number
  coverageNotice?: string | null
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
  evidenceStatus?: EvidenceStatus
}

export interface TopicScore {
  topicId: string
  skillId: string
  topicName: string
  score: number
  questionCount: number
  correctCount: number
  evidenceStatus: EvidenceStatus
}

export interface SubtopicScore {
  subtopicId: string
  topicId: string
  skillId: string
  subtopicName: string
  score: number
  questionCount: number
  correctCount: number
  evidenceStatus: EvidenceStatus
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

export interface TargetedConceptOutcome {
  granularity: 'SKILL' | 'TOPIC' | 'SUBTOPIC'
  conceptId: string
  conceptName: string
  beforeProficiency: number | null
  beforeEvidenceStatus: EvidenceStatus | null
  afterProficiency: number | null
  afterEvidenceStatus: EvidenceStatus | null
  proficiencyDelta: number | null
  comparableImprovement: boolean
  stalledProgress: boolean
  nextAction: string
  previousStrategy?: string | null
  updatedStrategy?: string | null
  strategyAdaptationExplanation?: string | null
}

export interface TargetedOutcome {
  planId: string
  targets: TargetedConceptOutcome[]
  overallNextAction: string
  outcomeSummary: string
}

export interface AssessmentResult {
  attemptId: string
  roleId: string | null
  roleName: string
  scopeType?: AssessmentScopeType
  scopeId?: string | null
  scopeLabel?: string | null
  status: AttemptStatus
  startedAt: string
  submittedAt: string
  totalQuestions: number
  correctCount: number
  unansweredCount: number
  overallScore: number
  skillScores: SkillScore[]
  topicScores?: TopicScore[]
  subtopicScores?: SubtopicScore[]
  questionReviews: QuestionReview[]
  targetedOutcome?: TargetedOutcome | null
}

export interface AssessmentHistoryItem {
  attemptId: string
  roleId: string | null
  roleName: string
  scopeType?: AssessmentScopeType
  scopeId?: string | null
  scopeLabel?: string | null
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

// ── Roadmap & Integrated Dashboard (V0.5) ─────────────────────────────────

export type RoadmapStatus = 'ACTIVE' | 'ARCHIVED'
export type EvidenceStatus = 'UNKNOWN' | 'INSUFFICIENT_EVIDENCE' | 'MEASURED'
export type GenerationBasis = 'INITIAL' | 'REGENERATION'
export type TaskType = 'ASSESS_FIRST' | 'LEARN' | 'PRACTICE' | 'MAINTAIN' | 'REASSESS'
export type LearningTaskStatus =
  | 'NOT_STARTED'
  | 'IN_PROGRESS'
  | 'READY_FOR_REASSESSMENT'
  | 'NEEDS_FURTHER_LEARNING'
  | 'REQUIREMENT_MET'
export type ResourceDifficulty = 'EASY' | 'MEDIUM' | 'HARD'
export type ResourceType = 'DOCUMENTATION' | 'VIDEO' | 'TUTORIAL' | 'INTERACTIVE' | 'EXERCISE' | 'ARTICLE'

export interface LearningResourceSummary {
  id: string
  title: string
  topicIdentifier: string
  difficulty: ResourceDifficulty
  resourceType: ResourceType
  provider: string
  url: string
  estimatedMinutes: number
  prerequisiteNote: string | null
}

export interface RoadmapItem {
  id: string
  skillId: string
  skillName: string
  skillCategory: string
  position: number
  taskType: TaskType
  title: string
  objective: string
  status: LearningTaskStatus
  estimatedMinutes: number
  weekNumber: number
  evidenceStatus: EvidenceStatus
  measuredScore: number | null
  requiredLevel: number
  gap: number | null
  priority: number | null
  sourceAttemptId: string | null
  completedAt: string | null
  notes: string | null
  resource: LearningResourceSummary | null
}

export interface RoadmapSummary {
  id: string
  roleId: string
  roleName: string
  status: RoadmapStatus
  generationBasis: GenerationBasis
  totalTasks: number
  completedTasks: number
  completionPercent: number
  weeklyHours: number
  preferredFormat: string | null
  generatedAt: string
  evidenceSnapshotAt: string | null
  outdatedEvidence: boolean
  latestEvidenceAt: string | null
}

export interface RoadmapDetail {
  id: string
  roleId: string
  roleName: string
  roleDescription: string
  status: RoadmapStatus
  generationBasis: GenerationBasis
  totalTasks: number
  completedTasks: number
  completionPercent: number
  weeklyHours: number
  preferredFormat: string | null
  generatedAt: string
  evidenceSnapshotAt: string | null
  outdatedEvidence: boolean
  latestEvidenceAt: string | null
  reassessmentGuidance: string
  timelineDisclaimer: string
  items: RoadmapItem[]
}

export interface GenerateRoadmapRequest {
  roleId: string
  weeklyHours?: number
  preferredFormat?: string
}

export interface UpdateTaskStatusRequest {
  status: LearningTaskStatus
  notes?: string
}

export interface LearningPromptResponse {
  roadmapId: string
  skillId: string
  skillName: string
  roleName: string
  measuredScore: number | null
  requiredLevel: number
  preferredFormat: string | null
  prompt: string
  disclaimer: string
}

export interface ResolvedSkillCompetency {
  skillId: string
  skillName: string
  status: EvidenceStatus
  score: number | null
  sourceAttemptId: string | null
  assessedAt: string | null
  questionCount: number | null
}

export interface NextAction {
  actionType: string
  title: string
  description: string
  ctaLabel: string
  ctaHref: string
}

export interface DashboardResponse {
  profile: ProfileResponse | null
  latestAssessment: AssessmentHistoryItem | null
  validatedCompetencies: ResolvedSkillCompetency[]
  recommendations: RecommendationsResponse
  selectedCareerGoal: SkillGapAnalysisResponse | null
  activeRoadmap: RoadmapDetail | null
  currentLearningObjective: RoadmapItem | null
  nextRecommendedAction: NextAction
}

export interface ApiErrorResponse {
  status: number
  code: string
  message: string
  fieldErrors?: Record<string, string>
  isTransient?: boolean
}

// ── Skill Taxonomy & Prerequisite DAG (V1.1) ─────────────────────────────

export type ConceptType = 'SKILL' | 'TOPIC' | 'SUBTOPIC'
export type PrerequisiteStrength = 'REQUIRED' | 'RECOMMENDED'

export interface PrerequisiteNode {
  id: string
  conceptType: ConceptType
  slug: string
  name: string
  strength: PrerequisiteStrength
  rationale: string
}

export interface TaxonomyLearningResource {
  id: string
  title: string
  provider: string
  resourceType: string
  url: string
  difficulty: string
  estimatedMinutes: number
  learningObjective: string
  topicId: string | null
  subtopicId: string | null
}

export interface SubtopicSummary {
  id: string
  skillId: string
  topicId: string
  slug: string
  name: string
  description: string
  learningObjective: string
  difficulty: string
  displayOrder: number
  questionCount: number
  masteryStatus: string
  prerequisites: PrerequisiteNode[]
}

export interface TopicSummary {
  id: string
  skillId: string
  slug: string
  name: string
  description: string
  learningObjective: string
  difficulty: string
  displayOrder: number
  questionCount: number
  masteryStatus: string
  prerequisites: PrerequisiteNode[]
  subtopics: SubtopicSummary[]
  resources: TaxonomyLearningResource[]
}

export interface SkillSummary {
  id: string
  name: string
  category: string
  topicCount: number
  subtopicCount: number
  questionCount: number
  resourceCount: number
  evidenceStatus: EvidenceStatus
  score: number | null
  prerequisites: PrerequisiteNode[]
}

export interface SkillTaxonomy {
  id: string
  name: string
  category: string
  evidenceStatus: EvidenceStatus
  score: number | null
  questionCount: number
  prerequisites: PrerequisiteNode[]
  topics: TopicSummary[]
  skillLevelResources: TaxonomyLearningResource[]
}

export interface TopicDetail {
  id: string
  skillId: string
  skillName: string
  slug: string
  name: string
  description: string
  learningObjective: string
  difficulty: string
  displayOrder: number
  questionCount: number
  masteryStatus: string
  prerequisites: PrerequisiteNode[]
  unlocks: PrerequisiteNode[]
  subtopics: SubtopicSummary[]
  resources: TaxonomyLearningResource[]
}

export interface SubtopicDetail {
  id: string
  skillId: string
  skillName: string
  topicId: string
  topicName: string
  slug: string
  name: string
  description: string
  learningObjective: string
  difficulty: string
  displayOrder: number
  questionCount: number
  masteryStatus: string
  prerequisites: PrerequisiteNode[]
  unlocks: PrerequisiteNode[]
  resources: TaxonomyLearningResource[]
}

// ── Longitudinal Competency & Mastery Tracking (V1.3) ────────────────────

export type ConceptGranularity = 'SKILL' | 'TOPIC' | 'SUBTOPIC'
export type ProficiencyBand =
  | 'UNVERIFIED'
  | 'FOUNDATIONAL'
  | 'DEVELOPING'
  | 'PROFICIENT'
  | 'STRONG_KNOWLEDGE'
export type CompetencyTrend = 'INSUFFICIENT_HISTORY' | 'IMPROVING' | 'STABLE' | 'DECLINING'

export interface CompetencyProfile {
  conceptId: string
  conceptName: string
  granularity: ConceptGranularity
  proficiencyScore: number | null
  evidenceStatus: EvidenceStatus
  proficiencyBand: ProficiencyBand
  trend: CompetencyTrend
  consistencyScore: number | null
  distinctQuestionGroups: number
  effectiveQuestionCount: number
  correctCount: number
  totalAnswers: number
  contributingAttempts: number
  easyCount: number
  mediumCount: number
  hardCount: number
  coveredTopics: number
  totalTopics: number
  firstAssessedAt: string | null
  lastAssessedAt: string | null
  algorithmVersion: string
}

export interface CompetencyEvent {
  eventId: string
  attemptId: string
  conceptId: string
  conceptName: string
  granularity: ConceptGranularity
  priorProficiency: number | null
  newProficiency: number | null
  priorEvidenceStatus: EvidenceStatus
  newEvidenceStatus: EvidenceStatus
  trend: CompetencyTrend
  explanationCode: string
  explanation: string
  explanationParams: Record<string, unknown>
  algorithmVersion: string
  createdAt: string
}

export interface CompetencyOverviewResponse {
  algorithmVersion: string
  totalSkills: number
  measuredSkillsCount: number
  improvingCount: number
  decliningCount: number
  reconstructionPending?: boolean
  skills: CompetencyProfile[]
  recentEvents: CompetencyEvent[]
}

export interface CompetencyDetailResponse {
  profile: CompetencyProfile
  children: CompetencyProfile[]
  events: CompetencyEvent[]
}

export interface CompetencyEventPageResponse {
  items: CompetencyEvent[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export class ApiError extends Error {
  public readonly status: number
  public readonly code: string
  public readonly fieldErrors?: Record<string, string>
  public readonly isTransient: boolean

  constructor(response: ApiErrorResponse) {
    super(response.message)
    this.name = 'ApiError'
    this.status = response.status
    this.code = response.code
    this.fieldErrors = response.fieldErrors
    this.isTransient =
      response.isTransient ??
      (response.status === 502 ||
        response.status === 503 ||
        response.status === 504 ||
        response.code === 'NETWORK_UNAVAILABLE' ||
        response.code === 'REQUEST_TIMEOUT' ||
        response.code === 'BACKEND_UNAVAILABLE' ||
        response.code === 'SERVER_WAKING_UP')
  }
}

export type DiagnosticCategory =
  | 'UNASSESSED'
  | 'INSUFFICIENT_EVIDENCE'
  | 'DEMONSTRATED_WEAKNESS'
  | 'DECLINING_PERFORMANCE'
  | 'INCONSISTENT_PERFORMANCE'
  | 'MEETS_TARGET'
  | 'STRONG_KNOWLEDGE'

export type DiagnosticAction =
  | 'DIAGNOSTIC_ASSESSMENT'
  | 'COLLECT_MORE_EVIDENCE'
  | 'LEARN_AND_PRACTICE'
  | 'TARGETED_REASSESSMENT'
  | 'PREREQUISITE_REVIEW'
  | 'NEXT_CONCEPT'
  | 'MAINTENANCE'

export type FreshnessStatus = 'READY' | 'LIMITED_FRESH_QUESTIONS' | 'BLOCKED_NO_FRESH_QUESTIONS'

export interface WeaknessItem {
  conceptId: string
  conceptName: string
  granularity: ConceptGranularity
  parentSkillId: string
  parentSkillName: string
  diagnosticCategory: DiagnosticCategory
  decliningFlag: boolean
  inconsistentFlag: boolean
  priorityScore: number
  diagnosticNeedScore: number
  proficiencyScore: number | null
  targetScore: number
  evidenceStatus: EvidenceStatus
  proficiencyBand: ProficiencyBand
  trend: CompetencyTrend
  consistencyScore: number | null
  recurringMissedGroups: number
  blockedDownstreamCount: number
  blockingPrerequisiteName: string | null
  possibleMisconceptions: string[]
  freshnessStatus: FreshnessStatus
  unseenQuestionsAvailable: number
  lowExposureQuestionsAvailable: number
  saturatedQuestionsCount: number
  recommendedAction: DiagnosticAction
  explanation: string
}

export interface WeaknessOverviewResponse {
  algorithmVersion: string
  roleId: string | null
  roleName: string | null
  demonstratedWeaknessCount: number
  insufficientEvidenceCount: number
  unassessedCount: number
  page: number
  size: number
  totalElements: number
  weaknesses: WeaknessItem[]
  diagnosticNeeds: WeaknessItem[]
}

export interface ReassessmentTarget {
  conceptId: string
  conceptName: string
  granularity: ConceptGranularity
  targetOrder: number
  priorityScore: number
  reasonCode: string
  reasonParams: Record<string, unknown>
  allocatedQuestionCount: number
  freshnessStatus: FreshnessStatus
  beforeProficiency: number | null
  beforeEvidenceStatus: EvidenceStatus | null
  afterProficiency: number | null
  afterEvidenceStatus: EvidenceStatus | null
}

export interface ReassessmentPlan {
  planId: string | null
  roleId: string | null
  roleName: string | null
  status: 'PROPOSED' | 'STARTED' | 'COMPLETED' | 'EXPIRED'
  algorithmVersion: string
  freshnessStatus: FreshnessStatus
  freshnessSummary: Record<string, unknown>
  requestedQuestionCount: number
  totalAllocatedQuestions: number
  canStart: boolean
  targets: ReassessmentTarget[]
  createdAt: string | null
  startedAt: string | null
  completedAt: string | null
}

export interface ReassessmentRecommendationsResponse {
  algorithmVersion: string
  roleId: string | null
  roleName: string | null
  recommendations: ReassessmentPlan[]
}

// ── V1.5: Adaptive Learning & Dynamic Resource Discovery ───────────────────

export type LearningStrategy =
  | 'PREREQUISITE_REVISION'
  | 'MISCONCEPTION_FOCUSED'
  | 'FOUNDATIONAL_CONCEPT'
  | 'WORKED_EXAMPLES'
  | 'VISUAL_EXPLANATIONS'
  | 'GUIDED_PRACTICE'
  | 'INTERACTIVE_EXERCISES'
  | 'PROJECT_BASED'
  | 'ADVANCED_PROBLEM_SOLVING'

export type LearningSessionStatus = 'PLANNED' | 'IN_PROGRESS' | 'COMPLETED' | 'SKIPPED'
export type FeedbackRating = 'HELPFUL' | 'NOT_HELPFUL' | 'TOO_EASY' | 'TOO_HARD'

export interface RankedResource {
  curatedResourceId: string | null
  discoveredResourceId: string | null
  providerCode: string
  title: string
  summary: string | null
  canonicalUrl: string
  resourceType: string
  difficulty: string | null
  estimatedMinutes: number | null
  metadataVerified: boolean
  metadataStatus: 'VERIFIED' | 'ESTIMATED' | 'UNAVAILABLE'
  attributionText: string
  licenseName: string | null
  rankScore: number
  exposurePenalty: number
  skillLevelFallback: boolean
}

export interface AdaptiveConceptRecommendation {
  conceptId: string
  conceptName: string
  granularity: ConceptGranularity
  parentSkillId: string | null
  parentSkillName: string | null
  diagnosticCategory: DiagnosticCategory
  proficiencyScore: number | null
  evidenceStatus: EvidenceStatus
  selectedStrategy: LearningStrategy
  strategyScore: number
  reasonCode: string
  strategyExplanation: string
  consolidationBreakRecommended: boolean
  rotatedFromPrevious: boolean
  freshQuestionsAvailable: number
  reassessmentRecommended: boolean
  recommendedNextAction: string
  possibleMisconceptions: string[]
  rankedResources: RankedResource[]
}

export interface AdaptiveRecommendationResponse {
  strategyAlgorithmVersion: string
  rankingAlgorithmVersion: string
  roleId: string | null
  roleName: string | null
  availableMinutes: number
  providerStatuses: Record<string, string>
  recommendations: AdaptiveConceptRecommendation[]
}

export interface LearningSessionResponse {
  sessionId: string
  roleId: string | null
  granularity: ConceptGranularity
  conceptId: string
  conceptName: string
  selectedStrategy: LearningStrategy
  strategyAlgorithmVersion: string
  strategyExplanation: string
  learningObjective: string
  curatedResourceId: string | null
  discoveredResourceId: string | null
  resourceTitle: string | null
  resourceUrl: string | null
  resourceProvider: string | null
  availableMinutes: number
  reportedMinutes: number | null
  practiceNotes: string | null
  status: LearningSessionStatus
  linkedReassessmentPlanId: string | null
  beforeProficiency: number | null
  beforeEvidenceStatus: EvidenceStatus | null
  afterProficiency: number | null
  afterEvidenceStatus: EvidenceStatus | null
  nextActionCode: string | null
  createdAt: string
  completedAt: string | null
}

export interface AdaptiveTutorPromptResponse {
  sessionId: string
  conceptName: string
  selectedStrategy: LearningStrategy
  prompt: string
  disclaimer: string
}

import type { AssessmentScopeType, EvidenceStatus } from '@/types/api'

export function parseScopeTypeParam(value: string | null): AssessmentScopeType | null {
  if (!value) return null
  const upper = value.toUpperCase()
  if (
    upper === 'COMPREHENSIVE' ||
    upper === 'ROLE' ||
    upper === 'SKILL' ||
    upper === 'TOPIC' ||
    upper === 'SUBTOPIC' ||
    upper === 'TARGETED_REASSESSMENT'
  ) {
    return upper
  }
  return null
}

export function formatScopeTypeLabel(scopeType?: AssessmentScopeType | null): string {
  switch (scopeType) {
    case 'ROLE':
      return 'Career Track'
    case 'SKILL':
      return 'Skill Focus'
    case 'TOPIC':
      return 'Topic Focus'
    case 'SUBTOPIC':
      return 'Subtopic Focus'
    case 'TARGETED_REASSESSMENT':
      return 'Targeted Reassessment'
    case 'COMPREHENSIVE':
    default:
      return 'Comprehensive'
  }
}

export function formatEvidenceStatusLabel(status?: EvidenceStatus | string | null): string {
  switch (status) {
    case 'MEASURED':
      return 'MEASURED'
    case 'INSUFFICIENT_EVIDENCE':
      return 'INSUFFICIENT EVIDENCE'
    case 'UNKNOWN':
    default:
      return 'UNKNOWN'
  }
}

export function evidenceStatusDescription(status?: EvidenceStatus | string | null): string {
  switch (status) {
    case 'MEASURED':
      return 'Meets minimum question, topic coverage, and difficulty thresholds.'
    case 'INSUFFICIENT_EVIDENCE':
      return 'Too narrow to update broad Career Match; take a broader skill or track assessment for full evidence.'
    case 'UNKNOWN':
    default:
      return 'Not yet assessed.'
  }
}

export interface AssessmentScopeSelection {
  scopeType: AssessmentScopeType
  skillId: string
  topicId: string
  subtopicId: string
}

export function isGranularScope(scopeType: AssessmentScopeType): boolean {
  return scopeType === 'SKILL' || scopeType === 'TOPIC' || scopeType === 'SUBTOPIC'
}

export function resolveAssessmentSelectionFromSearchParams(
  params: URLSearchParams
): AssessmentScopeSelection {
  const scopeType = parseScopeTypeParam(params.get('scopeType')) ?? 'ROLE'
  const scopeId = params.get('scopeId') ?? ''
  const skillId = params.get('skillId') ?? ''
  const topicId = params.get('topicId') ?? ''

  if (scopeType === 'SKILL') {
    return { scopeType, skillId: scopeId || skillId, topicId: '', subtopicId: '' }
  }
  if (scopeType === 'TOPIC') {
    return { scopeType, skillId, topicId: scopeId || topicId, subtopicId: '' }
  }
  if (scopeType === 'SUBTOPIC') {
    return { scopeType, skillId, topicId, subtopicId: scopeId }
  }
  return { scopeType, skillId, topicId: '', subtopicId: '' }
}

export function buildAssessmentScopeParams(
  selection: AssessmentScopeSelection
): URLSearchParams {
  const next = new URLSearchParams()
  next.set('scopeType', selection.scopeType)

  if (selection.scopeType === 'SKILL' && selection.skillId) {
    next.set('scopeId', selection.skillId)
  } else if (selection.scopeType === 'TOPIC') {
    if (selection.topicId) next.set('scopeId', selection.topicId)
    if (selection.skillId) next.set('skillId', selection.skillId)
  } else if (selection.scopeType === 'SUBTOPIC') {
    if (selection.subtopicId) next.set('scopeId', selection.subtopicId)
    if (selection.skillId) next.set('skillId', selection.skillId)
    if (selection.topicId) next.set('topicId', selection.topicId)
  }

  return next
}

import type { AssessmentScopeType, EvidenceStatus } from '@/types/api'

export function parseScopeTypeParam(value: string | null): AssessmentScopeType | null {
  if (!value) return null
  const upper = value.toUpperCase()
  if (
    upper === 'COMPREHENSIVE' ||
    upper === 'ROLE' ||
    upper === 'SKILL' ||
    upper === 'TOPIC' ||
    upper === 'SUBTOPIC'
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

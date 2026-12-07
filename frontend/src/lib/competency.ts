import type { CompetencyTrend, EvidenceStatus, ProficiencyBand } from '../types/api.ts'

export function formatProficiencyBandLabel(band: ProficiencyBand): string {
  switch (band) {
    case 'STRONG_KNOWLEDGE':
      return 'Strong Knowledge'
    case 'PROFICIENT':
      return 'Proficient'
    case 'DEVELOPING':
      return 'Developing'
    case 'FOUNDATIONAL':
      return 'Foundational'
    case 'UNVERIFIED':
    default:
      return 'Unverified'
  }
}

export function formatCompetencyTrendLabel(trend: CompetencyTrend): string {
  switch (trend) {
    case 'IMPROVING':
      return 'Improving'
    case 'DECLINING':
      return 'Declining'
    case 'STABLE':
      return 'Stable'
    case 'INSUFFICIENT_HISTORY':
    default:
      return 'Insufficient History'
  }
}

export function formatProficiencyDisplay(
  score: number | null,
  status: EvidenceStatus
): string {
  if (status === 'UNKNOWN' || score === null) {
    return 'Not assessed'
  }
  return `${Math.round(score)}%`
}

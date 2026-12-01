import type {
  PrerequisiteNode,
  SkillSummary,
  TaxonomyLearningResource,
} from '../types/api.ts'

export function extractSkillCategories(skills: SkillSummary[]): string[] {
  const unique = Array.from(new Set(skills.map((s) => s.category))).sort()
  return ['ALL', ...unique]
}

export function filterSkills(
  skills: SkillSummary[],
  query: string,
  selectedCategory: string
): SkillSummary[] {
  const q = query.trim().toLowerCase()
  return skills.filter((skill) => {
    const matchesCategory = selectedCategory === 'ALL' || skill.category === selectedCategory
    const matchesQuery =
      !q ||
      skill.name.toLowerCase().includes(q) ||
      skill.category.toLowerCase().includes(q)
    return matchesCategory && matchesQuery
  })
}

export function formatSkillCompetencyLabel(skill: Pick<SkillSummary, 'evidenceStatus' | 'score'>): string {
  if (skill.evidenceStatus === 'MEASURED' && skill.score !== null) {
    return `Measured: ${Math.round(skill.score)}%`
  }
  return 'Unassessed (UNKNOWN)'
}

export function isSkillMeasured(skill: Pick<SkillSummary, 'evidenceStatus' | 'score'>): boolean {
  return skill.evidenceStatus === 'MEASURED' && skill.score !== null
}

export function partitionPrerequisites(prerequisites: PrerequisiteNode[]): {
  required: PrerequisiteNode[]
  recommended: PrerequisiteNode[]
} {
  return {
    required: prerequisites.filter((p) => p.strength === 'REQUIRED'),
    recommended: prerequisites.filter((p) => p.strength === 'RECOMMENDED'),
  }
}

export function partitionResourcesByScope(resources: TaxonomyLearningResource[]): {
  focused: TaxonomyLearningResource[]
  broad: TaxonomyLearningResource[]
} {
  return {
    focused: resources.filter((r) => r.topicId !== null),
    broad: resources.filter((r) => r.topicId === null),
  }
}

export function formatTaxonomyLoadError(status: number | undefined, fallbackMessage: string): string {
  if (status === 404) {
    return 'Skill Explorer is temporarily unavailable while the backend is updating. V1.0 assessments, career match, and roadmaps remain available.'
  }
  return fallbackMessage || 'Unable to load the skill taxonomy.'
}

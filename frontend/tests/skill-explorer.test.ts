import assert from 'node:assert/strict'
import test from 'node:test'
import {
  extractSkillCategories,
  filterSkills,
  formatSkillCompetencyLabel,
  formatTaxonomyLoadError,
  isSkillMeasured,
  partitionPrerequisites,
  partitionResourcesByScope,
} from '../src/lib/taxonomy.ts'
import type {
  PrerequisiteNode,
  SkillSummary,
  TaxonomyLearningResource,
} from '../src/types/api.ts'

const sampleSkills: SkillSummary[] = [
  {
    id: '22222222-2222-2222-2222-222222222201',
    name: 'Java',
    category: 'Backend',
    topicCount: 6,
    subtopicCount: 18,
    questionCount: 6,
    resourceCount: 4,
    evidenceStatus: 'MEASURED',
    score: 83.33,
    prerequisites: [],
  },
  {
    id: '22222222-2222-2222-2222-222222222205',
    name: 'SQL',
    category: 'Data',
    topicCount: 4,
    subtopicCount: 12,
    questionCount: 6,
    resourceCount: 4,
    evidenceStatus: 'UNKNOWN',
    score: null,
    prerequisites: [],
  },
  {
    id: '22222222-2222-2222-2222-222222222208',
    name: 'Machine Learning',
    category: 'AI/ML',
    topicCount: 4,
    subtopicCount: 12,
    questionCount: 6,
    resourceCount: 3,
    evidenceStatus: 'MEASURED',
    score: 0,
    prerequisites: [
      {
        id: '22222222-2222-2222-2222-222222222206',
        conceptType: 'SKILL',
        slug: 'python',
        name: 'Python',
        strength: 'REQUIRED',
        rationale: 'Python is required for ML pipelines.',
      },
      {
        id: '22222222-2222-2222-2222-222222222205',
        conceptType: 'SKILL',
        slug: 'sql',
        name: 'SQL',
        strength: 'RECOMMENDED',
        rationale: 'SQL helps extract training datasets.',
      },
    ],
  },
]

test('extractSkillCategories returns sorted unique categories prefixed with ALL', () => {
  assert.deepEqual(extractSkillCategories(sampleSkills), ['ALL', 'AI/ML', 'Backend', 'Data'])
})

test('filterSkills filters by category and search query case-insensitively', () => {
  assert.equal(filterSkills(sampleSkills, '', 'ALL').length, 3)
  assert.deepEqual(
    filterSkills(sampleSkills, 'java', 'ALL').map((s) => s.name),
    ['Java']
  )
  assert.deepEqual(
    filterSkills(sampleSkills, '', 'Data').map((s) => s.name),
    ['SQL']
  )
  assert.deepEqual(filterSkills(sampleSkills, 'nonexistent', 'ALL'), [])
})

test('competency helpers distinguish MEASURED (including 0%) from UNKNOWN', () => {
  assert.equal(isSkillMeasured(sampleSkills[0]), true)
  assert.equal(formatSkillCompetencyLabel(sampleSkills[0]), 'Measured: 83%')

  assert.equal(isSkillMeasured(sampleSkills[2]), true)
  assert.equal(formatSkillCompetencyLabel(sampleSkills[2]), 'Measured: 0%')

  assert.equal(isSkillMeasured(sampleSkills[1]), false)
  assert.equal(formatSkillCompetencyLabel(sampleSkills[1]), 'Unassessed (UNKNOWN)')
})

test('partitionPrerequisites separates REQUIRED from RECOMMENDED dependencies', () => {
  const prereqs: PrerequisiteNode[] = sampleSkills[2].prerequisites
  const { required, recommended } = partitionPrerequisites(prereqs)
  assert.deepEqual(
    required.map((p) => p.name),
    ['Python']
  )
  assert.deepEqual(
    recommended.map((p) => p.name),
    ['SQL']
  )
})

test('partitionResourcesByScope separates focused topic resources from broad skill-level resources', () => {
  const resources: TaxonomyLearningResource[] = [
    {
      id: 'res-1',
      title: 'Java Concurrency Guide',
      provider: 'Oracle',
      resourceType: 'DOCUMENTATION',
      url: 'https://example.com/1',
      difficulty: 'HARD',
      estimatedMinutes: 90,
      learningObjective: 'Master threads',
      topicId: 'topic-concurrency',
      subtopicId: null,
    },
    {
      id: 'res-2',
      title: 'Broad Java Tutorial',
      provider: 'Oracle',
      resourceType: 'DOCUMENTATION',
      url: 'https://example.com/2',
      difficulty: 'EASY',
      estimatedMinutes: 120,
      learningObjective: 'General Java',
      topicId: null,
      subtopicId: null,
    },
  ]

  const { focused, broad } = partitionResourcesByScope(resources)
  assert.deepEqual(
    focused.map((r) => r.id),
    ['res-1']
  )
  assert.deepEqual(
    broad.map((r) => r.id),
    ['res-2']
  )
})

test('formatTaxonomyLoadError handles V1.0 backend 404 gracefully without crashing', () => {
  const msg404 = formatTaxonomyLoadError(404, 'Not found')
  assert.match(msg404, /temporarily unavailable while the backend is updating/i)
  assert.equal(formatTaxonomyLoadError(500, 'Server error'), 'Server error')
})

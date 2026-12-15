import assert from 'node:assert/strict'
import test from 'node:test'
import type {
  AdaptiveConceptRecommendation,
  LearningSessionStatus,
  LearningStrategy,
} from '../src/types/api.ts'

test('V1.5 adaptive strategy and session lifecycle types preserve expected domain values', () => {
  const strategies: LearningStrategy[] = [
    'PREREQUISITE_REVISION',
    'MISCONCEPTION_FOCUSED',
    'FOUNDATIONAL_CONCEPT',
    'WORKED_EXAMPLES',
    'VISUAL_EXPLANATIONS',
    'GUIDED_PRACTICE',
    'INTERACTIVE_EXERCISES',
    'PROJECT_BASED',
    'ADVANCED_PROBLEM_SOLVING',
  ]
  assert.equal(strategies.length, 9)

  const statuses: LearningSessionStatus[] = ['PLANNED', 'IN_PROGRESS', 'COMPLETED', 'SKIPPED']
  assert.equal(statuses.includes('COMPLETED'), true)

  const sampleRec: AdaptiveConceptRecommendation = {
    conceptId: 'c1',
    conceptName: 'HTTP Methods',
    granularity: 'TOPIC',
    parentSkillId: 's1',
    parentSkillName: 'REST',
    diagnosticCategory: 'DEMONSTRATED_WEAKNESS',
    proficiencyScore: 45,
    evidenceStatus: 'MEASURED',
    selectedStrategy: 'WORKED_EXAMPLES',
    strategyScore: 70,
    reasonCode: 'STRATEGY_ROTATED_AFTER_STALL',
    strategyExplanation: 'Adapted after stall',
    consolidationBreakRecommended: false,
    rotatedFromPrevious: true,
    freshQuestionsAvailable: 3,
    reassessmentRecommended: true,
    recommendedNextAction: 'LEARN_THEN_TARGETED_REASSESSMENT',
    possibleMisconceptions: [],
    rankedResources: [],
  }
  assert.equal(sampleRec.rotatedFromPrevious, true)
})

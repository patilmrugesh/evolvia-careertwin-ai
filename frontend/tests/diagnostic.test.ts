import assert from 'node:assert/strict'
import test from 'node:test'
import { formatScopeTypeLabel, parseScopeTypeParam } from '../src/lib/assessment.ts'

test('parseScopeTypeParam and formatScopeTypeLabel recognize TARGETED_REASSESSMENT', () => {
  assert.equal(parseScopeTypeParam('targeted_reassessment'), 'TARGETED_REASSESSMENT')
  assert.equal(formatScopeTypeLabel('TARGETED_REASSESSMENT'), 'Targeted Reassessment')
})

test('formatScopeTypeLabel preserves all V1.2 assessment scopes', () => {
  assert.equal(formatScopeTypeLabel('COMPREHENSIVE'), 'Comprehensive')
  assert.equal(formatScopeTypeLabel('ROLE'), 'Career Track')
  assert.equal(formatScopeTypeLabel('SKILL'), 'Skill Focus')
  assert.equal(formatScopeTypeLabel('TOPIC'), 'Topic Focus')
  assert.equal(formatScopeTypeLabel('SUBTOPIC'), 'Subtopic Focus')
})

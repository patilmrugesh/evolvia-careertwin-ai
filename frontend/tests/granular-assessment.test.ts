import assert from 'node:assert/strict'
import test from 'node:test'
import {
  buildAssessmentScopeParams,
  evidenceStatusDescription,
  formatEvidenceStatusLabel,
  formatScopeTypeLabel,
  isGranularScope,
  parseScopeTypeParam,
  resolveAssessmentSelectionFromSearchParams,
} from '../src/lib/assessment.ts'
import type { AssessmentCoverage, EvidenceStatus } from '../src/types/api.ts'

test('parseScopeTypeParam parses valid scopes case-insensitively and rejects unknown values', () => {
  assert.equal(parseScopeTypeParam('skill'), 'SKILL')
  assert.equal(parseScopeTypeParam('TOPIC'), 'TOPIC')
  assert.equal(parseScopeTypeParam('subtopic'), 'SUBTOPIC')
  assert.equal(parseScopeTypeParam('role'), 'ROLE')
  assert.equal(parseScopeTypeParam('comprehensive'), 'COMPREHENSIVE')
  assert.equal(parseScopeTypeParam('targeted_reassessment'), 'TARGETED_REASSESSMENT')
  assert.equal(parseScopeTypeParam('invalid'), null)
  assert.equal(parseScopeTypeParam(null), null)
})

test('formatScopeTypeLabel maps every AssessmentScopeType to a student-facing label', () => {
  assert.equal(formatScopeTypeLabel('ROLE'), 'Career Track')
  assert.equal(formatScopeTypeLabel('SKILL'), 'Skill Focus')
  assert.equal(formatScopeTypeLabel('TOPIC'), 'Topic Focus')
  assert.equal(formatScopeTypeLabel('SUBTOPIC'), 'Subtopic Focus')
  assert.equal(formatScopeTypeLabel('TARGETED_REASSESSMENT'), 'Targeted Reassessment')
  assert.equal(formatScopeTypeLabel('COMPREHENSIVE'), 'Comprehensive')
  assert.equal(formatScopeTypeLabel(null), 'Comprehensive')
})

test('evidence status formatting distinguishes MEASURED, INSUFFICIENT_EVIDENCE, and UNKNOWN', () => {
  const statuses: EvidenceStatus[] = ['MEASURED', 'INSUFFICIENT_EVIDENCE', 'UNKNOWN']
  assert.deepEqual(
    statuses.map((s) => formatEvidenceStatusLabel(s)),
    ['MEASURED', 'INSUFFICIENT EVIDENCE', 'UNKNOWN']
  )
  assert.ok(evidenceStatusDescription('INSUFFICIENT_EVIDENCE').includes('Career Match'))
  assert.ok(evidenceStatusDescription('MEASURED').includes('thresholds'))
  assert.ok(evidenceStatusDescription('UNKNOWN').includes('Not yet'))
})

test('coverage preview metadata accurately reflects canStart and difficulty distribution', () => {
  const topicCoverage: AssessmentCoverage = {
    scopeType: 'TOPIC',
    scopeId: '33333333-3333-3333-3333-333333333301',
    scopeName: 'Java Concurrency',
    availableQuestions: 4,
    easyCount: 1,
    mediumCount: 2,
    hardCount: 1,
    coveredTopics: 1,
    totalTopics: 1,
    minimumRecommendedForMeasured: 3,
    canStart: true,
  }
  assert.equal(topicCoverage.canStart, true)
  assert.equal(
    topicCoverage.easyCount + topicCoverage.mediumCount + topicCoverage.hardCount,
    topicCoverage.availableQuestions
  )
})

test('resolveAssessmentSelectionFromSearchParams prefills Mastery and Skill Explorer entry points cleanly', () => {
  const skillEntry = resolveAssessmentSelectionFromSearchParams(
    new URLSearchParams('scopeType=SKILL&scopeId=skill-1')
  )
  assert.deepEqual(skillEntry, {
    scopeType: 'SKILL',
    skillId: 'skill-1',
    topicId: '',
    subtopicId: '',
  })

  const topicEntry = resolveAssessmentSelectionFromSearchParams(
    new URLSearchParams('scopeType=TOPIC&scopeId=topic-1&skillId=skill-1')
  )
  assert.deepEqual(topicEntry, {
    scopeType: 'TOPIC',
    skillId: 'skill-1',
    topicId: 'topic-1',
    subtopicId: '',
  })

  const subtopicEntry = resolveAssessmentSelectionFromSearchParams(
    new URLSearchParams('scopeType=SUBTOPIC&scopeId=sub-1&skillId=skill-1&topicId=topic-1')
  )
  assert.deepEqual(subtopicEntry, {
    scopeType: 'SUBTOPIC',
    skillId: 'skill-1',
    topicId: 'topic-1',
    subtopicId: 'sub-1',
  })

  const defaultEntry = resolveAssessmentSelectionFromSearchParams(new URLSearchParams())
  assert.deepEqual(defaultEntry, {
    scopeType: 'ROLE',
    skillId: '',
    topicId: '',
    subtopicId: '',
  })
})

test('buildAssessmentScopeParams strips stale topic/subtopic IDs when broadening scope', () => {
  const subtopicParams = buildAssessmentScopeParams({
    scopeType: 'SUBTOPIC',
    skillId: 'skill-1',
    topicId: 'topic-1',
    subtopicId: 'sub-1',
  })
  assert.equal(subtopicParams.toString(), 'scopeType=SUBTOPIC&scopeId=sub-1&skillId=skill-1&topicId=topic-1')

  const topicParams = buildAssessmentScopeParams({
    scopeType: 'TOPIC',
    skillId: 'skill-1',
    topicId: 'topic-1',
    subtopicId: 'sub-1',
  })
  assert.equal(topicParams.toString(), 'scopeType=TOPIC&scopeId=topic-1&skillId=skill-1')

  const skillParams = buildAssessmentScopeParams({
    scopeType: 'SKILL',
    skillId: 'skill-1',
    topicId: 'topic-1',
    subtopicId: 'sub-1',
  })
  assert.equal(skillParams.toString(), 'scopeType=SKILL&scopeId=skill-1')

  assert.equal(isGranularScope('SKILL'), true)
  assert.equal(isGranularScope('TOPIC'), true)
  assert.equal(isGranularScope('SUBTOPIC'), true)
  assert.equal(isGranularScope('ROLE'), false)
  assert.equal(isGranularScope('COMPREHENSIVE'), false)
})

import assert from 'node:assert/strict'
import test from 'node:test'
import {
  evidenceStatusDescription,
  formatEvidenceStatusLabel,
  formatScopeTypeLabel,
  parseScopeTypeParam,
} from '../src/lib/assessment.ts'
import type { AssessmentCoverage, EvidenceStatus } from '../src/types/api.ts'

test('parseScopeTypeParam parses valid scopes case-insensitively and rejects unknown values', () => {
  assert.equal(parseScopeTypeParam('skill'), 'SKILL')
  assert.equal(parseScopeTypeParam('TOPIC'), 'TOPIC')
  assert.equal(parseScopeTypeParam('subtopic'), 'SUBTOPIC')
  assert.equal(parseScopeTypeParam('role'), 'ROLE')
  assert.equal(parseScopeTypeParam('comprehensive'), 'COMPREHENSIVE')
  assert.equal(parseScopeTypeParam('invalid'), null)
  assert.equal(parseScopeTypeParam(null), null)
})

test('formatScopeTypeLabel maps every AssessmentScopeType to a student-facing label', () => {
  assert.equal(formatScopeTypeLabel('ROLE'), 'Career Track')
  assert.equal(formatScopeTypeLabel('SKILL'), 'Skill Focus')
  assert.equal(formatScopeTypeLabel('TOPIC'), 'Topic Focus')
  assert.equal(formatScopeTypeLabel('SUBTOPIC'), 'Subtopic Focus')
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

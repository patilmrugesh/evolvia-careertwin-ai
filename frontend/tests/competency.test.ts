import assert from 'node:assert/strict'
import test from 'node:test'
import {
  formatCompetencyTrendLabel,
  formatProficiencyBandLabel,
  formatProficiencyDisplay,
} from '../src/lib/competency.ts'

test('formatProficiencyBandLabel maps every ProficiencyBand cleanly', () => {
  assert.equal(formatProficiencyBandLabel('UNVERIFIED'), 'Unverified')
  assert.equal(formatProficiencyBandLabel('FOUNDATIONAL'), 'Foundational')
  assert.equal(formatProficiencyBandLabel('DEVELOPING'), 'Developing')
  assert.equal(formatProficiencyBandLabel('PROFICIENT'), 'Proficient')
  assert.equal(formatProficiencyBandLabel('STRONG_KNOWLEDGE'), 'Strong Knowledge')
})

test('formatCompetencyTrendLabel maps every CompetencyTrend cleanly', () => {
  assert.equal(formatCompetencyTrendLabel('IMPROVING'), 'Improving')
  assert.equal(formatCompetencyTrendLabel('DECLINING'), 'Declining')
  assert.equal(formatCompetencyTrendLabel('STABLE'), 'Stable')
  assert.equal(formatCompetencyTrendLabel('INSUFFICIENT_HISTORY'), 'Insufficient History')
})

test('formatProficiencyDisplay distinguishes UNKNOWN from measured 0%', () => {
  assert.equal(formatProficiencyDisplay(null, 'UNKNOWN'), 'Not assessed')
  assert.equal(formatProficiencyDisplay(0, 'MEASURED'), '0%')
  assert.equal(formatProficiencyDisplay(79.51, 'MEASURED'), '80%')
})

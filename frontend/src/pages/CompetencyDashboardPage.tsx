import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  Activity,
  AlertCircle,
  ArrowDownRight,
  ArrowUpRight,
  BarChart3,
  Loader2,
  Minus,
  Play,
  RefreshCw,
  ShieldCheck,
} from 'lucide-react'
import {
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import {
  fetchAdaptiveRecommendations,
  fetchAdaptiveTutorPrompt,
  fetchCompetencyOverview,
  fetchLearningSessions,
  fetchSkillCompetency,
  fetchWeaknesses,
  createLearningSession,
  submitResourceFeedback,
  updateLearningSession,
} from '@/services/api'
import {
  type AdaptiveConceptRecommendation,
  type AdaptiveRecommendationResponse,
  type AdaptiveTutorPromptResponse,
  type CompetencyDetailResponse,
  type CompetencyOverviewResponse,
  type CompetencyTrend,
  type FeedbackRating,
  type LearningSessionResponse,
  type WeaknessOverviewResponse,
} from '@/types/api'
import {
  formatCompetencyTrendLabel,
  formatProficiencyBandLabel,
  formatProficiencyDisplay,
} from '@/lib/competency'
import { formatEvidenceStatusLabel } from '@/lib/assessment'
import { Button } from '@/components/ui/Button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card'
import { Badge } from '@/components/ui/Badge'

function TrendBadge({ trend }: { trend: CompetencyTrend }) {
  if (trend === 'IMPROVING') {
    return (
      <Badge className="bg-emerald-500/10 text-emerald-700 border-emerald-500/30 dark:text-emerald-300">
        <ArrowUpRight className="h-3 w-3" />
        {formatCompetencyTrendLabel(trend)}
      </Badge>
    )
  }
  if (trend === 'DECLINING') {
    return (
      <Badge className="bg-destructive/10 text-destructive border-destructive/30">
        <ArrowDownRight className="h-3 w-3" />
        {formatCompetencyTrendLabel(trend)}
      </Badge>
    )
  }
  return (
    <Badge variant="outline">
      <Minus className="h-3 w-3" />
      {formatCompetencyTrendLabel(trend)}
    </Badge>
  )
}

/**
 * Longitudinal Competency & Mastery Dashboard (V1.3).
 * Distinguishes estimated proficiency, evidence sufficiency, proficiency bands, and trends.
 */
export function CompetencyDashboardPage() {
  const [overview, setOverview] = useState<CompetencyOverviewResponse | null>(null)
  const [diagnostics, setDiagnostics] = useState<WeaknessOverviewResponse | null>(null)
  const [adaptive, setAdaptive] = useState<AdaptiveRecommendationResponse | null>(null)
  const [sessions, setSessions] = useState<LearningSessionResponse[]>([])
  const [tutorPrompt, setTutorPrompt] = useState<AdaptiveTutorPromptResponse | null>(null)
  const [sessionBusyId, setSessionBusyId] = useState<string | null>(null)
  const [adaptiveMessage, setAdaptiveMessage] = useState<string | null>(null)
  const [selectedSkillId, setSelectedSkillId] = useState<string | null>(null)
  const [skillDetail, setSkillDetail] = useState<CompetencyDetailResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [detailLoading, setDetailLoading] = useState(false)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [retryTick, setRetryTick] = useState(0)

  useEffect(() => {
    let cancelled = false
    Promise.all([
      fetchCompetencyOverview(),
      fetchWeaknesses(null, 0, 10).catch(() => null),
      fetchAdaptiveRecommendations(null, 30, false).catch(() => null),
      fetchLearningSessions(0, 5).catch(() => null),
    ])
      .then(([data, diag, adap, sess]) => {
        if (cancelled) return
        setOverview(data)
        setDiagnostics(diag)
        setAdaptive(adap)
        setSessions(sess?.content ?? [])
        setErrorMessage(null)
        if (data.skills.length > 0 && !selectedSkillId) {
          const firstMeasured = data.skills.find((s) => s.evidenceStatus !== 'UNKNOWN')
          setSelectedSkillId((firstMeasured ?? data.skills[0]).conceptId)
        }
        setLoading(false)
      })
      .catch((err: unknown) => {
        if (cancelled) return
        setErrorMessage(err instanceof Error ? err.message : 'Failed to load competency overview.')
        setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [retryTick, selectedSkillId])

  useEffect(() => {
    if (!selectedSkillId) return
    let cancelled = false
    Promise.resolve().then(() => {
      if (!cancelled) setDetailLoading(true)
    })
    fetchSkillCompetency(selectedSkillId)
      .then((detail) => {
        if (!cancelled) setSkillDetail(detail)
      })
      .catch(() => {
        if (!cancelled) setSkillDetail(null)
      })
      .finally(() => {
        if (!cancelled) setDetailLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [selectedSkillId])

  async function handleStartLearningSession(rec: AdaptiveConceptRecommendation) {
    setSessionBusyId(rec.conceptId)
    setAdaptiveMessage(null)
    try {
      const topRes = rec.rankedResources[0] ?? null
      const created = await createLearningSession({
        roleId: adaptive?.roleId,
        granularity: rec.granularity,
        conceptId: rec.conceptId,
        selectedStrategy: rec.selectedStrategy,
        curatedResourceId: topRes?.curatedResourceId ?? null,
        discoveredResourceId: topRes?.discoveredResourceId ?? null,
        availableMinutes: adaptive?.availableMinutes ?? 30,
      })
      setSessions((prev) => [created, ...prev.slice(0, 4)])
      setAdaptiveMessage(`Started ${rec.selectedStrategy.replaceAll('_', ' ')} session for ${rec.conceptName}.`)
    } catch (err) {
      setAdaptiveMessage(err instanceof Error ? err.message : 'Unable to start learning session.')
    } finally {
      setSessionBusyId(null)
    }
  }

  async function handleCompleteSession(sessionId: string) {
    setSessionBusyId(sessionId)
    setAdaptiveMessage(null)
    try {
      const updated = await updateLearningSession(sessionId, {
        status: 'COMPLETED',
        reportedMinutes: 25,
      })
      setSessions((prev) => prev.map((s) => (s.sessionId === sessionId ? updated : s)))
      setAdaptiveMessage('Learning session completed. Measured competency updates only after validated reassessment.')
    } catch (err) {
      setAdaptiveMessage(err instanceof Error ? err.message : 'Unable to update learning session.')
    } finally {
      setSessionBusyId(null)
    }
  }

  async function handleFeedback(rec: AdaptiveConceptRecommendation, rating: FeedbackRating) {
    const topRes = rec.rankedResources[0]
    if (!topRes) return
    setSessionBusyId(rec.conceptId)
    setAdaptiveMessage(null)
    try {
      await submitResourceFeedback({
        granularity: rec.granularity,
        conceptId: rec.conceptId,
        curatedResourceId: topRes.curatedResourceId,
        discoveredResourceId: topRes.discoveredResourceId,
        rating,
      })
      const refreshed = await fetchAdaptiveRecommendations(adaptive?.roleId, adaptive?.availableMinutes ?? 30, false)
      setAdaptive(refreshed)
      setAdaptiveMessage(`Feedback (${rating.replaceAll('_', ' ')}) saved for ${topRes.title}.`)
    } catch (err) {
      setAdaptiveMessage(err instanceof Error ? err.message : 'Unable to submit feedback.')
    } finally {
      setSessionBusyId(null)
    }
  }

  async function handleLoadTutorPrompt(sessionId: string) {
    setSessionBusyId(sessionId)
    try {
      const p = await fetchAdaptiveTutorPrompt(sessionId)
      setTutorPrompt(p)
    } catch (err) {
      setAdaptiveMessage(err instanceof Error ? err.message : 'Unable to generate AI tutor prompt.')
    } finally {
      setSessionBusyId(null)
    }
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center py-20 text-muted-foreground gap-2 text-sm">
        <Loader2 className="h-4 w-4 animate-spin" />
        Loading longitudinal competency profile...
      </div>
    )
  }

  if (errorMessage || !overview) {
    return (
      <Card className="max-w-lg mx-auto">
        <CardContent className="p-6 space-y-4">
          <div className="flex items-start gap-2.5 text-destructive text-sm">
            <AlertCircle className="h-5 w-5 shrink-0 mt-0.5" />
            <span>{errorMessage ?? 'Unable to load competency overview.'}</span>
          </div>
          <Button variant="outline" size="sm" onClick={() => setRetryTick((t) => t + 1)}>
            <RefreshCw className="h-4 w-4" />
            Retry
          </Button>
        </CardContent>
      </Card>
    )
  }

  const timelineData =
    skillDetail?.events
      .slice()
      .reverse()
      .map((ev, idx) => ({
        step: `#${idx + 1}`,
        proficiency: ev.newProficiency ?? 0,
      })) ?? []

  return (
    <div className="space-y-8">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="space-y-1">
          <h1 className="text-2xl font-semibold tracking-tight text-foreground">
            Longitudinal Mastery &amp; Competency Profile
          </h1>
          <p className="text-sm text-muted-foreground">
            Track your personal proficiency trends, evidence sufficiency, and attempt-by-attempt
            progression across all 10 skills and 40 topics. Browse curriculum structure and
            prerequisites in{' '}
            <Link to="/skills" className="text-primary hover:underline">
              Skill Explorer
            </Link>
            . MCQ estimates do not claim real-world mastery.
          </p>
        </div>
        <Badge variant="outline" className="self-start sm:self-auto">
          {overview.algorithmVersion}
        </Badge>
      </div>

      {overview.reconstructionPending && (
        <div
          role="status"
          className="flex items-start gap-2.5 rounded-lg border border-amber-500/30 bg-amber-500/10 p-3.5 text-xs text-amber-800 dark:text-amber-200"
        >
          <RefreshCw className="h-4 w-4 shrink-0 mt-0.5 animate-spin" />
          <span>
            Historical competency reconstruction is currently in progress for previously submitted
            assessments. Refresh shortly to view updated profiles.
          </span>
        </div>
      )}

      {/* Summary KPIs */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-5 space-y-1">
            <p className="text-xs text-muted-foreground">Measured Skills</p>
            <p className="text-2xl font-semibold text-primary">
              {overview.measuredSkillsCount}/{overview.totalSkills}
            </p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-5 space-y-1">
            <p className="text-xs text-muted-foreground">Improving Skills</p>
            <p className="text-2xl font-semibold text-emerald-600 dark:text-emerald-400">
              {overview.improvingCount}
            </p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-5 space-y-1">
            <p className="text-xs text-muted-foreground">Declining Skills</p>
            <p className="text-2xl font-semibold text-destructive">{overview.decliningCount}</p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-5 space-y-1">
            <p className="text-xs text-muted-foreground">Recent Updates</p>
            <p className="text-2xl font-semibold text-foreground">
              {overview.recentEvents.length}
            </p>
          </CardContent>
        </Card>
      </div>

      {/* V1.4 Priority Weaknesses & Next Actions */}
      {diagnostics && (
        <Card className="border-primary/25">
          <CardHeader>
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
              <div>
                <CardTitle className="text-base">
                  Priority Weaknesses &amp; Recommended Next Actions
                </CardTitle>
                <CardDescription>
                  Ranked by career relevance, longitudinal deficit, trend, prerequisite impact, and
                  recurring mistakes ({diagnostics.demonstratedWeaknessCount} weak ·{' '}
                  {diagnostics.insufficientEvidenceCount} insufficient evidence ·{' '}
                  {diagnostics.unassessedCount} unassessed).
                </CardDescription>
              </div>
              <Link to="/assessments?scopeType=TARGETED_REASSESSMENT">
                <Button size="sm">
                  <Play className="h-3.5 w-3.5" />
                  Targeted Reassessment
                </Button>
              </Link>
            </div>
          </CardHeader>
          <CardContent className="space-y-3">
            {diagnostics.weaknesses.length === 0 ? (
              <p className="text-xs text-muted-foreground">
                No measured weaknesses detected yet. Complete baseline skill assessments or review
                diagnostic evidence gaps below.
              </p>
            ) : (
              <div className="space-y-2.5">
                {diagnostics.weaknesses.slice(0, 5).map((w) => (
                  <div
                    key={`${w.granularity}-${w.conceptId}`}
                    className="rounded-md border border-border p-3 space-y-1.5 text-xs"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-semibold text-foreground">{w.conceptName}</span>
                        <Badge variant="outline">{w.granularity}</Badge>
                        <Badge variant="outline" className="border-destructive/30 bg-destructive/10 text-destructive">
                          {w.diagnosticCategory.replaceAll('_', ' ')}
                        </Badge>
                        {w.decliningFlag && (
                          <Badge variant="outline" className="border-destructive/30 bg-destructive/10 text-destructive">
                            Declining
                          </Badge>
                        )}
                        {w.inconsistentFlag && <Badge variant="secondary">Inconsistent</Badge>}
                      </div>
                      <span className="text-muted-foreground">
                        Priority index: {w.priorityScore.toFixed(1)} · Action:{' '}
                        <strong className="text-foreground">
                          {w.recommendedAction.replaceAll('_', ' ')}
                        </strong>
                      </span>
                    </div>
                    <p className="text-muted-foreground">{w.explanation}</p>
                    {w.blockingPrerequisiteName && (
                      <p className="text-amber-700 dark:text-amber-300">
                        Prerequisite check: {w.blockingPrerequisiteName}
                      </p>
                    )}
                    {w.possibleMisconceptions.length > 0 && (
                      <p className="text-amber-700 dark:text-amber-300">
                        {w.possibleMisconceptions.join(' · ')}
                      </p>
                    )}
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      )}

      {/* V1.5 Adaptive Learning Strategy, Ranked Resources & Sessions */}
      {adaptive && adaptive.recommendations.length > 0 && (
        <Card className="border-border">
          <CardHeader>
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
              <div>
                <CardTitle className="text-base">
                  Adaptive Learning Plan &amp; Ranked Resources
                </CardTitle>
                <CardDescription>
                  Personalized strategies ({adaptive.strategyAlgorithmVersion}) and resources ({adaptive.rankingAlgorithmVersion}). Completing learning sessions does not directly change measured competency.
                </CardDescription>
              </div>
              <Badge variant="outline">Budget: {adaptive.availableMinutes} min</Badge>
            </div>
          </CardHeader>
          <CardContent className="space-y-4">
            {adaptiveMessage && (
              <p className="text-xs rounded-md bg-muted px-3 py-2 text-foreground">{adaptiveMessage}</p>
            )}
            <div className="space-y-3">
              {adaptive.recommendations.slice(0, 3).map((rec) => {
                const topRes = rec.rankedResources[0] ?? null
                return (
                  <div
                    key={`adap-${rec.granularity}-${rec.conceptId}`}
                    className="rounded-lg border border-border p-3.5 space-y-2.5 text-xs"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-semibold text-sm text-foreground">{rec.conceptName}</span>
                        <Badge>{rec.selectedStrategy.replaceAll('_', ' ')}</Badge>
                        {rec.rotatedFromPrevious && (
                          <Badge variant="secondary">Strategy Adapted</Badge>
                        )}
                        {rec.consolidationBreakRecommended && (
                          <Badge variant="outline">Consolidation Break</Badge>
                        )}
                      </div>
                      <span className="text-muted-foreground">
                        Fresh MCQs: {rec.freshQuestionsAvailable} · Next: {rec.recommendedNextAction.replaceAll('_', ' ')}
                      </span>
                    </div>
                    <p className="text-muted-foreground">{rec.strategyExplanation}</p>

                    {topRes ? (
                      <div className="rounded-md bg-muted/50 p-2.5 flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                        <div className="space-y-0.5">
                          <div className="flex flex-wrap items-center gap-2">
                            <a
                              href={topRes.canonicalUrl}
                              target="_blank"
                              rel="noopener noreferrer"
                              className="font-medium text-primary hover:underline"
                            >
                              {topRes.title}
                            </a>
                            <Badge variant="outline">{topRes.providerCode}</Badge>
                            <Badge variant="secondary">
                              {topRes.metadataVerified ? 'Verified metadata' : `Metadata: ${topRes.metadataStatus}`}
                            </Badge>
                            {topRes.skillLevelFallback && (
                              <Badge variant="outline">Skill-level fallback</Badge>
                            )}
                          </div>
                          <p className="text-muted-foreground">
                            {topRes.attributionText}
                            {topRes.estimatedMinutes != null ? ` · ~${topRes.estimatedMinutes} min` : ' · Duration unavailable'}
                          </p>
                        </div>
                        <div className="flex flex-wrap gap-1.5 shrink-0">
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={sessionBusyId === rec.conceptId}
                            onClick={() => handleFeedback(rec, 'HELPFUL')}
                          >
                            Helpful
                          </Button>
                          <Button
                            size="sm"
                            variant="outline"
                            disabled={sessionBusyId === rec.conceptId}
                            onClick={() => handleFeedback(rec, 'NOT_HELPFUL')}
                          >
                            Not Helpful
                          </Button>
                          <Button
                            size="sm"
                            disabled={sessionBusyId === rec.conceptId}
                            onClick={() => handleStartLearningSession(rec)}
                          >
                            Start Learning Session
                          </Button>
                        </div>
                      </div>
                    ) : (
                      <div className="rounded-md bg-muted/40 p-2.5 flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                        <p className="text-muted-foreground">
                          No matching resource found; start a learning session to generate a personalized external AI tutor prompt.
                        </p>
                        <Button
                          size="sm"
                          disabled={sessionBusyId === rec.conceptId}
                          onClick={() => handleStartLearningSession(rec)}
                        >
                          Start Learning Session
                        </Button>
                      </div>
                    )}
                  </div>
                )
              })}
            </div>

            {sessions.length > 0 && (
              <div className="pt-2 border-t border-border space-y-2">
                <p className="text-xs font-semibold text-foreground">Recent Learning Sessions</p>
                <div className="space-y-2">
                  {sessions.slice(0, 3).map((s) => (
                    <div
                      key={s.sessionId}
                      className="rounded-md border border-border p-2.5 flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-xs"
                    >
                      <div>
                        <span className="font-medium text-foreground">{s.conceptName}</span>{' '}
                        <span className="text-muted-foreground">
                          · {s.selectedStrategy.replaceAll('_', ' ')} · Status: <strong>{s.status}</strong>
                        </span>
                      </div>
                      <div className="flex flex-wrap gap-1.5">
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={sessionBusyId === s.sessionId}
                          onClick={() => handleLoadTutorPrompt(s.sessionId)}
                        >
                          AI Tutor Prompt
                        </Button>
                        {s.status !== 'COMPLETED' && s.status !== 'SKIPPED' ? (
                          <Button
                            size="sm"
                            disabled={sessionBusyId === s.sessionId}
                            onClick={() => handleCompleteSession(s.sessionId)}
                          >
                            Complete Session
                          </Button>
                        ) : s.status === 'COMPLETED' ? (
                          <Link to="/assessments?scopeType=TARGETED_REASSESSMENT">
                            <Button size="sm" variant="secondary">
                              Verify via Reassessment
                            </Button>
                          </Link>
                        ) : null}
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {tutorPrompt && (
              <div className="rounded-md border border-primary/30 bg-primary/5 p-3 space-y-2 text-xs">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-semibold text-foreground">
                    External AI Tutor Prompt — {tutorPrompt.conceptName} ({tutorPrompt.selectedStrategy.replaceAll('_', ' ')})
                  </span>
                  <Button size="sm" variant="outline" onClick={() => setTutorPrompt(null)}>
                    Close
                  </Button>
                </div>
                <p className="text-muted-foreground">{tutorPrompt.disclaimer}</p>
                <pre className="whitespace-pre-wrap rounded bg-card border border-border p-2.5 text-[11px] text-foreground">
                  {tutorPrompt.prompt}
                </pre>
              </div>
            )}
          </CardContent>
        </Card>
      )}

      {/* Skill Grid */}
      <div className="space-y-3">
        <h2 className="text-lg font-semibold text-foreground flex items-center gap-2">
          <BarChart3 className="h-5 w-5 text-primary" />
          Skill Competency Profiles
        </h2>
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {overview.skills.map((skill) => {
            const isSelected = selectedSkillId === skill.conceptId
            return (
              <div
                key={skill.conceptId}
                role="button"
                tabIndex={0}
                onClick={() => setSelectedSkillId(skill.conceptId)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault()
                    setSelectedSkillId(skill.conceptId)
                  }
                }}
                className="text-left focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary rounded-xl"
              >
                <Card
                  className={
                    isSelected
                      ? 'border-primary ring-1 ring-primary/30 cursor-pointer h-full'
                      : 'hover:border-primary/40 cursor-pointer transition-colors h-full'
                  }
                >
                <CardHeader className="pb-2">
                  <div className="flex items-start justify-between gap-2">
                    <CardTitle className="text-base">{skill.conceptName}</CardTitle>
                    <Badge
                      variant={skill.evidenceStatus === 'MEASURED' ? 'default' : 'secondary'}
                    >
                      {formatEvidenceStatusLabel(skill.evidenceStatus)}
                    </Badge>
                  </div>
                  <CardDescription className="text-xs">
                    {skill.distinctQuestionGroups} distinct question groups ·{' '}
                    {skill.coveredTopics}/{skill.totalTopics} topics
                  </CardDescription>
                </CardHeader>
                <CardContent className="space-y-3">
                  <div className="flex items-baseline justify-between">
                    <span className="text-2xl font-semibold text-foreground">
                      {formatProficiencyDisplay(skill.proficiencyScore, skill.evidenceStatus)}
                    </span>
                    <Badge variant="outline">
                      {formatProficiencyBandLabel(skill.proficiencyBand)}
                    </Badge>
                  </div>
                  <div className="flex items-center justify-between gap-2 pt-1">
                    <TrendBadge trend={skill.trend} />
                    <Link
                      to={`/assessments?scopeType=SKILL&scopeId=${skill.conceptId}`}
                      onClick={(e) => e.stopPropagation()}
                    >
                      <Button variant="outline" size="sm">
                        <Play className="h-3.5 w-3.5" />
                        Assess
                      </Button>
                    </Link>
                  </div>
                </CardContent>
              </Card>
              </div>
            )
          })}
        </div>
      </div>

      {/* Selected Skill Topic Breakdown & Progression Chart */}
      {selectedSkillId && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <Card>
            <CardHeader>
              <CardTitle className="flex items-center gap-2 text-base">
                <Activity className="h-4 w-4 text-primary" />
                {skillDetail?.profile.conceptName ?? 'Skill'} — Progression Timeline
              </CardTitle>
              <CardDescription>
                Chronological longitudinal proficiency updates across submitted assessments.
              </CardDescription>
            </CardHeader>
            <CardContent>
              {detailLoading ? (
                <div className="flex items-center gap-2 py-10 text-xs text-muted-foreground">
                  <Loader2 className="h-4 w-4 animate-spin" />
                  Loading progression...
                </div>
              ) : timelineData.length === 0 ? (
                <p className="text-xs text-muted-foreground py-8">
                  No competency updates recorded for this skill yet. Complete a Skill assessment to
                  begin longitudinal tracking.
                </p>
              ) : (
                <div className="h-56 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <LineChart data={timelineData}>
                      <CartesianGrid strokeDasharray="3 3" stroke="hsl(var(--border))" />
                      <XAxis dataKey="step" tick={{ fontSize: 12 }} />
                      <YAxis domain={[0, 100]} unit="%" tick={{ fontSize: 12 }} />
                      <Tooltip formatter={(v) => [`${Number(v).toFixed(1)}%`, 'Proficiency']} />
                      <Line
                        type="monotone"
                        dataKey="proficiency"
                        stroke="hsl(var(--primary))"
                        strokeWidth={2}
                        dot={{ r: 4 }}
                      />
                    </LineChart>
                  </ResponsiveContainer>
                </div>
              )}
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle className="flex items-center gap-2 text-base">
                <ShieldCheck className="h-4 w-4 text-primary" />
                Topic Breakdown ({skillDetail?.profile.conceptName ?? 'Skill'})
              </CardTitle>
              <CardDescription>
                Topic mastery requires at least 3 distinct question groups for MEASURED status.
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-2.5">
              {skillDetail?.children.map((topic) => (
                <div
                  key={topic.conceptId}
                  className="flex items-center justify-between gap-3 rounded-md border border-border px-3 py-2 text-xs"
                >
                  <div className="min-w-0">
                    <p className="font-medium text-foreground truncate">{topic.conceptName}</p>
                    <p className="text-muted-foreground">
                      {formatProficiencyDisplay(topic.proficiencyScore, topic.evidenceStatus)} ·{' '}
                      {topic.distinctQuestionGroups} groups
                    </p>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <Badge
                      variant={topic.evidenceStatus === 'MEASURED' ? 'default' : 'secondary'}
                    >
                      {formatEvidenceStatusLabel(topic.evidenceStatus)}
                    </Badge>
                    <Link
                      to={`/assessments?scopeType=TOPIC&scopeId=${topic.conceptId}&skillId=${selectedSkillId}`}
                    >
                      <Button variant="outline" size="sm">
                        Practice
                      </Button>
                    </Link>
                  </div>
                </div>
              ))}
            </CardContent>
          </Card>
        </div>
      )}

      {/* Explainable Competency Updates */}
      <Card>
        <CardHeader>
          <CardTitle className="text-base">Recent Competency Explanations</CardTitle>
          <CardDescription>
            Deterministic, evidence-backed explanations for every longitudinal competency change.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-2.5">
          {overview.recentEvents.length === 0 ? (
            <p className="text-xs text-muted-foreground">
              No longitudinal competency updates yet. Submit an assessment to generate your first
              explanation.
            </p>
          ) : (
            overview.recentEvents.map((ev) => (
              <div
                key={ev.eventId}
                className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2 rounded-md border border-border p-3 text-xs"
              >
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-semibold text-foreground">{ev.conceptName}</span>
                    <Badge variant="outline">{ev.granularity}</Badge>
                    <TrendBadge trend={ev.trend} />
                  </div>
                  <p className="text-muted-foreground">{ev.explanation}</p>
                </div>
                <div className="text-right shrink-0">
                  <p className="font-medium text-foreground">
                    {ev.priorProficiency !== null ? `${ev.priorProficiency}%` : '—'} →{' '}
                    {ev.newProficiency !== null ? `${ev.newProficiency}%` : '—'}
                  </p>
                  <p className="text-muted-foreground">
                    {new Date(ev.createdAt).toLocaleString()}
                  </p>
                </div>
              </div>
            ))
          )}
        </CardContent>
      </Card>
    </div>
  )
}

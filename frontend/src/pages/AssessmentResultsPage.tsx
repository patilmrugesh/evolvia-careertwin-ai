import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { AlertCircle, ArrowLeft, CheckCircle2, Loader2, MinusCircle, XCircle } from 'lucide-react'
import { fetchAssessmentResults } from '@/services/api'
import { type AssessmentResult } from '@/types/api'
import {
  evidenceStatusDescription,
  formatEvidenceStatusLabel,
  formatScopeTypeLabel,
} from '@/lib/assessment'
import { Button } from '@/components/ui/Button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card'
import { Badge } from '@/components/ui/Badge'
import { cn } from '@/lib/utils'

interface ResultsLocationState {
  result?: AssessmentResult
}

/**
 * Assessment Results page with Recharts skill-wise performance chart
 * and question-by-question answer explanations.
 */
export function AssessmentResultsPage() {
  const { attemptId } = useParams<{ attemptId: string }>()
  const location = useLocation()
  const initialResult = (location.state as ResultsLocationState | null)?.result ?? null

  const [result, setResult] = useState<AssessmentResult | null>(initialResult)
  const [loading, setLoading] = useState(initialResult === null)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)

  useEffect(() => {
    if (!attemptId) return
    if (initialResult && initialResult.attemptId === attemptId) return

    let cancelled = false
    fetchAssessmentResults(attemptId)
      .then((loaded) => {
        if (cancelled) return
        setResult(loaded)
        setLoading(false)
      })
      .catch((err: unknown) => {
        if (cancelled) return
        setErrorMessage(err instanceof Error ? err.message : 'Failed to load assessment results.')
        setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [attemptId, initialResult])

  if (loading) {
    return (
      <div className="flex items-center justify-center py-20 text-muted-foreground gap-2 text-sm">
        <Loader2 className="h-4 w-4 animate-spin" />
        Loading assessment results...
      </div>
    )
  }

  if (errorMessage || !result) {
    return (
      <Card className="max-w-lg mx-auto">
        <CardContent className="p-6 space-y-4">
          <div className="flex items-start gap-3 text-destructive">
            <AlertCircle className="h-5 w-5 shrink-0 mt-0.5" />
            <div className="space-y-1">
              <p className="text-sm font-medium">Results unavailable</p>
              <p className="text-xs text-muted-foreground">{errorMessage ?? 'Result not found.'}</p>
            </div>
          </div>
          <Link to="/assessments">
            <Button variant="outline" size="sm">
              <ArrowLeft className="h-4 w-4" />
              Back to Assessments
            </Button>
          </Link>
        </CardContent>
      </Card>
    )
  }

  const chartData = result.skillScores.map((s) => ({
    skill: s.skillName,
    score: Number(s.score),
  }))

  return (
    <div className="space-y-8">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="space-y-1">
          <div className="flex items-center gap-2 flex-wrap">
            <h1 className="text-2xl font-semibold tracking-tight text-foreground">
              {result.scopeLabel ?? result.roleName} — Results
            </h1>
            {result.scopeType && (
              <Badge variant="outline">{formatScopeTypeLabel(result.scopeType)}</Badge>
            )}
          </div>
          <p className="text-xs text-muted-foreground">
            Submitted {new Date(result.submittedAt).toLocaleString()}
          </p>
        </div>
        <div className="flex gap-2">
          <Link to="/assessments">
            <Button variant="outline" size="sm">
              <ArrowLeft className="h-4 w-4" />
              All Assessments
            </Button>
          </Link>
          <Link to="/dashboard">
            <Button size="sm">Dashboard</Button>
          </Link>
        </div>
      </div>

      {/* Summary Cards */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-5 space-y-1">
            <p className="text-xs text-muted-foreground">Overall Score</p>
            <p className="text-2xl font-semibold text-primary">{result.overallScore.toFixed(1)}%</p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-5 space-y-1">
            <p className="text-xs text-muted-foreground">Correct Answers</p>
            <p className="text-2xl font-semibold text-foreground">{result.correctCount}</p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-5 space-y-1">
            <p className="text-xs text-muted-foreground">Unanswered</p>
            <p className="text-2xl font-semibold text-foreground">{result.unansweredCount}</p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-5 space-y-1">
            <p className="text-xs text-muted-foreground">Total Questions</p>
            <p className="text-2xl font-semibold text-foreground">{result.totalQuestions}</p>
          </CardContent>
        </Card>
      </div>

      {/* V1.4 Targeted Reassessment Before/After Outcome */}
      {result.targetedOutcome && (
        <Card className="border-primary/30 bg-primary/5">
          <CardHeader>
            <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
              <div>
                <CardTitle className="text-base">Targeted Reassessment Outcome</CardTitle>
                <CardDescription>{result.targetedOutcome.outcomeSummary}</CardDescription>
              </div>
              <Badge variant="outline">
                {result.targetedOutcome.overallNextAction.replace(/_/g, ' ')}
              </Badge>
            </div>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              {result.targetedOutcome.targets.map((t) => (
                <div
                  key={`${t.granularity}-${t.conceptId}`}
                  className="rounded-lg border border-border bg-card p-3 space-y-1.5"
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-sm font-medium text-foreground">{t.conceptName}</span>
                    {t.comparableImprovement ? (
                      <Badge className="bg-emerald-500/15 text-emerald-700 dark:text-emerald-300 border-emerald-500/30">
                        Improved
                      </Badge>
                    ) : t.stalledProgress ? (
                      <Badge className="bg-amber-500/15 text-amber-700 dark:text-amber-300 border-amber-500/30">
                        Stalled Progress
                      </Badge>
                    ) : (
                      <Badge variant="secondary">{t.afterEvidenceStatus ?? 'UPDATED'}</Badge>
                    )}
                  </div>
                  <div className="text-xs text-muted-foreground flex flex-wrap gap-3">
                    <span>
                      Before:{' '}
                      {t.beforeProficiency != null ? `${t.beforeProficiency.toFixed(1)}%` : 'UNKNOWN'}
                    </span>
                    <span>
                      After:{' '}
                      {t.afterProficiency != null ? `${t.afterProficiency.toFixed(1)}%` : 'UNKNOWN'}
                    </span>
                    {t.proficiencyDelta != null && (
                      <span
                        className={cn(
                          'font-medium',
                          t.proficiencyDelta > 0
                            ? 'text-emerald-600 dark:text-emerald-400'
                            : t.proficiencyDelta < 0
                            ? 'text-destructive'
                            : 'text-muted-foreground'
                        )}
                      >
                        Delta: {t.proficiencyDelta > 0 ? '+' : ''}
                        {t.proficiencyDelta.toFixed(1)}%
                      </span>
                    )}
                  </div>
                  {(t.updatedStrategy || t.strategyAdaptationExplanation) && (
                    <div className="pt-1 border-t border-border/60 text-[11px] text-muted-foreground space-y-0.5">
                      {t.updatedStrategy && (
                        <p>
                          Strategy:{' '}
                          {t.previousStrategy ? `${t.previousStrategy.replaceAll('_', ' ')} → ` : ''}
                          <strong className="text-foreground">{t.updatedStrategy.replaceAll('_', ' ')}</strong>
                        </p>
                      )}
                      {t.strategyAdaptationExplanation && <p>{t.strategyAdaptationExplanation}</p>}
                    </div>
                  )}
                </div>
              ))}
            </div>
            <div className="flex flex-wrap gap-2 pt-1">
              <Link to="/competencies">
                <Button size="sm">
                  View Updated Mastery
                </Button>
              </Link>
              <Link to="/roadmap">
                <Button size="sm" variant="outline">
                  Continue Learning Roadmap
                </Button>
              </Link>
            </div>
          </CardContent>
        </Card>
      )}

      {/* Skill-Wise Performance Chart (Recharts) */}
      <Card>
        <CardHeader>
          <CardTitle>Skill-Wise Competency Scores</CardTitle>
          <CardDescription>
            Deterministic percentage score per skill (100 × correct / questions in skill).
          </CardDescription>
        </CardHeader>
        <CardContent>
          <div className="h-72 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData} margin={{ top: 10, right: 16, left: 0, bottom: 24 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="hsl(var(--border))" />
                <XAxis
                  dataKey="skill"
                  tick={{ fontSize: 12, fill: 'hsl(var(--muted-foreground))' }}
                  interval={0}
                  angle={-15}
                  textAnchor="end"
                  height={50}
                />
                <YAxis
                  domain={[0, 100]}
                  tick={{ fontSize: 12, fill: 'hsl(var(--muted-foreground))' }}
                  unit="%"
                />
                <Tooltip
                  formatter={(value) => [`${Number(value).toFixed(1)}%`, 'Score']}
                />
                <Bar dataKey="score" fill="hsl(var(--primary))" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
          <div className="mt-4 grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            {result.skillScores.map((s) => (
              <div
                key={s.skillId}
                className="flex items-center justify-between gap-2 rounded-md border border-border px-3 py-2 text-xs"
              >
                <div className="min-w-0">
                  <p className="font-medium text-foreground truncate">{s.skillName}</p>
                  <p className="text-muted-foreground">
                    {Number(s.score).toFixed(1)}% · {s.questionCount} questions
                  </p>
                </div>
                <span title={evidenceStatusDescription(s.evidenceStatus)}>
                  <Badge variant={s.evidenceStatus === 'MEASURED' ? 'default' : 'secondary'}>
                    {formatEvidenceStatusLabel(s.evidenceStatus ?? 'MEASURED')}
                  </Badge>
                </span>
              </div>
            ))}
          </div>
        </CardContent>
      </Card>

      {/* Topic & Subtopic Granular Breakdown (V1.2) */}
      {((result.topicScores && result.topicScores.length > 0) ||
        (result.subtopicScores && result.subtopicScores.length > 0)) && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          {result.topicScores && result.topicScores.length > 0 && (
            <Card>
              <CardHeader>
                <CardTitle>Topic Breakdown</CardTitle>
                <CardDescription>
                  Topic mastery requires at least 3 questions for MEASURED status.
                </CardDescription>
              </CardHeader>
              <CardContent className="space-y-2.5">
                {result.topicScores.map((t) => (
                  <div
                    key={t.topicId}
                    className="flex items-center justify-between gap-3 rounded-md border border-border px-3 py-2 text-xs"
                  >
                    <div className="min-w-0">
                      <p className="font-medium text-foreground truncate">{t.topicName}</p>
                      <p className="text-muted-foreground">
                        {Number(t.score).toFixed(1)}% ({t.correctCount}/{t.questionCount} correct)
                      </p>
                    </div>
                    <span title={evidenceStatusDescription(t.evidenceStatus)}>
                      <Badge variant={t.evidenceStatus === 'MEASURED' ? 'default' : 'secondary'}>
                        {formatEvidenceStatusLabel(t.evidenceStatus)}
                      </Badge>
                    </span>
                  </div>
                ))}
              </CardContent>
            </Card>
          )}

          {result.subtopicScores && result.subtopicScores.length > 0 && (
            <Card>
              <CardHeader>
                <CardTitle>Subtopic Breakdown</CardTitle>
                <CardDescription>
                  Subtopic mastery requires at least 2 questions for MEASURED status.
                </CardDescription>
              </CardHeader>
              <CardContent className="space-y-2.5">
                {result.subtopicScores.map((st) => (
                  <div
                    key={st.subtopicId}
                    className="flex items-center justify-between gap-3 rounded-md border border-border px-3 py-2 text-xs"
                  >
                    <div className="min-w-0">
                      <p className="font-medium text-foreground truncate">{st.subtopicName}</p>
                      <p className="text-muted-foreground">
                        {Number(st.score).toFixed(1)}% ({st.correctCount}/{st.questionCount} correct)
                      </p>
                    </div>
                    <span title={evidenceStatusDescription(st.evidenceStatus)}>
                      <Badge variant={st.evidenceStatus === 'MEASURED' ? 'default' : 'secondary'}>
                        {formatEvidenceStatusLabel(st.evidenceStatus)}
                      </Badge>
                    </span>
                  </div>
                ))}
              </CardContent>
            </Card>
          )}
        </div>
      )}

      {/* Question Review */}
      <div className="space-y-4">
        <h2 className="text-lg font-semibold text-foreground">Question Review &amp; Explanations</h2>
        <div className="space-y-3">
          {result.questionReviews.map((item, idx) => (
            <Card key={item.questionId}>
              <CardContent className="p-5 space-y-3">
                <div className="flex items-start justify-between gap-3">
                  <div className="space-y-1">
                    <div className="flex items-center gap-2 flex-wrap">
                      <Badge variant="secondary">{item.skillName}</Badge>
                      <Badge variant="outline">{item.difficulty}</Badge>
                    </div>
                    <p className="text-sm font-medium text-foreground pt-1">
                      {idx + 1}. {item.prompt}
                    </p>
                  </div>
                  <span
                    className={cn(
                      'inline-flex items-center gap-1 text-xs font-medium shrink-0',
                      item.correct && 'text-green-600 dark:text-green-400',
                      !item.correct && !item.unanswered && 'text-destructive',
                      item.unanswered && 'text-muted-foreground'
                    )}
                  >
                    {item.correct && <CheckCircle2 className="h-4 w-4" />}
                    {!item.correct && !item.unanswered && <XCircle className="h-4 w-4" />}
                    {item.unanswered && <MinusCircle className="h-4 w-4" />}
                    {item.correct ? 'Correct' : item.unanswered ? 'Unanswered' : 'Incorrect'}
                  </span>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
                  {item.options.map((opt) => {
                    const isCorrect = opt.id === item.correctOptionId
                    const isSelected = opt.id === item.selectedOptionId
                    return (
                      <div
                        key={opt.id}
                        className={cn(
                          'rounded-md border px-3 py-2',
                          isCorrect &&
                            'border-green-300 bg-green-50 text-green-900 dark:border-green-800 dark:bg-green-950/30 dark:text-green-300',
                          isSelected &&
                            !isCorrect &&
                            'border-destructive/40 bg-destructive/5 text-destructive',
                          !isCorrect && !isSelected && 'border-border text-muted-foreground'
                        )}
                      >
                        <span className="font-mono uppercase mr-1.5">{opt.id}.</span>
                        {opt.text}
                      </div>
                    )
                  })}
                </div>

                <p className="text-xs text-muted-foreground bg-muted/40 rounded-md p-2.5">
                  <strong className="text-foreground">Explanation:</strong> {item.explanation}
                </p>
              </CardContent>
            </Card>
          ))}
        </div>
      </div>
    </div>
  )
}


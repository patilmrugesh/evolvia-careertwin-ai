import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import {
  AlertCircle,
  AlertTriangle,
  ArrowRight,
  Compass,
  Heart,
  Info,
  Loader2,
  ShieldCheck,
} from 'lucide-react'
import { fetchRecommendations } from '@/services/api'
import { type RecommendationsResponse } from '@/types/api'
import { Button } from '@/components/ui/Button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card'
import { Badge } from '@/components/ui/Badge'
import { cn } from '@/lib/utils'

/**
 * Career Intelligence & Recommendations Page (V0.4).
 *
 * Clearly separates:
 * - Measured Match % (achievement across assessed skills)
 * - Assessment Coverage % (portion of role weight measured; >= 60% required for ranking)
 * - Unassessed (UNKNOWN) skills vs measured zero scores
 * - Interest alignment (displayed separately; excluded from technical score)
 */
export function CareerIntelligencePage() {
  const [data, setData] = useState<RecommendationsResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [retryTick, setRetryTick] = useState(0)

  function handleRetry() {
    setLoading(true)
    setErrorMessage(null)
    setRetryTick((t) => t + 1)
  }

  useEffect(() => {
    let cancelled = false

    fetchRecommendations()
      .then((res) => {
        if (cancelled) return
        setData(res)
        setLoading(false)
      })
      .catch((err: unknown) => {
        if (cancelled) return
        setErrorMessage(
          err instanceof Error ? err.message : 'Failed to load career recommendations.'
        )
        setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [retryTick])

  if (loading) {
    return (
      <div className="flex items-center justify-center py-20 text-muted-foreground gap-2 text-sm">
        <Loader2 className="h-4 w-4 animate-spin" />
        Computing career intelligence from validated assessments...
      </div>
    )
  }

  if (errorMessage || !data) {
    return (
      <Card className="max-w-lg mx-auto">
        <CardContent className="p-6 space-y-4">
          <div className="flex items-start gap-3 text-destructive">
            <AlertCircle className="h-5 w-5 shrink-0 mt-0.5" />
            <div className="space-y-1">
              <p className="text-sm font-medium">Career intelligence unavailable</p>
              <p className="text-xs text-muted-foreground">{errorMessage}</p>
            </div>
          </div>
          <Button size="sm" variant="outline" onClick={handleRetry}>
            Try again
          </Button>
        </CardContent>
      </Card>
    )
  }

  const chartData = data.recommendations.map((rec) => ({
    role: rec.roleName,
    measuredMatch: rec.measuredMatch !== null ? Number(rec.measuredMatch) : null,
    coverage: Number(rec.assessmentCoverage),
    hasMeasured: rec.measuredMatch !== null,
  }))

  return (
    <div className="space-y-8">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="space-y-1">
          <div className="flex items-center gap-2 text-primary text-xs font-medium uppercase tracking-wide">
            <Compass className="h-4 w-4" />
            Career Intelligence
          </div>
          <h1 className="text-2xl font-semibold tracking-tight text-foreground">
            Role Recommendations &amp; Evidence Coverage
          </h1>
          <p className="text-sm text-muted-foreground">
            Deterministic alignment computed from your latest server-graded skill assessments.
          </p>
        </div>
        <Link to="/assessments">
          <Button variant="outline">
            Take Another Assessment
            <ArrowRight className="h-4 w-4" />
          </Button>
        </Link>
      </div>

      {/* No Assessment History Banner */}
      {!data.hasAnyMeasuredSkills && (
        <Card className="border-amber-300 bg-amber-50/70 dark:border-amber-800 dark:bg-amber-950/20">
          <CardContent className="p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div className="flex items-start gap-3">
              <AlertTriangle className="h-5 w-5 text-amber-600 dark:text-amber-400 shrink-0 mt-0.5" />
              <div className="space-y-1 text-sm">
                <p className="font-medium text-foreground">
                  No validated assessment evidence yet
                </p>
                <p className="text-xs text-muted-foreground">
                  Every role currently shows <strong>Insufficient Evidence</strong> with no
                  misleading match score. Complete a technical assessment to measure your baseline
                  skills.
                </p>
              </div>
            </div>
            <Link to="/assessments">
              <Button size="sm">Start Assessment</Button>
            </Link>
          </CardContent>
        </Card>
      )}

      {/* Ranking Basis Notice */}
      <Card className="bg-muted/30">
        <CardContent className="p-4 flex items-start gap-3 text-xs text-muted-foreground">
          <Info className="h-4 w-4 text-primary shrink-0 mt-0.5" />
          <p className="leading-relaxed">
            <strong className="text-foreground">Ranking basis:</strong> {data.rankingBasis}
          </p>
        </CardContent>
      </Card>

      {/* Career Comparison Chart */}
      {data.hasAnyMeasuredSkills && (
        <Card>
          <CardHeader>
            <CardTitle className="text-base">Career Comparison: Measured Match vs Coverage</CardTitle>
            <CardDescription>
              Roles below {data.minimumCoverageThreshold}% assessment coverage are not ranked as
              reliable matches.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <div className="h-72 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chartData} margin={{ top: 10, right: 16, left: 0, bottom: 16 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="hsl(var(--border))" />
                  <XAxis
                    dataKey="role"
                    tick={{ fontSize: 12, fill: 'hsl(var(--muted-foreground))' }}
                  />
                  <YAxis
                    domain={[0, 100]}
                    unit="%"
                    tick={{ fontSize: 12, fill: 'hsl(var(--muted-foreground))' }}
                  />
                  <Tooltip
                    formatter={(value, name) => {
                      if (value === null || value === undefined) {
                        return ['Unassessed (no measured skills)', 'Measured Match']
                      }
                      return [
                        `${Number(value).toFixed(1)}%`,
                        name === 'measuredMatch' ? 'Measured Match' : 'Assessment Coverage',
                      ]
                    }}
                  />
                  <Legend />
                  <Bar
                    dataKey="measuredMatch"
                    name="Measured Match %"
                    fill="hsl(var(--primary))"
                    radius={[6, 6, 0, 0]}
                  />
                  <Bar
                    dataKey="coverage"
                    name="Assessment Coverage %"
                    fill="#94a3b8"
                    radius={[6, 6, 0, 0]}
                  />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </CardContent>
        </Card>
      )}

      {/* Career Match Cards */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {data.recommendations.map((rec) => {
          const isSufficient = rec.evidenceStatus === 'SUFFICIENT_EVIDENCE'
          const matchLabel =
            rec.measuredMatch !== null ? `${rec.measuredMatch.toFixed(1)}%` : 'Unassessed'

          return (
            <Card
              key={rec.roleId}
              className={cn(
                'flex flex-col justify-between',
                isSufficient && rec.rank === 1 && 'border-primary/50 ring-1 ring-primary/20'
              )}
            >
              <CardHeader className="space-y-3">
                <div className="flex items-center justify-between gap-2 flex-wrap">
                  {rec.eligibleForRanking && rec.rank !== null ? (
                    <Badge>Rank #{rec.rank} · Eligible</Badge>
                  ) : (
                    <Badge variant="outline">Insufficient Evidence</Badge>
                  )}
                  {rec.interestAligned && (
                    <Badge variant="secondary">
                      <Heart className="h-3 w-3" />
                      Matches Interest
                    </Badge>
                  )}
                </div>

                <div>
                  <CardTitle>{rec.roleName}</CardTitle>
                  <CardDescription className="mt-1">{rec.description}</CardDescription>
                </div>
              </CardHeader>

              <CardContent className="space-y-5">
                {/* Match & Coverage Metrics */}
                <div className="grid grid-cols-2 gap-3 rounded-lg border border-border bg-muted/30 p-3">
                  <div>
                    <p className="text-[11px] text-muted-foreground">Measured Match</p>
                    <p
                      className={cn(
                        'text-xl font-semibold',
                        rec.measuredMatch !== null ? 'text-primary' : 'text-muted-foreground'
                      )}
                    >
                      {matchLabel}
                    </p>
                  </div>
                  <div>
                    <p className="text-[11px] text-muted-foreground">Assessment Coverage</p>
                    <p className="text-xl font-semibold text-foreground">
                      {rec.assessmentCoverage.toFixed(0)}%
                    </p>
                    <p className="text-[11px] text-muted-foreground">
                      {rec.measuredSkillCount}/{rec.requiredSkillCount} skills
                    </p>
                  </div>
                </div>

                {/* Coverage Progress Bar */}
                <div className="space-y-1">
                  <div className="flex justify-between text-[11px] text-muted-foreground">
                    <span>Evidence Coverage</span>
                    <span>Min {data.minimumCoverageThreshold}% to rank</span>
                  </div>
                  <div className="h-2 w-full rounded-full bg-muted overflow-hidden">
                    <div
                      className={cn(
                        'h-full transition-all',
                        isSufficient ? 'bg-primary' : 'bg-amber-500'
                      )}
                      style={{ width: `${Math.min(100, rec.assessmentCoverage)}%` }}
                    />
                  </div>
                </div>

                {/* Explainable Summary */}
                <p className="text-xs text-muted-foreground leading-relaxed">{rec.summary}</p>

                {/* Strengths / Improvements / Unassessed */}
                <div className="space-y-2.5 text-xs">
                  {rec.strengths.length > 0 && (
                    <div className="space-y-1">
                      <p className="font-medium text-foreground flex items-center gap-1">
                        <ShieldCheck className="h-3.5 w-3.5 text-green-600 dark:text-green-400" />
                        Strengths
                      </p>
                      <div className="flex flex-wrap gap-1">
                        {rec.strengths.map((s) => (
                          <Badge key={s} variant="secondary">
                            {s}
                          </Badge>
                        ))}
                      </div>
                    </div>
                  )}

                  {rec.improvementAreas.length > 0 && (
                    <div className="space-y-1">
                      <p className="font-medium text-foreground">Priority Improvement Areas</p>
                      <div className="flex flex-wrap gap-1">
                        {rec.improvementAreas.map((s) => (
                          <Badge key={s} variant="outline">
                            {s}
                          </Badge>
                        ))}
                      </div>
                    </div>
                  )}

                  {rec.unassessedSkills.length > 0 && (
                    <div className="space-y-1">
                      <p className="font-medium text-amber-700 dark:text-amber-400">
                        Unassessed Skills (Unknown)
                      </p>
                      <div className="flex flex-wrap gap-1">
                        {rec.unassessedSkills.map((s) => (
                          <Badge key={s} variant="outline">
                            {s}
                          </Badge>
                        ))}
                      </div>
                    </div>
                  )}
                </div>

                <div className="pt-2 border-t border-border flex flex-col gap-2">
                  <Link to={`/careers/${rec.roleId}/gaps`}>
                    <Button variant={isSufficient ? 'primary' : 'outline'} className="w-full">
                      View Skill-Gap Analysis
                      <ArrowRight className="h-4 w-4" />
                    </Button>
                  </Link>
                </div>
              </CardContent>
            </Card>
          )
        })}
      </div>
    </div>
  )
}


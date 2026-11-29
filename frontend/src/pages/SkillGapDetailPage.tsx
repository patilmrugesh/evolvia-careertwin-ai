import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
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
  ArrowLeft,
  ArrowRight,
  CheckCircle2,
  ClipboardCheck,
  HelpCircle,
  Loader2,
} from 'lucide-react'
import { fetchSkillGaps } from '@/services/api'
import { type SkillGapAnalysisResponse } from '@/types/api'
import { Button } from '@/components/ui/Button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card'
import { Badge } from '@/components/ui/Badge'
import { cn } from '@/lib/utils'

/**
 * Detailed Per-Role Skill-Gap Analysis Page (V0.4).
 *
 * Displays:
 * - Current vs Required proficiency chart (Recharts)
 * - Prioritized measured skill gaps (NEEDS_IMPROVEMENT)
 * - Unassessed skills (UNKNOWN) recommending assessment first
 * - Skills meeting targets (REQUIREMENT_MET)
 */
export function SkillGapDetailPage() {
  const { roleId } = useParams<{ roleId: string }>()

  const [analysis, setAnalysis] = useState<SkillGapAnalysisResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)

  useEffect(() => {
    if (!roleId) return
    let cancelled = false

    fetchSkillGaps(roleId)
      .then((res) => {
        if (cancelled) return
        setAnalysis(res)
        setLoading(false)
      })
      .catch((err: unknown) => {
        if (cancelled) return
        setErrorMessage(err instanceof Error ? err.message : 'Failed to load skill-gap analysis.')
        setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [roleId])

  if (loading) {
    return (
      <div className="flex items-center justify-center py-20 text-muted-foreground gap-2 text-sm">
        <Loader2 className="h-4 w-4 animate-spin" />
        Analyzing required competencies and skill gaps...
      </div>
    )
  }

  if (errorMessage || !analysis) {
    return (
      <Card className="max-w-lg mx-auto">
        <CardContent className="p-6 space-y-4">
          <div className="flex items-start gap-3 text-destructive">
            <AlertCircle className="h-5 w-5 shrink-0 mt-0.5" />
            <div className="space-y-1">
              <p className="text-sm font-medium">Skill-gap analysis unavailable</p>
              <p className="text-xs text-muted-foreground">{errorMessage}</p>
            </div>
          </div>
          <Link to="/careers">
            <Button variant="outline" size="sm">
              <ArrowLeft className="h-4 w-4" />
              Back to Career Match
            </Button>
          </Link>
        </CardContent>
      </Card>
    )
  }

  const chartData = analysis.skills.map((s) => ({
    skill: s.status === 'UNKNOWN' ? `${s.skillName} (Unassessed)` : s.skillName,
    measured: s.measuredScore !== null ? Number(s.measuredScore) : null,
    required: Number(s.requiredLevel),
    isUnknown: s.status === 'UNKNOWN',
  }))

  const improvements = analysis.skills.filter((s) => s.status === 'NEEDS_IMPROVEMENT')
  const unknowns = analysis.skills.filter((s) => s.status === 'UNKNOWN')
  const met = analysis.skills.filter((s) => s.status === 'REQUIREMENT_MET')

  return (
    <div className="space-y-8">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="space-y-1">
          <Link
            to="/careers"
            className="inline-flex items-center gap-1 text-xs text-muted-foreground hover:text-foreground"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            Back to Career Recommendations
          </Link>
          <h1 className="text-2xl font-semibold tracking-tight text-foreground">
            {analysis.roleName} — Skill-Gap Analysis
          </h1>
          <p className="text-sm text-muted-foreground">{analysis.description}</p>
        </div>

        <Link to="/assessments">
          <Button>
            <ClipboardCheck className="h-4 w-4" />
            Take Assessment
          </Button>
        </Link>
      </div>

      {/* KPI Strip */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-5 space-y-1">
            <p className="text-xs text-muted-foreground">Measured Match</p>
            <p className="text-2xl font-semibold text-primary">
              {analysis.measuredMatch !== null ? `${analysis.measuredMatch.toFixed(1)}%` : 'Unassessed'}
            </p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-5 space-y-1">
            <p className="text-xs text-muted-foreground">Assessment Coverage</p>
            <p className="text-2xl font-semibold text-foreground">
              {analysis.assessmentCoverage.toFixed(0)}%
            </p>
            <p className="text-xs text-muted-foreground">
              {analysis.measuredSkillCount}/{analysis.requiredSkillCount} measured
            </p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-5 space-y-1">
            <p className="text-xs text-muted-foreground">Targets Met / Gaps</p>
            <p className="text-2xl font-semibold text-foreground">
              {analysis.requirementMetCount} / {analysis.needsImprovementCount}
            </p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-5 space-y-1">
            <p className="text-xs text-muted-foreground">Unassessed Skills</p>
            <p className="text-2xl font-semibold text-foreground">{analysis.unassessedCount}</p>
          </CardContent>
        </Card>
      </div>

      {/* Current vs Required Proficiency Chart */}
      <Card>
        <CardHeader>
          <CardTitle className="text-base">Current Measured vs Required Proficiency</CardTitle>
          <CardDescription>
            Unassessed skills (UNKNOWN) omit the measured bar so they are never confused with a
            measured 0%.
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
                  unit="%"
                  tick={{ fontSize: 12, fill: 'hsl(var(--muted-foreground))' }}
                />
                <Tooltip
                  formatter={(value, name) => {
                    if (value === null || value === undefined) {
                      return ['Unassessed (UNKNOWN)', 'Measured Score']
                    }
                    return [
                      `${Number(value).toFixed(1)}%`,
                      name === 'measured' ? 'Measured Score' : 'Required Target',
                    ]
                  }}
                />
                <Legend />
                <Bar
                  dataKey="measured"
                  name="Measured Score %"
                  fill="hsl(var(--primary))"
                  radius={[6, 6, 0, 0]}
                />
                <Bar
                  dataKey="required"
                  name="Required Target %"
                  fill="#cbd5e1"
                  radius={[6, 6, 0, 0]}
                />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </CardContent>
      </Card>

      {/* Unassessed Skills (Assessment First) */}
      {unknowns.length > 0 && (
        <div className="space-y-3">
          <div className="flex items-center gap-2">
            <HelpCircle className="h-4 w-4 text-amber-600 dark:text-amber-400" />
            <h2 className="text-lg font-semibold text-foreground">
              Unassessed Skills — Assessment Recommended First
            </h2>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {unknowns.map((item) => (
              <Card key={item.skillId} className="border-amber-300/70 dark:border-amber-800/70">
                <CardContent className="p-5 space-y-2">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-medium text-sm text-foreground">{item.skillName}</span>
                    <Badge variant="outline">UNKNOWN · Weight {Number(item.weight)}%</Badge>
                  </div>
                  <p className="text-xs text-muted-foreground">
                    Target: {Number(item.requiredLevel)}% · Gap &amp; priority remain unknown until
                    assessed (not treated as zero).
                  </p>
                  <p className="text-xs text-amber-700 dark:text-amber-400">
                    {item.recommendationNote}
                  </p>
                </CardContent>
              </Card>
            ))}
          </div>
        </div>
      )}

      {/* Prioritized Measured Gaps */}
      <div className="space-y-3">
        <div className="flex items-center gap-2">
          <AlertTriangle className="h-4 w-4 text-primary" />
          <h2 className="text-lg font-semibold text-foreground">
            Prioritized Measured Skill Gaps
          </h2>
        </div>

        {improvements.length === 0 ? (
          <Card className="border-dashed">
            <CardContent className="p-5 text-sm text-muted-foreground">
              {analysis.measuredSkillCount === 0
                ? 'No measured skills yet for this role. Complete an assessment to identify prioritized gaps.'
                : 'No measured skill gaps — every assessed skill meets or exceeds its target proficiency.'}
            </CardContent>
          </Card>
        ) : (
          <div className="space-y-3">
            {improvements.map((item, idx) => (
              <Card key={item.skillId}>
                <CardContent className="p-5 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
                  <div className="space-y-1.5">
                    <div className="flex items-center gap-2 flex-wrap">
                      <Badge>Priority #{idx + 1}</Badge>
                      <span className="font-medium text-sm text-foreground">{item.skillName}</span>
                      <Badge variant="outline">Weight {Number(item.weight)}%</Badge>
                    </div>
                    <p className="text-xs text-muted-foreground">{item.recommendationNote}</p>
                    {item.sourceAttemptId && item.assessedAt && (
                      <p className="text-[11px] text-muted-foreground">
                        Measured {new Date(item.assessedAt).toLocaleString()} ·{' '}
                        <Link
                          to={`/assessments/${item.sourceAttemptId}/results`}
                          className="text-primary hover:underline inline-flex items-center gap-0.5"
                        >
                          Source assessment
                          <ArrowRight className="h-3 w-3" />
                        </Link>
                      </p>
                    )}
                  </div>

                  <div className="grid grid-cols-3 gap-4 text-right shrink-0">
                    <div>
                      <p className="text-[11px] text-muted-foreground">Measured</p>
                      <p className={cn('text-base font-semibold', item.measuredScore === 0 ? 'text-destructive' : 'text-foreground')}>
                        {item.measuredScore?.toFixed(1)}%
                      </p>
                    </div>
                    <div>
                      <p className="text-[11px] text-muted-foreground">Required</p>
                      <p className="text-base font-semibold text-foreground">
                        {Number(item.requiredLevel).toFixed(0)}%
                      </p>
                    </div>
                    <div>
                      <p className="text-[11px] text-muted-foreground">Gap / Priority</p>
                      <p className="text-base font-semibold text-primary">
                        -{item.gap?.toFixed(1)} ({item.priority?.toFixed(2)})
                      </p>
                    </div>
                  </div>
                </CardContent>
              </Card>
            ))}
          </div>
        )}
      </div>

      {/* Strengths */}
      {met.length > 0 && (
        <div className="space-y-3">
          <div className="flex items-center gap-2">
            <CheckCircle2 className="h-4 w-4 text-green-600 dark:text-green-400" />
            <h2 className="text-lg font-semibold text-foreground">Strengths (Target Met)</h2>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {met.map((item) => (
              <Card key={item.skillId} className="border-green-200 dark:border-green-900">
                <CardContent className="p-4 space-y-1.5">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-medium text-sm text-foreground">{item.skillName}</span>
                    <Badge variant="secondary">Weight {Number(item.weight)}%</Badge>
                  </div>
                  <p className="text-sm font-semibold text-green-700 dark:text-green-400">
                    {item.measuredScore?.toFixed(1)}% (Target {Number(item.requiredLevel).toFixed(0)}%)
                  </p>
                  {item.sourceAttemptId && (
                    <Link
                      to={`/assessments/${item.sourceAttemptId}/results`}
                      className="text-[11px] text-primary hover:underline inline-flex items-center gap-0.5"
                    >
                      View source assessment
                      <ArrowRight className="h-3 w-3" />
                    </Link>
                  )}
                </CardContent>
              </Card>
            ))}
          </div>
        </div>
      )}
    </div>
  )
}


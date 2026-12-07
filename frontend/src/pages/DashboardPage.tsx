import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  AlertTriangle,
  ArrowRight,
  Award,
  BookOpen,
  Compass,
  Map,
  Target,
  UserCheck,
} from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { fetchDashboard } from '@/services/api'
import type { DashboardResponse } from '@/types/api'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'

export function DashboardPage() {
  const [dashboard, setDashboard] = useState<DashboardResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [retryTick, setRetryTick] = useState(0)

  function handleRetry() {
    setLoading(true)
    setError(null)
    setRetryTick((t) => t + 1)
  }

  useEffect(() => {
    let active = true
    fetchDashboard()
      .then((data) => {
        if (active) setDashboard(data)
      })
      .catch((err) => {
        if (active) setError(err instanceof Error ? err.message : 'Unable to load dashboard')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [retryTick])

  if (loading) {
    return <Card className="p-6 text-sm text-muted-foreground">Loading your Career Digital Twin dashboard...</Card>
  }

  if (error || !dashboard) {
    return (
      <Card className="p-6 border-destructive/30 bg-destructive/5">
        <div className="space-y-3" role="alert">
          <p className="text-sm text-destructive">{error ?? 'Dashboard unavailable'}</p>
          <Button size="sm" variant="outline" onClick={handleRetry}>
            Try again
          </Button>
        </div>
      </Card>
    )
  }

  const {
    profile,
    latestAssessment,
    validatedCompetencies,
    recommendations,
    selectedCareerGoal,
    activeRoadmap,
    currentLearningObjective,
    nextRecommendedAction,
  } = dashboard

  const competencyChartData = validatedCompetencies.map((c) => ({
    skill: c.skillName,
    score: c.score ?? 0,
  }))

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-foreground">
            {profile ? `Welcome back, ${profile.fullName}` : 'Career Digital Twin Dashboard'}
          </h1>
          <p className="text-sm text-muted-foreground mt-1">
            Understand → Assess → Analyze → Personalize → Learn → Reassess → Adapt
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Link to="/assessments">
            <Button variant="outline" size="sm">
              Take Assessment
            </Button>
          </Link>
          <Link to="/roadmap">
            <Button size="sm">
              <Map className="h-4 w-4" />
              {activeRoadmap ? 'Manage Roadmaps' : 'Build Roadmap'}
            </Button>
          </Link>
        </div>
      </div>

      {/* Next Recommended Action */}
      <Card className="p-5 border-primary/30 bg-primary/5">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="space-y-1">
            <div className="inline-flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-primary">
              <Compass className="h-3.5 w-3.5" />
              Next Recommended Action
            </div>
            <h2 className="text-lg font-semibold text-foreground">{nextRecommendedAction.title}</h2>
            <p className="text-sm text-muted-foreground">{nextRecommendedAction.description}</p>
          </div>
          <Link to={nextRecommendedAction.ctaHref} className="shrink-0">
            <Button>
              {nextRecommendedAction.ctaLabel}
              <ArrowRight className="h-4 w-4" />
            </Button>
          </Link>
        </div>
      </Card>

      {/* Outdated Roadmap Alert */}
      {activeRoadmap?.outdatedEvidence && (
        <div
          role="status"
          className="rounded-xl border border-amber-500/40 bg-amber-500/10 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
        >
          <div className="flex items-start gap-3">
            <AlertTriangle className="h-5 w-5 text-amber-600 shrink-0 mt-0.5" />
            <div>
              <p className="text-sm font-semibold text-foreground">Roadmap update available</p>
              <p className="text-xs text-muted-foreground">{activeRoadmap.reassessmentGuidance}</p>
            </div>
          </div>
          <Link to={`/roadmap/${activeRoadmap.id}`} className="shrink-0">
            <Button size="sm" variant="outline">
              Review & Regenerate
            </Button>
          </Link>
        </div>
      )}

      {/* Summary KPI Row */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Card className="p-4 space-y-1">
          <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
            <UserCheck className="h-3.5 w-3.5" />
            Profile Status
          </div>
          <div className="text-base font-semibold text-foreground truncate">
            {profile ? `${profile.branch} · Year ${profile.academicYear}` : 'Incomplete'}
          </div>
          <Link to={profile ? '/profile' : '/onboarding'} className="text-xs text-primary hover:underline">
            {profile ? 'Edit profile' : 'Complete onboarding'}
          </Link>
        </Card>

        <Card className="p-4 space-y-1">
          <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
            <Award className="h-3.5 w-3.5" />
            Latest Assessment
          </div>
          <div className="text-base font-semibold text-foreground">
            {latestAssessment ? `${latestAssessment.overallScore ?? 0}% overall` : 'No attempts yet'}
          </div>
          <div className="text-xs text-muted-foreground truncate">
            {latestAssessment ? latestAssessment.roleName : 'Validated scores come from assessments only'}
          </div>
        </Card>

        <Card className="p-4 space-y-1">
          <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
            <Target className="h-3.5 w-3.5" />
            Selected Career Goal
          </div>
          <div className="text-base font-semibold text-foreground truncate">
            {selectedCareerGoal ? selectedCareerGoal.roleName : 'Not selected yet'}
          </div>
          <div className="text-xs text-muted-foreground">
            {selectedCareerGoal
              ? `${selectedCareerGoal.measuredMatch !== null ? `Match ${selectedCareerGoal.measuredMatch}%` : 'Unassessed'} · Coverage ${selectedCareerGoal.assessmentCoverage}%`
              : 'Choose any career target'}
          </div>
        </Card>

        <Card className="p-4 space-y-1">
          <div className="flex items-center gap-1.5 text-xs text-muted-foreground">
            <BookOpen className="h-3.5 w-3.5" />
            Learning Progress
          </div>
          <div className="text-base font-semibold text-foreground">
            {activeRoadmap
              ? `${activeRoadmap.completedTasks}/${activeRoadmap.totalTasks} tasks (${activeRoadmap.completionPercent}%)`
              : 'No active roadmap'}
          </div>
          <div className="text-xs text-muted-foreground">
            Study progress ≠ validated competency
          </div>
        </Card>
      </div>

      {/* Main Content Grid */}
      <div className="grid gap-6 lg:grid-cols-2">
        {/* Validated Competencies Chart */}
        <Card className="p-5 space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-base font-semibold text-foreground">Validated Competencies</h2>
              <p className="text-xs text-muted-foreground">
                Latest server-scored assessment results per skill (unassessed skills are omitted, not shown as 0%).
              </p>
            </div>
            <div className="flex items-center gap-3 shrink-0">
              <Link to="/competencies" className="text-xs font-medium text-primary hover:underline">
                Mastery
              </Link>
              <Link to="/assessments" className="text-xs font-medium text-primary hover:underline">
                History
              </Link>
            </div>
          </div>

          {competencyChartData.length === 0 ? (
            <div className="rounded-lg border border-dashed border-border p-6 text-center text-sm text-muted-foreground">
              No validated skill scores yet. Complete an assessment to establish your baseline.
            </div>
          ) : (
            <div className="h-64 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={competencyChartData} margin={{ top: 8, right: 8, left: -16, bottom: 24 }}>
                  <CartesianGrid strokeDasharray="3 3" opacity={0.2} />
                  <XAxis dataKey="skill" tick={{ fontSize: 11 }} interval={0} angle={-20} textAnchor="end" />
                  <YAxis domain={[0, 100]} tick={{ fontSize: 11 }} />
                  <Tooltip formatter={(v) => [`${v}%`, 'Validated Score']} />
                  <Bar dataKey="score" fill="var(--color-primary, #4f46e5)" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </Card>

        {/* Active Roadmap & Current Learning Objective */}
        <Card className="p-5 space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-base font-semibold text-foreground">Active Learning Roadmap</h2>
              <p className="text-xs text-muted-foreground">
                {activeRoadmap
                  ? `${activeRoadmap.roleName} · ${activeRoadmap.weeklyHours}h/week`
                  : 'Generate a roadmap tailored to your chosen career target'}
              </p>
            </div>
            {activeRoadmap && (
              <Link to={`/roadmap/${activeRoadmap.id}`} className="text-xs font-medium text-primary hover:underline">
                Open full plan
              </Link>
            )}
          </div>

          {activeRoadmap && currentLearningObjective ? (
            <div className="rounded-xl border border-border bg-muted/30 p-4 space-y-2">
              <div className="flex items-center justify-between gap-2 text-xs text-muted-foreground">
                <span>Current Objective · Week {currentLearningObjective.weekNumber}</span>
                <span className="font-medium text-primary">{currentLearningObjective.skillName}</span>
              </div>
              <h3 className="font-semibold text-sm text-foreground">{currentLearningObjective.title}</h3>
              <p className="text-xs text-muted-foreground">{currentLearningObjective.objective}</p>
              <div className="pt-2">
                <Link to={`/roadmap/${activeRoadmap.id}`}>
                  <Button size="sm" variant="outline">
                    Continue Learning
                    <ArrowRight className="h-3.5 w-3.5" />
                  </Button>
                </Link>
              </div>
            </div>
          ) : activeRoadmap ? (
            <div className="rounded-xl border border-emerald-500/30 bg-emerald-500/10 p-4 space-y-2">
              <p className="text-sm font-semibold text-foreground">All roadmap tasks completed!</p>
              <p className="text-xs text-muted-foreground">
                Take a fresh assessment to measure your progress and regenerate your roadmap.
              </p>
              <Link to="/assessments">
                <Button size="sm">Take Reassessment</Button>
              </Link>
            </div>
          ) : (
            <div className="rounded-lg border border-dashed border-border p-6 text-center space-y-3">
              <p className="text-sm text-muted-foreground">No active learning roadmap yet.</p>
              <Link to="/roadmap">
                <Button size="sm">Select Career Target</Button>
              </Link>
            </div>
          )}
        </Card>
      </div>

      {/* Career Matches & Prioritized Skill Gaps */}
      <div className="grid gap-6 lg:grid-cols-2">
        <Card className="p-5 space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-foreground">Career Alignment Overview</h2>
            <Link to="/careers" className="text-xs font-medium text-primary hover:underline">
              Full comparison
            </Link>
          </div>
          <p className="text-xs text-muted-foreground">
            Alignment scores reflect curated V1 role targets only, not hiring probability.
          </p>
          <div className="space-y-2.5">
            {recommendations.recommendations.map((rec) => (
              <div key={rec.roleId} className="rounded-lg border border-border p-3 flex items-center justify-between gap-3">
                <div>
                  <div className="font-medium text-sm text-foreground">{rec.roleName}</div>
                  <div className="text-xs text-muted-foreground">
                    Coverage: {rec.assessmentCoverage}% ({rec.measuredSkillCount}/{rec.requiredSkillCount} skills)
                  </div>
                </div>
                <div className="text-right">
                  <div className="text-sm font-semibold text-foreground">
                    {rec.measuredMatch !== null ? `${rec.measuredMatch}%` : 'Insufficient evidence'}
                  </div>
                  <Link to={`/roadmap?roleId=${rec.roleId}`} className="text-xs text-primary hover:underline">
                    Build roadmap
                  </Link>
                </div>
              </div>
            ))}
          </div>
        </Card>

        <Card className="p-5 space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-foreground">
              Prioritized Skill Gaps{selectedCareerGoal ? ` (${selectedCareerGoal.roleName})` : ''}
            </h2>
            {selectedCareerGoal && (
              <Link
                to={`/careers/${selectedCareerGoal.roleId}/gaps`}
                className="text-xs font-medium text-primary hover:underline"
              >
                Gap details
              </Link>
            )}
          </div>
          {!selectedCareerGoal ? (
            <p className="text-sm text-muted-foreground">
              Complete an assessment or select a career target to view skill gaps.
            </p>
          ) : (
            <div className="space-y-2">
              {selectedCareerGoal.skills.slice(0, 6).map((s) => (
                <div key={s.skillId} className="flex items-center justify-between text-xs border-b border-border/60 pb-2 last:border-0">
                  <div>
                    <span className="font-medium text-foreground">{s.skillName}</span>
                    <span className="text-muted-foreground ml-2">
                      {s.status === 'UNKNOWN'
                        ? 'Unassessed'
                        : `${s.measuredScore}% / ${s.requiredLevel}% target`}
                    </span>
                  </div>
                  <span
                    className={`px-2 py-0.5 rounded-full font-medium ${
                      s.status === 'REQUIREMENT_MET'
                        ? 'bg-emerald-500/15 text-emerald-700 dark:text-emerald-300'
                        : s.status === 'UNKNOWN'
                          ? 'bg-amber-500/15 text-amber-700 dark:text-amber-300'
                          : 'bg-rose-500/15 text-rose-700 dark:text-rose-300'
                    }`}
                  >
                    {s.status === 'REQUIREMENT_MET'
                      ? 'Met'
                      : s.status === 'UNKNOWN'
                        ? 'Assess'
                        : `Gap ${s.gap} pts`}
                  </span>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>
    </div>
  )
}

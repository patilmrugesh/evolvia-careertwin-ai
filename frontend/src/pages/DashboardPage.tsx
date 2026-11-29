import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  AlertCircle,
  ArrowRight,
  BookOpen,
  ClipboardCheck,
  Compass,
  GraduationCap,
  Loader2,
  Pencil,
  Sparkles,
  Target,
} from 'lucide-react'
import { useAuth } from '@/features/auth/useAuth'
import { fetchAssessmentHistory, fetchProfile } from '@/services/api'
import { ApiError, type AssessmentHistoryItem } from '@/types/api'
import { Button } from '@/components/ui/Button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card'
import { Badge } from '@/components/ui/Badge'

/**
 * Protected Student Dashboard (V0.3).
 *
 * Displays persisted profile (self-reported skills kept separate)
 * and latest submitted assessment history (no fake career rankings
 * or roadmaps—those arrive in V0.4/V0.5).
 */
export function DashboardPage() {
  const navigate = useNavigate()
  const { email, profile, setProfile } = useAuth()

  const [loading, setLoading] = useState(true)
  const [history, setHistory] = useState<AssessmentHistoryItem[]>([])
  const [errorMessage, setErrorMessage] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false

    Promise.all([fetchProfile(), fetchAssessmentHistory()])
      .then(([loadedProfile, loadedHistory]) => {
        if (cancelled) return
        setProfile(loadedProfile)
        setHistory(loadedHistory)
        setLoading(false)
      })
      .catch((err: unknown) => {
        if (cancelled) return
        if (err instanceof ApiError && err.status === 404) {
          navigate('/onboarding', { replace: true })
          return
        }
        setErrorMessage(err instanceof Error ? err.message : 'Failed to load your dashboard.')
        setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [navigate, setProfile])

  if (loading) {
    return (
      <div className="flex items-center justify-center py-20 text-muted-foreground gap-2 text-sm">
        <Loader2 className="h-4 w-4 animate-spin" />
        Loading your student workspace...
      </div>
    )
  }

  if (errorMessage) {
    return (
      <div className="max-w-lg mx-auto">
        <Card>
          <CardContent className="p-6 flex items-start gap-3 text-destructive">
            <AlertCircle className="h-5 w-5 shrink-0 mt-0.5" />
            <div className="space-y-1">
              <p className="font-medium text-sm">Could not load dashboard</p>
              <p className="text-xs text-muted-foreground">{errorMessage}</p>
            </div>
          </CardContent>
        </Card>
      </div>
    )
  }

  if (!profile) {
    return null
  }

  const latestSubmitted = history.find((item) => item.status === 'SUBMITTED') ?? null

  return (
    <div className="space-y-8">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="space-y-1">
          <h1 className="text-2xl font-semibold tracking-tight text-foreground">
            Welcome, {profile.fullName}
          </h1>
          <p className="text-sm text-muted-foreground">
            Signed in as {email} · Profile last updated{' '}
            {new Date(profile.updatedAt).toLocaleDateString()}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Link to="/careers">
            <Button variant="outline">
              <Compass className="h-4 w-4" />
              Career Match
            </Button>
          </Link>
          <Link to="/assessments">
            <Button>
              <ClipboardCheck className="h-4 w-4" />
              Take Assessment
            </Button>
          </Link>
          <Link to="/profile">
            <Button variant="outline">
              <Pencil className="h-4 w-4" />
              Edit Profile
            </Button>
          </Link>
        </div>
      </div>

      {/* Assessment-Validated Scores vs Self-Reported Skills */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <Card className="lg:col-span-2">
          <CardHeader>
            <div className="flex items-center gap-2 text-primary text-xs font-medium uppercase tracking-wide">
              <GraduationCap className="h-4 w-4" />
              Academic Background
            </div>
            <CardTitle>{profile.college}</CardTitle>
            <CardDescription>
              {profile.branch} · Year {profile.academicYear}
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-5">
            <div className="space-y-2">
              <div className="flex items-center gap-2 text-sm font-medium text-foreground">
                <Target className="h-4 w-4 text-primary" />
                Career Goals
              </div>
              <p className="text-sm text-muted-foreground leading-relaxed whitespace-pre-line">
                {profile.goals}
              </p>
            </div>

            <div className="space-y-2">
              <div className="flex items-center gap-2 text-sm font-medium text-foreground">
                <BookOpen className="h-4 w-4 text-primary" />
                Career Interests
              </div>
              {profile.interests.length > 0 ? (
                <div className="flex flex-wrap gap-1.5">
                  {profile.interests.map((interest) => (
                    <Badge key={interest} variant="secondary">
                      {interest}
                    </Badge>
                  ))}
                </div>
              ) : (
                <p className="text-xs text-muted-foreground">
                  No interests added yet.{' '}
                  <Link to="/profile" className="text-primary hover:underline">
                    Add interests
                  </Link>
                </p>
              )}
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <div className="flex items-center gap-2 text-primary text-xs font-medium uppercase tracking-wide">
              <Sparkles className="h-4 w-4" />
              Self-Reported Skills
            </div>
            <CardTitle>Declared Competencies</CardTitle>
            <CardDescription>
              Kept strictly separate from server-graded assessment scores.
            </CardDescription>
          </CardHeader>
          <CardContent>
            {profile.selfReportedSkills.length > 0 ? (
              <div className="flex flex-wrap gap-1.5">
                {profile.selfReportedSkills.map((skill) => (
                  <Badge key={skill}>{skill}</Badge>
                ))}
              </div>
            ) : (
              <p className="text-xs text-muted-foreground">
                No self-reported skills listed yet.{' '}
                <Link to="/profile" className="text-primary hover:underline">
                  Update skills
                </Link>
              </p>
            )}
          </CardContent>
        </Card>
      </div>

      {/* Latest Assessment-Validated Evidence */}
      <Card>
        <CardHeader className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
          <div>
            <CardTitle className="text-base">Latest Assessment-Validated Skills</CardTitle>
            <CardDescription>
              {latestSubmitted
                ? `${latestSubmitted.roleName} · Overall ${latestSubmitted.overallScore?.toFixed(1)}% (${latestSubmitted.correctCount}/${latestSubmitted.totalQuestions} correct)`
                : 'No submitted technical assessment yet.'}
            </CardDescription>
          </div>
          {latestSubmitted && (
            <Link to={`/assessments/${latestSubmitted.attemptId}/results`}>
              <Button variant="outline" size="sm">
                View Results
                <ArrowRight className="h-3.5 w-3.5" />
              </Button>
            </Link>
          )}
        </CardHeader>
        <CardContent>
          {latestSubmitted ? (
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-5 gap-3">
              {latestSubmitted.skillScores.map((s) => (
                <div
                  key={s.skillId}
                  className="rounded-lg border border-border bg-muted/30 p-3 space-y-1"
                >
                  <p className="text-xs font-medium text-foreground truncate">{s.skillName}</p>
                  <p className="text-lg font-semibold text-primary">{s.score.toFixed(0)}%</p>
                  <p className="text-[11px] text-muted-foreground">{s.questionCount} questions</p>
                </div>
              ))}
            </div>
          ) : (
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 rounded-lg border border-dashed border-border p-4 bg-muted/20">
              <p className="text-sm text-muted-foreground">
                Take a role-focused or comprehensive technical assessment to measure your baseline
                skills.
              </p>
              <Link to="/assessments">
                <Button size="sm">Start Assessment</Button>
              </Link>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  )
}

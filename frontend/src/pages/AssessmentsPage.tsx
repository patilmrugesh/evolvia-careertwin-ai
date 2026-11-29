import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import {
  AlertCircle,
  ArrowRight,
  Clock,
  Info,
  Layers,
  Loader2,
  Play,
} from 'lucide-react'
import { fetchAssessmentHistory, fetchCareers, startAssessment } from '@/services/api'
import { ApiError, type AssessmentHistoryItem, type CareerRole } from '@/types/api'
import { Button } from '@/components/ui/Button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card'
import { Badge } from '@/components/ui/Badge'

/**
 * Assessment Selection, Instructions, and Assessment History page.
 */
export function AssessmentsPage() {
  const navigate = useNavigate()

  const [careers, setCareers] = useState<CareerRole[]>([])
  const [history, setHistory] = useState<AssessmentHistoryItem[]>([])
  const [loading, setLoading] = useState(true)
  const [startingId, setStartingId] = useState<string | null>(null)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false

    Promise.all([fetchCareers(), fetchAssessmentHistory()])
      .then(([loadedCareers, loadedHistory]) => {
        if (cancelled) return
        setCareers(loadedCareers)
        setHistory(loadedHistory)
        setLoading(false)
      })
      .catch((err: unknown) => {
        if (cancelled) return
        setErrorMessage(err instanceof Error ? err.message : 'Failed to load assessments.')
        setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [])

  async function handleStart(roleId: string | null) {
    setErrorMessage(null)
    setStartingId(roleId ?? 'ALL')
    try {
      const attempt = await startAssessment(roleId)
      navigate(`/assessments/${attempt.attemptId}`, { state: { attempt } })
    } catch (err) {
      if (err instanceof ApiError && err.code === 'PROFILE_REQUIRED') {
        navigate('/onboarding', { replace: true })
        return
      }
      setErrorMessage(err instanceof Error ? err.message : 'Could not start assessment.')
    } finally {
      setStartingId(null)
    }
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center py-20 text-muted-foreground gap-2 text-sm">
        <Loader2 className="h-4 w-4 animate-spin" />
        Loading assessments...
      </div>
    )
  }

  return (
    <div className="space-y-10">
      {/* Heading */}
      <div className="space-y-1">
        <h1 className="text-2xl font-semibold tracking-tight text-foreground">
          Technical Skill Assessments
        </h1>
        <p className="text-sm text-muted-foreground">
          Select a career track or take the comprehensive baseline across all 10 curated skills.
        </p>
      </div>

      {errorMessage && (
        <div
          role="alert"
          className="flex items-start gap-2 rounded-lg border border-destructive/30 bg-destructive/5 p-3 text-sm text-destructive"
        >
          <AlertCircle className="h-4 w-4 mt-0.5 shrink-0" />
          <span>{errorMessage}</span>
        </div>
      )}

      {/* Assessment Instructions */}
      <Card className="bg-muted/30">
        <CardContent className="p-5 flex items-start gap-3">
          <Info className="h-5 w-5 text-primary shrink-0 mt-0.5" />
          <div className="space-y-1 text-sm">
            <p className="font-medium text-foreground">Assessment Instructions</p>
            <ul className="list-disc list-inside text-xs text-muted-foreground space-y-1">
              <li>
                Questions are graded deterministically on the server as{' '}
                <code>100 × correct / total</code> per skill.
              </li>
              <li>Unanswered questions count as incorrect (0 points) upon submission.</li>
              <li>
                Once submitted, an attempt is locked and cannot be resubmitted; answer explanations
                unlock immediately on the results page.
              </li>
              <li>
                This uses an initial curated question bank for MVP evaluation, not an
                industry-standardized exam.
              </li>
            </ul>
          </div>
        </CardContent>
      </Card>

      {/* Assessment Tracks */}
      <div className="space-y-4">
        <h2 className="text-lg font-semibold text-foreground">Choose an Assessment</h2>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          {careers.map((role) => (
            <Card key={role.id} className="flex flex-col justify-between">
              <CardHeader>
                <div className="flex items-center justify-between gap-2">
                  <CardTitle>{role.name}</CardTitle>
                  <Badge variant="outline">{role.questionCount} MCQs</Badge>
                </div>
                <CardDescription>{role.description}</CardDescription>
              </CardHeader>
              <CardContent className="space-y-4">
                <div className="flex flex-wrap gap-1.5">
                  {role.skills.map((s) => (
                    <Badge key={s.skillId} variant="secondary">
                      {s.skillName} ({Number(s.weight)}%)
                    </Badge>
                  ))}
                </div>
                <Button
                  className="w-full"
                  disabled={startingId !== null}
                  onClick={() => void handleStart(role.id)}
                >
                  {startingId === role.id ? (
                    <Loader2 className="h-4 w-4 animate-spin" />
                  ) : (
                    <Play className="h-4 w-4" />
                  )}
                  Start {role.name} Assessment
                </Button>
              </CardContent>
            </Card>
          ))}

          {/* Comprehensive All-Skills Option */}
          <Card className="flex flex-col justify-between border-primary/30">
            <CardHeader>
              <div className="flex items-center justify-between gap-2">
                <CardTitle className="flex items-center gap-2">
                  <Layers className="h-4 w-4 text-primary" />
                  Comprehensive Baseline
                </CardTitle>
                <Badge>All 10 Skills · 60 MCQs</Badge>
              </div>
              <CardDescription>
                Evaluates every skill in the Evolvia catalogue across Backend, Frontend, Databases,
                AI/ML, Analytics, and Git.
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <p className="text-xs text-muted-foreground">
                Ideal when you want a complete baseline across all three career tracks before
                comparing roles.
              </p>
              <Button
                variant="outline"
                className="w-full"
                disabled={startingId !== null}
                onClick={() => void handleStart(null)}
              >
                {startingId === 'ALL' ? (
                  <Loader2 className="h-4 w-4 animate-spin" />
                ) : (
                  <Play className="h-4 w-4" />
                )}
                Start Comprehensive Assessment
              </Button>
            </CardContent>
          </Card>
        </div>
      </div>

      {/* Assessment History */}
      <div className="space-y-4">
        <div className="flex items-center gap-2">
          <Clock className="h-4 w-4 text-muted-foreground" />
          <h2 className="text-lg font-semibold text-foreground">Assessment History</h2>
        </div>

        {history.length === 0 ? (
          <Card className="border-dashed">
            <CardContent className="p-6 text-sm text-muted-foreground text-center">
              You have not started any assessments yet. Choose a track above to begin.
            </CardContent>
          </Card>
        ) : (
          <div className="space-y-3">
            {history.map((item) => (
              <Card key={item.attemptId}>
                <CardContent className="p-5 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
                  <div className="space-y-1">
                    <div className="flex items-center gap-2 flex-wrap">
                      <span className="font-medium text-sm text-foreground">{item.roleName}</span>
                      <Badge variant={item.status === 'SUBMITTED' ? 'default' : 'outline'}>
                        {item.status}
                      </Badge>
                    </div>
                    <p className="text-xs text-muted-foreground">
                      Started {new Date(item.startedAt).toLocaleString()}
                      {item.submittedAt &&
                        ` · Submitted ${new Date(item.submittedAt).toLocaleString()}`}
                    </p>
                  </div>

                  <div className="flex items-center gap-4">
                    {item.status === 'SUBMITTED' && item.overallScore !== null ? (
                      <div className="text-right">
                        <p className="text-base font-semibold text-primary">
                          {item.overallScore.toFixed(1)}%
                        </p>
                        <p className="text-xs text-muted-foreground">
                          {item.correctCount}/{item.totalQuestions} correct
                        </p>
                      </div>
                    ) : null}

                    <Link
                      to={
                        item.status === 'SUBMITTED'
                          ? `/assessments/${item.attemptId}/results`
                          : `/assessments/${item.attemptId}`
                      }
                    >
                      <Button variant="outline" size="sm">
                        {item.status === 'SUBMITTED' ? 'View Results' : 'Resume'}
                        <ArrowRight className="h-3.5 w-3.5" />
                      </Button>
                    </Link>
                  </div>
                </CardContent>
              </Card>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}


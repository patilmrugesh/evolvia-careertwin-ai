import { useEffect, useState } from 'react'
import { useLocation, useNavigate, useParams } from 'react-router-dom'
import {
  AlertCircle,
  ArrowLeft,
  ArrowRight,
  CheckCircle2,
  Info,
  Loader2,
  Send,
} from 'lucide-react'
import { fetchAssessmentAttempt, submitAssessment } from '@/services/api'
import { ApiError, type AssessmentAttempt } from '@/types/api'
import { formatScopeTypeLabel } from '@/lib/assessment'
import { Button } from '@/components/ui/Button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card'
import { Badge } from '@/components/ui/Badge'
import { cn } from '@/lib/utils'

interface RunnerLocationState {
  attempt?: AssessmentAttempt
}

/**
 * Interactive MCQ Runner with question navigation, progress indicator,
 * and submission confirmation.
 */
export function AssessmentRunnerPage() {
  const { attemptId } = useParams<{ attemptId: string }>()
  const navigate = useNavigate()
  const location = useLocation()
  const initialAttempt = (location.state as RunnerLocationState | null)?.attempt ?? null

  const [attempt, setAttempt] = useState<AssessmentAttempt | null>(initialAttempt)
  const [loading, setLoading] = useState(initialAttempt === null)
  const [currentIndex, setCurrentIndex] = useState(0)
  const [selectedOptions, setSelectedOptions] = useState<Record<string, string>>({})
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)

  useEffect(() => {
    if (!attemptId) return
    if (initialAttempt && initialAttempt.attemptId === attemptId) {
      if (initialAttempt.status === 'SUBMITTED') {
        navigate(`/assessments/${attemptId}/results`, { replace: true })
      }
      return
    }

    let cancelled = false
    fetchAssessmentAttempt(attemptId)
      .then((loaded) => {
        if (cancelled) return
        if (loaded.status === 'SUBMITTED') {
          navigate(`/assessments/${attemptId}/results`, { replace: true })
          return
        }
        setAttempt(loaded)
        setLoading(false)
      })
      .catch((err: unknown) => {
        if (cancelled) return
        setErrorMessage(err instanceof Error ? err.message : 'Failed to load assessment.')
        setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [attemptId, initialAttempt, navigate])

  async function handleSubmit() {
    if (!attempt) return
    setSubmitting(true)
    setErrorMessage(null)

    try {
      const answers = attempt.questions.map((q) => ({
        questionId: q.id,
        optionId: selectedOptions[q.id] ?? null,
      }))
      const result = await submitAssessment({
        attemptId: attempt.attemptId,
        answers,
      })
      navigate(`/assessments/${attempt.attemptId}/results`, {
        replace: true,
        state: { result },
      })
    } catch (err) {
      setConfirmOpen(false)
      if (err instanceof ApiError && err.code === 'ATTEMPT_ALREADY_SUBMITTED') {
        navigate(`/assessments/${attempt.attemptId}/results`, { replace: true })
        return
      }
      setErrorMessage(err instanceof Error ? err.message : 'Failed to submit assessment.')
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center py-20 text-muted-foreground gap-2 text-sm">
        <Loader2 className="h-4 w-4 animate-spin" />
        Loading assessment questions...
      </div>
    )
  }

  if (!attempt || attempt.questions.length === 0) {
    return (
      <Card className="max-w-lg mx-auto">
        <CardContent className="p-6 flex items-start gap-3 text-destructive">
          <AlertCircle className="h-5 w-5 shrink-0 mt-0.5" />
          <div className="space-y-1">
            <p className="text-sm font-medium">Assessment unavailable</p>
            <p className="text-xs text-muted-foreground">
              {errorMessage ?? 'No questions found for this attempt.'}
            </p>
          </div>
        </CardContent>
      </Card>
    )
  }

  const questions = attempt.questions
  const currentQuestion = questions[currentIndex]
  const answeredCount = Object.keys(selectedOptions).length
  const unansweredCount = questions.length - answeredCount
  const progressPercent = Math.round((answeredCount / questions.length) * 100)

  return (
    <div className="space-y-6">
      {/* Header & Progress */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div className="space-y-1">
          <div className="flex items-center gap-2 flex-wrap">
            <h1 className="text-xl font-semibold text-foreground">
              {attempt.scopeLabel ?? attempt.roleName}
            </h1>
            {attempt.scopeType && (
              <Badge variant="outline">{formatScopeTypeLabel(attempt.scopeType)}</Badge>
            )}
          </div>
          <p className="text-xs text-muted-foreground">
            Question {currentIndex + 1} of {questions.length} · {answeredCount} answered (
            {progressPercent}%)
          </p>
        </div>
        <Button onClick={() => setConfirmOpen(true)} disabled={submitting}>
          <Send className="h-4 w-4" />
          Submit Assessment
        </Button>
      </div>

      {attempt.coverageNotice && (
        <div className="flex items-start gap-2 rounded-lg border border-primary/25 bg-primary/5 p-3 text-xs text-foreground">
          <Info className="h-4 w-4 mt-0.5 text-primary shrink-0" />
          <span>{attempt.coverageNotice}</span>
        </div>
      )}

      <div className="w-full h-2 rounded-full bg-muted overflow-hidden" role="progressbar" aria-valuenow={progressPercent} aria-valuemin={0} aria-valuemax={100}>
        <div
          className="h-full bg-primary transition-all duration-300"
          style={{ width: `${progressPercent}%` }}
        />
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

      <div className="grid grid-cols-1 lg:grid-cols-4 gap-6 items-start">
        {/* Question Card */}
        <Card className="lg:col-span-3">
          <CardHeader>
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <Badge variant="secondary">{currentQuestion.skillName}</Badge>
              <Badge variant="outline">{currentQuestion.difficulty}</Badge>
            </div>
            <CardTitle className="text-base leading-relaxed pt-2">
              {currentIndex + 1}. {currentQuestion.prompt}
            </CardTitle>
          </CardHeader>

          <CardContent className="space-y-5">
            <fieldset className="space-y-2.5">
              <legend className="sr-only">Answer options</legend>
              {currentQuestion.options.map((opt) => {
                const selected = selectedOptions[currentQuestion.id] === opt.id
                return (
                  <label
                    key={opt.id}
                    className={cn(
                      'flex items-start gap-3 rounded-lg border p-3.5 text-sm cursor-pointer transition-colors',
                      selected
                        ? 'border-primary bg-primary/5 text-foreground'
                        : 'border-border bg-background hover:bg-muted/50 text-foreground'
                    )}
                  >
                    <input
                      type="radio"
                      name={`question-${currentQuestion.id}`}
                      value={opt.id}
                      checked={selected}
                      onChange={() =>
                        setSelectedOptions((prev) => ({
                          ...prev,
                          [currentQuestion.id]: opt.id,
                        }))
                      }
                      className="mt-0.5 accent-primary"
                    />
                    <span className="font-mono text-xs uppercase text-muted-foreground mt-0.5">
                      {opt.id}.
                    </span>
                    <span className="leading-relaxed">{opt.text}</span>
                  </label>
                )
              })}
            </fieldset>

            <div className="flex items-center justify-between pt-3 border-t border-border">
              <Button
                variant="outline"
                disabled={currentIndex === 0}
                onClick={() => setCurrentIndex((i) => Math.max(0, i - 1))}
              >
                <ArrowLeft className="h-4 w-4" />
                Previous
              </Button>

              {selectedOptions[currentQuestion.id] ? (
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() =>
                    setSelectedOptions((prev) => {
                      const next = { ...prev }
                      delete next[currentQuestion.id]
                      return next
                    })
                  }
                >
                  Clear selection
                </Button>
              ) : null}

              {currentIndex < questions.length - 1 ? (
                <Button
                  onClick={() =>
                    setCurrentIndex((i) => Math.min(questions.length - 1, i + 1))
                  }
                >
                  Next
                  <ArrowRight className="h-4 w-4" />
                </Button>
              ) : (
                <Button onClick={() => setConfirmOpen(true)}>
                  Review &amp; Submit
                  <CheckCircle2 className="h-4 w-4" />
                </Button>
              )}
            </div>
          </CardContent>
        </Card>

        {/* Question Navigator */}
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-sm">Question Navigator</CardTitle>
            <CardDescription className="text-xs">
              Jump to any question ({answeredCount}/{questions.length} answered)
            </CardDescription>
          </CardHeader>
          <CardContent>
            <div className="grid grid-cols-5 gap-1.5">
              {questions.map((q, idx) => {
                const isCurrent = idx === currentIndex
                const isAnswered = Boolean(selectedOptions[q.id])
                return (
                  <button
                    key={q.id}
                    type="button"
                    onClick={() => setCurrentIndex(idx)}
                    aria-label={`Question ${idx + 1}${isAnswered ? ' (answered)' : ''}`}
                    className={cn(
                      'h-8 rounded-md text-xs font-medium border transition-colors cursor-pointer',
                      isCurrent && 'ring-2 ring-ring border-primary',
                      isAnswered && !isCurrent && 'bg-primary text-primary-foreground border-primary',
                      !isAnswered && !isCurrent && 'bg-background text-muted-foreground border-border hover:bg-muted'
                    )}
                  >
                    {idx + 1}
                  </button>
                )
              })}
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Submission Confirmation Modal */}
      {confirmOpen && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="submit-confirm-title"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
        >
          <Card className="max-w-md w-full shadow-lg">
            <CardHeader>
              <CardTitle id="submit-confirm-title">Submit assessment?</CardTitle>
              <CardDescription>
                Once submitted, your answers are graded on the server and cannot be changed.
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="rounded-lg border border-border bg-muted/40 p-3 text-sm space-y-1">
                <p>
                  Answered: <strong>{answeredCount}</strong> of {questions.length}
                </p>
                {unansweredCount > 0 && (
                  <p className="text-xs text-amber-700 dark:text-amber-400">
                    {unansweredCount} unanswered question{unansweredCount === 1 ? '' : 's'} will
                    be scored as 0.
                  </p>
                )}
              </div>
              <div className="flex justify-end gap-2">
                <Button
                  variant="outline"
                  onClick={() => setConfirmOpen(false)}
                  disabled={submitting}
                >
                  Cancel
                </Button>
                <Button onClick={() => void handleSubmit()} disabled={submitting}>
                  {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
                  Confirm Submit
                </Button>
              </div>
            </CardContent>
          </Card>
        </div>
      )}
    </div>
  )
}


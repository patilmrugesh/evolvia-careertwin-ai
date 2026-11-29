import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { AlertCircle, ArrowLeft, ArrowRight, Check, Loader2 } from 'lucide-react'
import { saveProfile } from '@/services/api'
import { useAuth } from '@/features/auth/useAuth'
import { ApiError } from '@/types/api'
import { Button } from '@/components/ui/Button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card'
import { Input, Textarea } from '@/components/ui/Input'
import { TagInput } from '@/components/ui/TagInput'
import { Badge } from '@/components/ui/Badge'
import { cn } from '@/lib/utils'

const INTEREST_SUGGESTIONS = [
  'Full Stack Development',
  'AI / Machine Learning',
  'Data Analytics',
  'Backend Systems',
  'Cloud & DevOps',
  'System Design',
]

const SKILL_SUGGESTIONS = ['Java', 'Python', 'JavaScript', 'TypeScript', 'SQL', 'React', 'Git']

export function OnboardingPage() {
  const navigate = useNavigate()
  const { setProfile } = useAuth()

  const [step, setStep] = useState<1 | 2 | 3>(1)
  const [fullName, setFullName] = useState('')
  const [college, setCollege] = useState('')
  const [branch, setBranch] = useState('')
  const [academicYear, setAcademicYear] = useState(3)
  const [interests, setInterests] = useState<string[]>([])
  const [selfReportedSkills, setSelfReportedSkills] = useState<string[]>([])
  const [goals, setGoals] = useState('')

  const [submitting, setSubmitting] = useState(false)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})

  function validateStep1(): boolean {
    const errors: Record<string, string> = {}
    if (!fullName.trim()) errors.fullName = 'Full name is required'
    if (!college.trim()) errors.college = 'College is required'
    if (!branch.trim()) errors.branch = 'Engineering branch is required'
    if (academicYear < 1 || academicYear > 6) errors.academicYear = 'Select year between 1 and 6'
    setFieldErrors(errors)
    return Object.keys(errors).length === 0
  }

  function handleNext() {
    setErrorMessage(null)
    if (step === 1 && !validateStep1()) return
    if (step === 1) setStep(2)
    else if (step === 2) setStep(3)
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setErrorMessage(null)
    setFieldErrors({})

    if (!goals.trim()) {
      setFieldErrors({ goals: 'Career goals are required' })
      return
    }

    setSubmitting(true)
    try {
      const saved = await saveProfile({
        fullName: fullName.trim(),
        college: college.trim(),
        branch: branch.trim(),
        academicYear,
        interests,
        selfReportedSkills,
        goals: goals.trim(),
      })
      setProfile(saved)
      navigate('/dashboard', { replace: true })
    } catch (err) {
      if (err instanceof ApiError) {
        setErrorMessage(err.message)
        if (err.fieldErrors) setFieldErrors(err.fieldErrors)
      } else {
        setErrorMessage('Could not save your profile. Please try again.')
      }
    } finally {
      setSubmitting(false)
    }
  }

  const steps = [
    { num: 1, title: 'Academic Details' },
    { num: 2, title: 'Interests & Skills' },
    { num: 3, title: 'Career Goals' },
  ]

  return (
    <div className="max-w-2xl mx-auto space-y-6">
      <div className="space-y-1">
        <h1 className="text-2xl font-semibold tracking-tight text-foreground">
          Complete your student onboarding
        </h1>
        <p className="text-sm text-muted-foreground">
          Set up your academic background and self-reported skills to initialize your CareerTwin profile.
        </p>
      </div>

      {/* Stepper */}
      <nav aria-label="Onboarding progress" className="grid grid-cols-3 gap-3">
        {steps.map((item) => {
          const active = step === item.num
          const done = step > item.num
          return (
            <div
              key={item.num}
              className={cn(
                'flex items-center gap-2 rounded-lg border px-3 py-2.5 text-xs font-medium',
                active && 'border-primary bg-primary/5 text-primary',
                done && 'border-primary/30 bg-card text-foreground',
                !active && !done && 'border-border bg-card text-muted-foreground'
              )}
            >
              <span
                className={cn(
                  'flex h-5 w-5 items-center justify-center rounded-full text-[11px] shrink-0',
                  active && 'bg-primary text-primary-foreground',
                  done && 'bg-primary/20 text-primary',
                  !active && !done && 'bg-muted text-muted-foreground'
                )}
              >
                {done ? <Check className="h-3 w-3" /> : item.num}
              </span>
              <span className="truncate">{item.title}</span>
            </div>
          )
        })}
      </nav>

      <Card>
        <CardHeader>
          <CardTitle>{steps[step - 1].title}</CardTitle>
          <CardDescription>
            {step === 1 && 'Tell us where and what you are studying.'}
            {step === 2 &&
              'Add areas you want to explore and skills you already practice (self-reported).'}
            {step === 3 && 'Share what you want to achieve so Evolvia can tailor future guidance.'}
          </CardDescription>
        </CardHeader>

        <CardContent>
          <form onSubmit={(e) => void handleSubmit(e)} className="space-y-5" noValidate>
            {errorMessage && (
              <div
                role="alert"
                className="flex items-start gap-2 rounded-lg border border-destructive/30 bg-destructive/5 p-3 text-sm text-destructive"
              >
                <AlertCircle className="h-4 w-4 mt-0.5 shrink-0" />
                <span>{errorMessage}</span>
              </div>
            )}

            {step === 1 && (
              <div className="space-y-4">
                <div className="space-y-1.5">
                  <label htmlFor="onb-fullName" className="text-sm font-medium text-foreground">
                    Full name
                  </label>
                  <Input
                    id="onb-fullName"
                    value={fullName}
                    onChange={(e) => setFullName(e.target.value)}
                    placeholder="e.g., Aarav Kulkarni"
                    maxLength={100}
                    error={Boolean(fieldErrors.fullName)}
                  />
                  {fieldErrors.fullName && (
                    <p className="text-xs text-destructive">{fieldErrors.fullName}</p>
                  )}
                </div>

                <div className="space-y-1.5">
                  <label htmlFor="onb-college" className="text-sm font-medium text-foreground">
                    College / University
                  </label>
                  <Input
                    id="onb-college"
                    value={college}
                    onChange={(e) => setCollege(e.target.value)}
                    placeholder="e.g., Pune Institute of Computer Technology"
                    maxLength={200}
                    error={Boolean(fieldErrors.college)}
                  />
                  {fieldErrors.college && (
                    <p className="text-xs text-destructive">{fieldErrors.college}</p>
                  )}
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div className="space-y-1.5">
                    <label htmlFor="onb-branch" className="text-sm font-medium text-foreground">
                      Engineering branch
                    </label>
                    <Input
                      id="onb-branch"
                      value={branch}
                      onChange={(e) => setBranch(e.target.value)}
                      placeholder="e.g., Computer Engineering"
                      maxLength={120}
                      error={Boolean(fieldErrors.branch)}
                    />
                    {fieldErrors.branch && (
                      <p className="text-xs text-destructive">{fieldErrors.branch}</p>
                    )}
                  </div>

                  <div className="space-y-1.5">
                    <label htmlFor="onb-year" className="text-sm font-medium text-foreground">
                      Academic year
                    </label>
                    <select
                      id="onb-year"
                      value={academicYear}
                      onChange={(e) => setAcademicYear(Number(e.target.value))}
                      className="flex h-10 w-full rounded-lg border border-input bg-background px-3 py-2 text-sm text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                    >
                      {[1, 2, 3, 4, 5, 6].map((yr) => (
                        <option key={yr} value={yr}>
                          Year {yr}
                        </option>
                      ))}
                    </select>
                    {fieldErrors.academicYear && (
                      <p className="text-xs text-destructive">{fieldErrors.academicYear}</p>
                    )}
                  </div>
                </div>
              </div>
            )}

            {step === 2 && (
              <div className="space-y-6">
                <TagInput
                  id="onb-interests"
                  label="Career interests"
                  helperText="Areas or domains you are curious about (max 15)."
                  placeholder="Type an interest and press Enter"
                  values={interests}
                  suggestions={INTEREST_SUGGESTIONS}
                  maxItems={15}
                  error={fieldErrors.interests}
                  onChange={setInterests}
                />

                <TagInput
                  id="onb-skills"
                  label="Existing skills (self-reported)"
                  helperText="Skills you already know. These stay separate from future verified assessment scores (max 25)."
                  placeholder="Type a skill and press Enter"
                  values={selfReportedSkills}
                  suggestions={SKILL_SUGGESTIONS}
                  maxItems={25}
                  error={fieldErrors.selfReportedSkills}
                  onChange={setSelfReportedSkills}
                />
              </div>
            )}

            {step === 3 && (
              <div className="space-y-5">
                <div className="space-y-1.5">
                  <label htmlFor="onb-goals" className="text-sm font-medium text-foreground">
                    Career goals
                  </label>
                  <Textarea
                    id="onb-goals"
                    value={goals}
                    onChange={(e) => setGoals(e.target.value)}
                    placeholder="Describe your target roles, timeline, or learning objectives..."
                    maxLength={2000}
                    error={Boolean(fieldErrors.goals)}
                  />
                  <div className="flex justify-between text-xs text-muted-foreground">
                    <span>{fieldErrors.goals ? <span className="text-destructive">{fieldErrors.goals}</span> : 'Be specific about what you want to achieve.'}</span>
                    <span>{goals.length}/2000</span>
                  </div>
                </div>

                <div className="rounded-lg border border-border bg-muted/40 p-4 space-y-2.5 text-sm">
                  <p className="text-xs font-medium uppercase tracking-wide text-muted-foreground">
                    Profile Summary
                  </p>
                  <p className="font-medium text-foreground">
                    {fullName} · {branch} (Year {academicYear})
                  </p>
                  <p className="text-xs text-muted-foreground">{college}</p>
                  {interests.length > 0 && (
                    <div className="flex flex-wrap gap-1 pt-1">
                      {interests.map((item) => (
                        <Badge key={item} variant="secondary">
                          {item}
                        </Badge>
                      ))}
                    </div>
                  )}
                  {selfReportedSkills.length > 0 && (
                    <div className="flex flex-wrap gap-1">
                      {selfReportedSkills.map((item) => (
                        <Badge key={item}>{item}</Badge>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            )}

            <div className="flex items-center justify-between pt-2 border-t border-border">
              {step > 1 ? (
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => setStep((s) => (s === 3 ? 2 : 1))}
                >
                  <ArrowLeft className="h-4 w-4" />
                  Back
                </Button>
              ) : (
                <span />
              )}

              {step < 3 ? (
                <Button type="button" onClick={handleNext}>
                  Continue
                  <ArrowRight className="h-4 w-4" />
                </Button>
              ) : (
                <Button type="submit" disabled={submitting}>
                  {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
                  Save &amp; Continue to Dashboard
                </Button>
              )}
            </div>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}


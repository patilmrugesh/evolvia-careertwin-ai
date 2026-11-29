import { useEffect, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { AlertCircle, CheckCircle2, Loader2, Save } from 'lucide-react'
import { useAuth } from '@/features/auth/useAuth'
import { fetchProfile, saveProfile } from '@/services/api'
import { ApiError } from '@/types/api'
import { Button } from '@/components/ui/Button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card'
import { Input, Textarea } from '@/components/ui/Input'
import { TagInput } from '@/components/ui/TagInput'

export function ProfileSettingsPage() {
  const navigate = useNavigate()
  const { profile, setProfile } = useAuth()

  const [loading, setLoading] = useState(profile === null)
  const [fullName, setFullName] = useState(profile?.fullName ?? '')
  const [college, setCollege] = useState(profile?.college ?? '')
  const [branch, setBranch] = useState(profile?.branch ?? '')
  const [academicYear, setAcademicYear] = useState(profile?.academicYear ?? 3)
  const [interests, setInterests] = useState<string[]>(profile?.interests ?? [])
  const [selfReportedSkills, setSelfReportedSkills] = useState<string[]>(
    profile?.selfReportedSkills ?? []
  )
  const [goals, setGoals] = useState(profile?.goals ?? '')

  const [saving, setSaving] = useState(false)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})

  useEffect(() => {
    let cancelled = false

    fetchProfile()
      .then((loaded) => {
        if (cancelled) return
        setProfile(loaded)
        setFullName(loaded.fullName)
        setCollege(loaded.college)
        setBranch(loaded.branch)
        setAcademicYear(loaded.academicYear)
        setInterests(loaded.interests)
        setSelfReportedSkills(loaded.selfReportedSkills)
        setGoals(loaded.goals)
        setLoading(false)
      })
      .catch((err: unknown) => {
        if (cancelled) return
        if (err instanceof ApiError && err.status === 404) {
          navigate('/onboarding', { replace: true })
          return
        }
        setErrorMessage(err instanceof Error ? err.message : 'Failed to load profile.')
        setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [navigate, setProfile])

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setSuccessMessage(null)
    setErrorMessage(null)
    setFieldErrors({})

    setSaving(true)
    try {
      const updated = await saveProfile({
        fullName: fullName.trim(),
        college: college.trim(),
        branch: branch.trim(),
        academicYear,
        interests,
        selfReportedSkills,
        goals: goals.trim(),
      })
      setProfile(updated)
      setSuccessMessage('Profile updated and saved.')
    } catch (err) {
      if (err instanceof ApiError) {
        setErrorMessage(err.message)
        if (err.fieldErrors) setFieldErrors(err.fieldErrors)
      } else {
        setErrorMessage('Could not update your profile. Please try again.')
      }
    } finally {
      setSaving(false)
    }
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center py-20 text-muted-foreground gap-2 text-sm">
        <Loader2 className="h-4 w-4 animate-spin" />
        Loading profile settings...
      </div>
    )
  }

  return (
    <div className="max-w-2xl mx-auto space-y-6">
      <div className="space-y-1">
        <h1 className="text-2xl font-semibold tracking-tight text-foreground">Profile Settings</h1>
        <p className="text-sm text-muted-foreground">
          Update your academic information, interests, self-reported skills, and career goals.
        </p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Student Profile</CardTitle>
          <CardDescription>Changes persist immediately to PostgreSQL.</CardDescription>
        </CardHeader>

        <CardContent>
          <form onSubmit={(e) => void handleSubmit(e)} className="space-y-5" noValidate>
            {successMessage && (
              <div className="flex items-start gap-2 rounded-lg border border-green-200 bg-green-50 p-3 text-sm text-green-800 dark:border-green-800 dark:bg-green-950/30 dark:text-green-300">
                <CheckCircle2 className="h-4 w-4 mt-0.5 shrink-0" />
                <span>{successMessage}</span>
              </div>
            )}

            {errorMessage && (
              <div
                role="alert"
                className="flex items-start gap-2 rounded-lg border border-destructive/30 bg-destructive/5 p-3 text-sm text-destructive"
              >
                <AlertCircle className="h-4 w-4 mt-0.5 shrink-0" />
                <span>{errorMessage}</span>
              </div>
            )}

            <div className="space-y-1.5">
              <label htmlFor="prof-fullName" className="text-sm font-medium text-foreground">
                Full name
              </label>
              <Input
                id="prof-fullName"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                maxLength={100}
                error={Boolean(fieldErrors.fullName)}
              />
              {fieldErrors.fullName && (
                <p className="text-xs text-destructive">{fieldErrors.fullName}</p>
              )}
            </div>

            <div className="space-y-1.5">
              <label htmlFor="prof-college" className="text-sm font-medium text-foreground">
                College / University
              </label>
              <Input
                id="prof-college"
                value={college}
                onChange={(e) => setCollege(e.target.value)}
                maxLength={200}
                error={Boolean(fieldErrors.college)}
              />
              {fieldErrors.college && (
                <p className="text-xs text-destructive">{fieldErrors.college}</p>
              )}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div className="space-y-1.5">
                <label htmlFor="prof-branch" className="text-sm font-medium text-foreground">
                  Engineering branch
                </label>
                <Input
                  id="prof-branch"
                  value={branch}
                  onChange={(e) => setBranch(e.target.value)}
                  maxLength={120}
                  error={Boolean(fieldErrors.branch)}
                />
                {fieldErrors.branch && (
                  <p className="text-xs text-destructive">{fieldErrors.branch}</p>
                )}
              </div>

              <div className="space-y-1.5">
                <label htmlFor="prof-year" className="text-sm font-medium text-foreground">
                  Academic year
                </label>
                <select
                  id="prof-year"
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

            <TagInput
              id="prof-interests"
              label="Career interests"
              placeholder="Add an interest"
              values={interests}
              maxItems={15}
              error={fieldErrors.interests}
              onChange={setInterests}
            />

            <TagInput
              id="prof-skills"
              label="Self-reported skills"
              helperText="Separate from assessment-validated competency scores."
              placeholder="Add a skill"
              values={selfReportedSkills}
              maxItems={25}
              error={fieldErrors.selfReportedSkills}
              onChange={setSelfReportedSkills}
            />

            <div className="space-y-1.5">
              <label htmlFor="prof-goals" className="text-sm font-medium text-foreground">
                Career goals
              </label>
              <Textarea
                id="prof-goals"
                value={goals}
                onChange={(e) => setGoals(e.target.value)}
                maxLength={2000}
                error={Boolean(fieldErrors.goals)}
              />
              {fieldErrors.goals && <p className="text-xs text-destructive">{fieldErrors.goals}</p>}
            </div>

            <div className="flex justify-end pt-2 border-t border-border">
              <Button type="submit" disabled={saving}>
                {saving ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
                Save Changes
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}


import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { ArrowRight, History, Map, RefreshCw } from 'lucide-react'
import {
  fetchCareers,
  fetchRecommendations,
  fetchRoadmaps,
  generateRoadmap,
} from '@/services/api'
import type { CareerRole, RecommendationsResponse, RoadmapSummary } from '@/types/api'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'

const FORMAT_OPTIONS = [
  { value: '', label: 'Balanced (docs + exercises)' },
  { value: 'INTERACTIVE', label: 'Interactive sandboxes' },
  { value: 'TUTORIAL', label: 'Step-by-step tutorials' },
  { value: 'DOCUMENTATION', label: 'Official documentation' },
  { value: 'VIDEO', label: 'Video lessons' },
  { value: 'EXERCISE', label: 'Hands-on exercises' },
]

export function RoadmapPage() {
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()

  const [roles, setRoles] = useState<CareerRole[]>([])
  const [recommendations, setRecommendations] = useState<RecommendationsResponse | null>(null)
  const [roadmaps, setRoadmaps] = useState<RoadmapSummary[]>([])
  const [selectedRoleId, setSelectedRoleId] = useState<string>(searchParams.get('roleId') ?? '')
  const [weeklyHours, setWeeklyHours] = useState<number>(10)
  const [preferredFormat, setPreferredFormat] = useState<string>('')
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    async function load() {
      setLoading(true)
      setError(null)
      try {
        const [careersData, recsData, roadmapsData] = await Promise.all([
          fetchCareers(),
          fetchRecommendations(),
          fetchRoadmaps(),
        ])
        if (!active) return
        setRoles(careersData)
        setRecommendations(recsData)
        setRoadmaps(roadmapsData)
        if (!selectedRoleId && careersData.length > 0) {
          const preselected = searchParams.get('roleId')
          setSelectedRoleId(preselected ?? careersData[0].id)
        }
      } catch (err) {
        if (!active) return
        setError(err instanceof Error ? err.message : 'Unable to load roadmap workspace')
      } finally {
        if (active) setLoading(false)
      }
    }
    load()
    return () => {
      active = false
    }
  }, [searchParams, selectedRoleId])

  async function handleGenerate(e: React.FormEvent) {
    e.preventDefault()
    if (!selectedRoleId) return
    setSubmitting(true)
    setError(null)
    try {
      const created = await generateRoadmap({
        roleId: selectedRoleId,
        weeklyHours,
        preferredFormat: preferredFormat || undefined,
      })
      navigate(`/roadmap/${created.id}`)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to generate roadmap')
    } finally {
      setSubmitting(false)
    }
  }

  const activeRoadmaps = roadmaps.filter((r) => r.status === 'ACTIVE')

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-foreground">
            Personalized Learning Roadmap
          </h1>
          <p className="text-sm text-muted-foreground mt-1">
            Select any career goal — Evolvia adapts your plan to your own validated competencies, gaps, and study pace.
          </p>
        </div>
        <Link to="/roadmap/history">
          <Button variant="outline" size="sm">
            <History className="h-4 w-4" />
            Roadmap History ({roadmaps.length})
          </Button>
        </Link>
      </div>

      {error && (
        <div className="rounded-lg border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive" role="alert">
          {error}
        </div>
      )}

      {loading ? (
        <Card className="p-6 text-sm text-muted-foreground">Loading career targets and roadmaps...</Card>
      ) : (
        <div className="grid gap-6 lg:grid-cols-3">
          <Card className="p-6 lg:col-span-2 space-y-5">
            <div className="flex items-center gap-2">
              <Map className="h-5 w-5 text-primary" />
              <h2 className="text-lg font-semibold text-foreground">
                Configure Your Career Target
              </h2>
            </div>

            <form onSubmit={handleGenerate} className="space-y-5">
              <div className="space-y-2">
                <label className="text-sm font-medium text-foreground block">
                  Choose target career role
                </label>
                <div className="grid gap-3 sm:grid-cols-3">
                  {roles.map((role) => {
                    const rec = recommendations?.recommendations.find((r) => r.roleId === role.id)
                    const isSelected = selectedRoleId === role.id
                    return (
                      <button
                        key={role.id}
                        type="button"
                        onClick={() => setSelectedRoleId(role.id)}
                        className={`text-left rounded-xl border p-3.5 transition-all ${
                          isSelected
                            ? 'border-primary bg-primary/5 ring-2 ring-primary/20'
                            : 'border-border hover:border-primary/40'
                        }`}
                      >
                        <div className="font-semibold text-sm text-foreground">{role.name}</div>
                        <div className="text-xs text-muted-foreground mt-1">
                          {rec?.measuredMatch !== null && rec?.measuredMatch !== undefined
                            ? `Match: ${rec.measuredMatch}% · Coverage: ${rec.assessmentCoverage}%`
                            : `Coverage: ${rec?.assessmentCoverage ?? 0}%`}
                        </div>
                        {rec?.rank === 1 && (
                          <span className="inline-block mt-2 text-[11px] font-medium px-2 py-0.5 rounded-full bg-primary/10 text-primary">
                            Top Measured Match
                          </span>
                        )}
                      </button>
                    )
                  })}
                </div>
              </div>

              <div className="grid gap-4 sm:grid-cols-2">
                <div className="space-y-1.5">
                  <label htmlFor="weeklyHours" className="text-sm font-medium text-foreground block">
                    Weekly study availability (hours)
                  </label>
                  <input
                    id="weeklyHours"
                    type="number"
                    min={1}
                    max={80}
                    value={weeklyHours}
                    onChange={(e) => setWeeklyHours(Math.max(1, Math.min(80, Number(e.target.value) || 10)))}
                    className="w-full rounded-lg border border-border bg-background px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/40"
                  />
                </div>

                <div className="space-y-1.5">
                  <label htmlFor="preferredFormat" className="text-sm font-medium text-foreground block">
                    Preferred learning format (optional)
                  </label>
                  <select
                    id="preferredFormat"
                    value={preferredFormat}
                    onChange={(e) => setPreferredFormat(e.target.value)}
                    className="w-full rounded-lg border border-border bg-background px-3 py-2 text-sm text-foreground focus:outline-none focus:ring-2 focus:ring-primary/40"
                  >
                    {FORMAT_OPTIONS.map((opt) => (
                      <option key={opt.value} value={opt.value}>
                        {opt.label}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
                <p className="text-xs text-muted-foreground">
                  Completing learning tasks tracks study progress only; only submitted assessments update validated competency scores.
                </p>
                <Button type="submit" disabled={submitting || !selectedRoleId}>
                  {submitting ? 'Generating...' : 'Generate Personalized Roadmap'}
                  <ArrowRight className="h-4 w-4" />
                </Button>
              </div>
            </form>
          </Card>

          <Card className="p-6 space-y-4">
            <h2 className="text-base font-semibold text-foreground">Active Roadmaps</h2>
            {activeRoadmaps.length === 0 ? (
              <p className="text-sm text-muted-foreground">
                No active roadmaps yet. Select a career target and generate your personalized plan.
              </p>
            ) : (
              <div className="space-y-3">
                {activeRoadmaps.map((rm) => (
                  <div key={rm.id} className="rounded-lg border border-border p-3.5 space-y-2">
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-semibold text-sm text-foreground">{rm.roleName}</span>
                      {rm.outdatedEvidence && (
                        <span className="inline-flex items-center gap-1 text-[11px] font-medium px-2 py-0.5 rounded-full bg-amber-500/15 text-amber-700 dark:text-amber-300">
                          <RefreshCw className="h-3 w-3" />
                          Update available
                        </span>
                      )}
                    </div>
                    <div className="text-xs text-muted-foreground">
                      Progress: {rm.completedTasks}/{rm.totalTasks} tasks ({rm.completionPercent}%) · {rm.weeklyHours}h/wk
                    </div>
                    <Link
                      to={`/roadmap/${rm.id}`}
                      className="inline-flex items-center gap-1 text-xs font-medium text-primary hover:underline"
                    >
                      Open roadmap
                      <ArrowRight className="h-3.5 w-3.5" />
                    </Link>
                  </div>
                ))}
              </div>
            )}
          </Card>
        </div>
      )}
    </div>
  )
}


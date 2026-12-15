import { useEffect, useMemo, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { AlertTriangle, ArrowLeft, CheckCircle2, RefreshCw } from 'lucide-react'
import { fetchAdaptiveRecommendations, fetchRoadmap, regenerateRoadmap, updateTaskStatus } from '@/services/api'
import type { AdaptiveConceptRecommendation, LearningTaskStatus, RoadmapDetail, RoadmapItem } from '@/types/api'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { RoadmapItemCard } from '@/features/roadmap/RoadmapItemCard'

export function RoadmapDetailPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()

  const [roadmap, setRoadmap] = useState<RoadmapDetail | null>(null)
  const [adaptiveBySkillId, setAdaptiveBySkillId] = useState<Record<string, AdaptiveConceptRecommendation>>({})
  const [loading, setLoading] = useState(true)
  const [regenerating, setRegenerating] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!id) return
    let active = true
    fetchRoadmap(id)
      .then((data) => {
        if (active) {
          setRoadmap(data)
          setError(null)
          fetchAdaptiveRecommendations(data.roleId, 30, false)
            .then((adap) => {
              if (!active) return
              const map: Record<string, AdaptiveConceptRecommendation> = {}
              for (const rec of adap.recommendations) {
                const sid = rec.parentSkillId ?? rec.conceptId
                if (!map[sid]) map[sid] = rec
              }
              setAdaptiveBySkillId(map)
            })
            .catch(() => {})
        }
      })
      .catch((err) => {
        if (active) setError(err instanceof Error ? err.message : 'Unable to load roadmap')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [id])

  async function handleStatusChange(itemId: string, status: LearningTaskStatus) {
    if (!roadmap) return
    const updatedItem = await updateTaskStatus(roadmap.id, itemId, { status })
    setRoadmap((prev) => {
      if (!prev) return prev
      const nextItems = prev.items.map((it) => (it.id === itemId ? updatedItem : it))
      const completed = nextItems.filter(
        (it) => it.status === 'READY_FOR_REASSESSMENT' || it.status === 'REQUIREMENT_MET'
      ).length
      const pct = nextItems.length > 0 ? Math.round((completed / nextItems.length) * 10000) / 100 : 0
      return {
        ...prev,
        items: nextItems,
        completedTasks: completed,
        completionPercent: pct,
      }
    })
  }

  async function handleRegenerate() {
    if (!roadmap) return
    setRegenerating(true)
    setError(null)
    try {
      const next = await regenerateRoadmap(roadmap.id)
      navigate(`/roadmap/${next.id}`, { replace: true })
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to regenerate roadmap')
    } finally {
      setRegenerating(false)
    }
  }

  const itemsByWeek = useMemo(() => {
    if (!roadmap) return []
    const map = new Map<number, RoadmapItem[]>()
    for (const item of roadmap.items) {
      const list = map.get(item.weekNumber) ?? []
      list.push(item)
      map.set(item.weekNumber, list)
    }
    return Array.from(map.entries()).sort((a, b) => a[0] - b[0])
  }, [roadmap])

  if (loading) {
    return <Card className="p-6 text-sm text-muted-foreground">Loading personalized roadmap...</Card>
  }

  if (error || !roadmap) {
    return (
      <div className="space-y-4">
        <div className="rounded-lg border border-destructive/30 bg-destructive/10 p-4 text-sm text-destructive" role="alert">
          {error ?? 'Roadmap not found'}
        </div>
        <Link to="/roadmap">
          <Button variant="outline" size="sm">
            <ArrowLeft className="h-4 w-4" />
            Back to Roadmaps
          </Button>
        </Link>
      </div>
    )
  }

  const isArchived = roadmap.status === 'ARCHIVED'

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="space-y-1">
          <Link
            to="/roadmap"
            className="inline-flex items-center gap-1.5 text-xs font-medium text-muted-foreground hover:text-foreground"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            All career targets
          </Link>
          <div className="flex flex-wrap items-center gap-2.5">
            <h1 className="text-2xl font-bold tracking-tight text-foreground">
              {roadmap.roleName} Roadmap
            </h1>
            <span
              className={`px-2.5 py-0.5 rounded-full text-xs font-medium ${
                isArchived ? 'bg-muted text-muted-foreground' : 'bg-emerald-500/15 text-emerald-700 dark:text-emerald-300'
              }`}
            >
              {roadmap.status}
            </span>
          </div>
          <p className="text-sm text-muted-foreground">{roadmap.roleDescription}</p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Link to="/assessments">
            <Button variant="outline" size="sm">
              Take Reassessment
            </Button>
          </Link>
          {!isArchived && (
            <Button size="sm" onClick={handleRegenerate} disabled={regenerating}>
              <RefreshCw className={`h-4 w-4 ${regenerating ? 'animate-spin' : ''}`} />
              {regenerating ? 'Regenerating...' : 'Regenerate Roadmap'}
            </Button>
          )}
        </div>
      </div>

      {roadmap.outdatedEvidence && !isArchived && (
        <div
          role="status"
          className="rounded-xl border border-amber-500/40 bg-amber-500/10 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
        >
          <div className="flex items-start gap-3">
            <AlertTriangle className="h-5 w-5 text-amber-600 shrink-0 mt-0.5" />
            <div className="space-y-0.5">
              <p className="text-sm font-semibold text-foreground">
                New assessment evidence is available
              </p>
              <p className="text-xs text-muted-foreground">
                {roadmap.reassessmentGuidance}
              </p>
            </div>
          </div>
          <Button size="sm" onClick={handleRegenerate} disabled={regenerating}>
            Update Roadmap Now
          </Button>
        </div>
      )}

      <div className="grid gap-4 sm:grid-cols-3">
        <Card className="p-4 space-y-1">
          <div className="text-xs text-muted-foreground">Learning Task Progress</div>
          <div className="text-xl font-bold text-foreground">
            {roadmap.completedTasks} / {roadmap.totalTasks} tasks ({roadmap.completionPercent}%)
          </div>
          <div className="w-full h-2 rounded-full bg-muted overflow-hidden mt-2">
            <div
              className="h-full bg-primary transition-all"
              style={{ width: `${Math.min(100, roadmap.completionPercent)}%` }}
            />
          </div>
        </Card>

        <Card className="p-4 space-y-1">
          <div className="text-xs text-muted-foreground">Study Pacing</div>
          <div className="text-xl font-bold text-foreground">{roadmap.weeklyHours} hours / week</div>
          <p className="text-xs text-muted-foreground">{roadmap.timelineDisclaimer}</p>
        </Card>

        <Card className="p-4 space-y-1">
          <div className="text-xs text-muted-foreground">Competency Validation Rule</div>
          <div className="flex items-center gap-1.5 text-sm font-semibold text-foreground">
            <CheckCircle2 className="h-4 w-4 text-primary shrink-0" />
            Assessments verify mastery
          </div>
          <p className="text-xs text-muted-foreground">
            {roadmap.reassessmentGuidance}
          </p>
        </Card>
      </div>

      <div className="space-y-6">
        {itemsByWeek.map(([week, items]) => (
          <section key={week} className="space-y-3">
            <div className="flex items-center justify-between border-b border-border pb-2">
              <h2 className="text-base font-semibold text-foreground">
                Week {week} Milestone
              </h2>
              <span className="text-xs text-muted-foreground">
                {items.reduce((sum, i) => sum + i.estimatedMinutes, 0)} estimated mins · {items.length} tasks
              </span>
            </div>
            <div className="space-y-3">
              {items.map((item) => (
                <RoadmapItemCard
                  key={item.id}
                  roadmapId={roadmap.id}
                  item={item}
                  isArchived={isArchived}
                  adaptiveRec={adaptiveBySkillId[item.skillId] ?? null}
                  onStatusChange={handleStatusChange}
                />
              ))}
            </div>
          </section>
        ))}
      </div>
    </div>
  )
}

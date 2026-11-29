import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowLeft, ArrowRight } from 'lucide-react'
import { fetchRoadmaps } from '@/services/api'
import type { RoadmapSummary } from '@/types/api'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'

export function RoadmapHistoryPage() {
  const [roadmaps, setRoadmaps] = useState<RoadmapSummary[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let active = true
    fetchRoadmaps()
      .then((data) => {
        if (active) setRoadmaps(data)
      })
      .catch((err) => {
        if (active) setError(err instanceof Error ? err.message : 'Unable to load roadmap history')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [])

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between gap-4">
        <div>
          <Link
            to="/roadmap"
            className="inline-flex items-center gap-1.5 text-xs font-medium text-muted-foreground hover:text-foreground"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            Back to Roadmap Builder
          </Link>
          <h1 className="text-2xl font-bold tracking-tight text-foreground mt-1">
            Roadmap History & Revisions
          </h1>
          <p className="text-sm text-muted-foreground">
            All active and archived personalized roadmaps are preserved for auditability.
          </p>
        </div>
      </div>

      {error && (
        <div className="rounded-lg border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive" role="alert">
          {error}
        </div>
      )}

      {loading ? (
        <Card className="p-6 text-sm text-muted-foreground">Loading roadmap history...</Card>
      ) : roadmaps.length === 0 ? (
        <Card className="p-6 space-y-3">
          <p className="text-sm text-muted-foreground">You have not generated any learning roadmaps yet.</p>
          <Link to="/roadmap">
            <Button size="sm">Create your first roadmap</Button>
          </Link>
        </Card>
      ) : (
        <div className="space-y-3">
          {roadmaps.map((rm) => (
            <Card key={rm.id} className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <div className="space-y-1">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="font-semibold text-foreground">{rm.roleName}</span>
                  <span
                    className={`px-2 py-0.5 rounded-full text-xs font-medium ${
                      rm.status === 'ACTIVE'
                        ? 'bg-emerald-500/15 text-emerald-700 dark:text-emerald-300'
                        : 'bg-muted text-muted-foreground'
                    }`}
                  >
                    {rm.status}
                  </span>
                  <span className="text-xs text-muted-foreground">({rm.generationBasis})</span>
                </div>
                <div className="text-xs text-muted-foreground">
                  Generated {new Date(rm.generatedAt).toLocaleString()} · {rm.completedTasks}/{rm.totalTasks} tasks ({rm.completionPercent}%)
                </div>
              </div>
              <Link to={`/roadmap/${rm.id}`}>
                <Button variant="outline" size="sm">
                  View Details
                  <ArrowRight className="h-3.5 w-3.5" />
                </Button>
              </Link>
            </Card>
          ))}
        </div>
      )}
    </div>
  )
}


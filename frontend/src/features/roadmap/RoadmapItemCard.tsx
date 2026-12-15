import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ExternalLink, Sparkles, Clock, BookOpen, Target } from 'lucide-react'
import type {
  AdaptiveConceptRecommendation,
  FeedbackRating,
  LearningPromptResponse,
  LearningTaskStatus,
  RoadmapItem,
} from '@/types/api'
import { fetchLearningPrompt, submitResourceFeedback } from '@/services/api'
import { Button } from '@/components/ui/Button'
import { LearningPromptCard } from './LearningPromptCard'
import { cn } from '@/lib/utils'

interface RoadmapItemCardProps {
  roadmapId: string
  item: RoadmapItem
  isArchived: boolean
  adaptiveRec?: AdaptiveConceptRecommendation | null
  onStatusChange: (itemId: string, status: LearningTaskStatus) => Promise<void>
}

const TASK_TYPE_STYLES: Record<RoadmapItem['taskType'], { label: string; className: string }> = {
  ASSESS_FIRST: { label: 'Assess First', className: 'bg-amber-500/15 text-amber-700 dark:text-amber-300' },
  LEARN: { label: 'Learn', className: 'bg-primary/15 text-primary' },
  PRACTICE: { label: 'Practice', className: 'bg-indigo-500/15 text-indigo-700 dark:text-indigo-300' },
  REASSESS: { label: 'Reassess', className: 'bg-emerald-500/15 text-emerald-700 dark:text-emerald-300' },
  MAINTAIN: { label: 'Maintain', className: 'bg-muted text-muted-foreground' },
}

const STATUS_LABELS: Record<LearningTaskStatus, string> = {
  NOT_STARTED: 'Not Started',
  IN_PROGRESS: 'In Progress',
  READY_FOR_REASSESSMENT: 'Ready for Reassessment',
  NEEDS_FURTHER_LEARNING: 'Needs Further Learning (Evidence)',
  REQUIREMENT_MET: 'Requirement Met (Evidence)',
}

const EDITABLE_STATUSES: LearningTaskStatus[] = [
  'NOT_STARTED',
  'IN_PROGRESS',
  'READY_FOR_REASSESSMENT',
]

export function RoadmapItemCard({
  roadmapId,
  item,
  isArchived,
  adaptiveRec,
  onStatusChange,
}: RoadmapItemCardProps) {
  const [updating, setUpdating] = useState(false)
  const [feedbackNotice, setFeedbackNotice] = useState<string | null>(null)
  const [promptLoading, setPromptLoading] = useState(false)
  const [promptData, setPromptData] = useState<LearningPromptResponse | null>(null)
  const [promptError, setPromptError] = useState<string | null>(null)

  const typeMeta = TASK_TYPE_STYLES[item.taskType]
  const isCompleted =
    item.status === 'READY_FOR_REASSESSMENT' || item.status === 'REQUIREMENT_MET'

  async function handleSelectStatus(newStatus: LearningTaskStatus) {
    setUpdating(true)
    try {
      await onStatusChange(item.id, newStatus)
    } finally {
      setUpdating(false)
    }
  }

  async function handleOpenPrompt() {
    if (promptData) {
      setPromptData(null)
      return
    }
    setPromptLoading(true)
    setPromptError(null)
    try {
      const res = await fetchLearningPrompt(roadmapId, item.skillId)
      setPromptData(res)
    } catch (err) {
      setPromptError(err instanceof Error ? err.message : 'Unable to generate learning prompt')
    } finally {
      setPromptLoading(false)
    }
  }

  async function handleResourceFeedback(rating: FeedbackRating) {
    if (!item.resource) return
    try {
      await submitResourceFeedback({
        granularity: 'SKILL',
        conceptId: item.skillId,
        curatedResourceId: item.resource.id,
        rating,
      })
      setFeedbackNotice(`Feedback saved (${rating.replaceAll('_', ' ')}).`)
    } catch {
      setFeedbackNotice('Unable to save feedback.')
    }
  }

  return (
    <div
      className={cn(
        'rounded-xl border bg-card p-4 space-y-3 transition-colors',
        isCompleted ? 'border-emerald-500/30 bg-emerald-500/5' : 'border-border'
      )}
    >
      <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
        <div className="space-y-1.5 min-w-0">
          <div className="flex flex-wrap items-center gap-2">
            <span className={cn('px-2 py-0.5 rounded-full text-xs font-medium', typeMeta.className)}>
              {typeMeta.label}
            </span>
            <span className="text-xs font-medium text-muted-foreground">
              {item.skillName} · {item.skillCategory}
            </span>
            <span className="inline-flex items-center gap-1 text-xs text-muted-foreground">
              <Clock className="h-3 w-3" />
              {item.estimatedMinutes} min
            </span>
          </div>

          <h3 className="text-base font-semibold text-foreground">{item.title}</h3>
          <p className="text-sm text-muted-foreground">{item.objective}</p>

          <div className="flex flex-wrap items-center gap-3 text-xs text-muted-foreground pt-1">
            <span>
              Evidence:{' '}
              {item.evidenceStatus === 'MEASURED' && item.measuredScore !== null
                ? `${item.measuredScore}% measured`
                : 'Unassessed'}
            </span>
            <span>Target: {item.requiredLevel}%</span>
            {item.gap !== null && item.gap > 0 && <span>Gap: {item.gap} pts</span>}
            {item.priority !== null && item.priority > 0 && <span>Priority: {item.priority}</span>}
          </div>
        </div>

        <div className="flex flex-col sm:items-end gap-2 shrink-0">
          {item.taskType === 'MAINTAIN' ? (
            <span className="px-2.5 py-1 rounded-lg border border-emerald-500/30 bg-emerald-500/10 text-xs font-medium text-emerald-700 dark:text-emerald-300">
              {STATUS_LABELS[item.status]}
            </span>
          ) : (
            <>
              <label className="sr-only" htmlFor={`status-${item.id}`}>
                Task status for {item.title}
              </label>
              <select
                id={`status-${item.id}`}
                value={item.status}
                disabled={isArchived || updating}
                onChange={(e) => handleSelectStatus(e.target.value as LearningTaskStatus)}
                className="rounded-lg border border-border bg-background px-2.5 py-1.5 text-xs font-medium text-foreground focus:outline-none focus:ring-2 focus:ring-primary/40 disabled:opacity-60"
              >
                {item.status === 'NEEDS_FURTHER_LEARNING' && (
                  <option value="NEEDS_FURTHER_LEARNING" disabled>
                    {STATUS_LABELS.NEEDS_FURTHER_LEARNING}
                  </option>
                )}
                {(item.taskType === 'ASSESS_FIRST'
                  ? EDITABLE_STATUSES.filter((s) => s !== 'READY_FOR_REASSESSMENT')
                  : EDITABLE_STATUSES
                ).map((statusKey) => (
                  <option key={statusKey} value={statusKey}>
                    {STATUS_LABELS[statusKey]}
                  </option>
                ))}
              </select>
            </>
          )}

          <Button
            size="sm"
            variant="outline"
            onClick={handleOpenPrompt}
            disabled={promptLoading}
          >
            <Sparkles className="h-3.5 w-3.5" />
            {promptLoading ? 'Loading prompt...' : promptData ? 'Hide AI Prompt' : 'AI Tutor Prompt'}
          </Button>
          {isCompleted && !isArchived && (
            <Link to={`/competencies?verifySkillId=${item.skillId}`}>
              <Button type="button" variant="secondary" size="sm">
                <Target className="h-3.5 w-3.5" />
                Verify via Targeted Reassessment
              </Button>
            </Link>
          )}
        </div>
      </div>

      {item.resource && (
        <div className="rounded-lg border border-border bg-muted/40 p-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2">
          <div className="space-y-0.5 min-w-0">
            <div className="flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
              <BookOpen className="h-3.5 w-3.5 text-primary shrink-0" />
              <span className="font-medium text-foreground">{item.resource.provider}</span>
              <span>· {item.resource.resourceType}</span>
              <span>· {item.resource.difficulty}</span>
            </div>
            {item.resource.prerequisiteNote && (
              <p className="text-xs text-muted-foreground">
                Prerequisite: {item.resource.prerequisiteNote}
              </p>
            )}
          </div>
          <a
            href={item.resource.url}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-1.5 text-xs font-medium text-primary hover:underline shrink-0"
          >
            Open resource
            <ExternalLink className="h-3.5 w-3.5" />
          </a>
        </div>
      )}

      {item.resource && !isArchived && (
        <div className="flex flex-wrap items-center gap-2 text-xs">
          <Button type="button" size="sm" variant="outline" onClick={() => handleResourceFeedback('HELPFUL')}>
            Helpful
          </Button>
          <Button type="button" size="sm" variant="outline" onClick={() => handleResourceFeedback('NOT_HELPFUL')}>
            Not Helpful
          </Button>
          {feedbackNotice && <span className="text-muted-foreground">{feedbackNotice}</span>}
        </div>
      )}

      {adaptiveRec && (
        <div className="rounded-lg border border-primary/20 bg-primary/5 p-3 space-y-1.5 text-xs">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="font-medium text-foreground">
              Adaptive Strategy: {adaptiveRec.selectedStrategy.replaceAll('_', ' ')}
            </span>
            <span className="text-muted-foreground">
              {adaptiveRec.recommendedNextAction.replaceAll('_', ' ')}
            </span>
          </div>
          <p className="text-muted-foreground">{adaptiveRec.strategyExplanation}</p>
          {adaptiveRec.rankedResources.length > 1 && (
            <div className="flex flex-wrap items-center gap-2 pt-1">
              <span className="text-muted-foreground">Alternatives:</span>
              {adaptiveRec.rankedResources.slice(1, 3).map((alt) => (
                <a
                  key={alt.canonicalUrl}
                  href={alt.canonicalUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="text-primary hover:underline"
                >
                  {alt.title} ({alt.providerCode})
                </a>
              ))}
            </div>
          )}
        </div>
      )}

      {promptError && (
        <p className="text-xs text-destructive" role="alert">
          {promptError}
        </p>
      )}

      {promptData && (
        <LearningPromptCard promptData={promptData} onClose={() => setPromptData(null)} />
      )}
    </div>
  )
}


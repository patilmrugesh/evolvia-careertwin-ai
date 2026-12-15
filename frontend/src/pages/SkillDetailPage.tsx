import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import {
  AlertCircle,
  ArrowLeft,
  BookOpen,
  ChevronDown,
  ChevronRight,
  ExternalLink,
  GitBranch,
  Layers,
  Loader2,
  Play,
  ShieldCheck,
  Target,
} from 'lucide-react'
import { fetchSkillAdaptiveResources, fetchSkillCompetency, fetchSkillTaxonomy } from '@/services/api'
import {
  ApiError,
  type CompetencyDetailResponse,
  type PrerequisiteNode,
  type RankedResource,
  type SkillTaxonomy,
  type TopicSummary,
} from '@/types/api'
import { formatTaxonomyLoadError } from '@/lib/taxonomy'
import { formatEvidenceStatusLabel } from '@/lib/assessment'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'

/**
 * Skill Detail Page (V1.1).
 *
 * Shows the ordered Topic -> Subtopic hierarchy for a single skill, learning objectives,
 * REQUIRED vs RECOMMENDED prerequisites, topic-level resources, and broad skill-level
 * resources (topicId === null). Keeps topic-level mastery honestly marked UNKNOWN.
 */
export function SkillDetailPage() {
  const { skillId } = useParams<{ skillId: string }>()
  const [taxonomy, setTaxonomy] = useState<SkillTaxonomy | null>(null)
  const [competency, setCompetency] = useState<CompetencyDetailResponse | null>(null)
  const [adaptiveResources, setAdaptiveResources] = useState<RankedResource[]>([])
  const [loading, setLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [retryTick, setRetryTick] = useState(0)
  const [expandedTopicIds, setExpandedTopicIds] = useState<Record<string, boolean>>({})

  function handleRetry() {
    setLoading(true)
    setErrorMessage(null)
    setRetryTick((t) => t + 1)
  }

  useEffect(() => {
    if (!skillId) return
    let active = true

    fetchSkillTaxonomy(skillId)
      .then((data) => {
        if (!active) return
        setTaxonomy(data)
        setErrorMessage(null)
        if (data.topics.length > 0) {
          setExpandedTopicIds({ [data.topics[0].id]: true })
        }
        fetchSkillCompetency(skillId)
          .then((comp) => {
            if (active) setCompetency(comp)
          })
          .catch(() => {
            // Optional longitudinal context; keep Skill Explorer resilient
          })
        fetchSkillAdaptiveResources(skillId)
          .then((res) => {
            if (active) setAdaptiveResources(res)
          })
          .catch(() => {})
      })
      .catch((err: Error) => {
        if (!active) return
        const status = err instanceof ApiError ? err.status : undefined
        setErrorMessage(formatTaxonomyLoadError(status, err.message))
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [skillId, retryTick])

  function toggleTopic(topicId: string) {
    setExpandedTopicIds((prev) => ({
      ...prev,
      [topicId]: !prev[topicId],
    }))
  }

  function renderPrereqBadge(pre: PrerequisiteNode) {
    return (
      <Badge
        key={`${pre.conceptType}-${pre.id}-${pre.strength}`}
        variant={pre.strength === 'REQUIRED' ? 'default' : 'outline'}
        className="text-[11px]"
      >
        {pre.strength}: {pre.name}
      </Badge>
    )
  }

  const effectiveLoading = Boolean(skillId) && loading
  const effectiveError = !skillId ? 'Skill identifier is missing.' : errorMessage

  if (effectiveLoading) {
    return (
      <div className="flex min-h-[50vh] flex-col items-center justify-center gap-3 text-muted-foreground">
        <Loader2 className="h-6 w-6 animate-spin text-primary" />
        <p className="text-sm">Loading topic hierarchy...</p>
      </div>
    )
  }

  if (effectiveError || !taxonomy) {
    return (
      <Card className="mx-auto max-w-xl border-destructive/30">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-destructive">
            <AlertCircle className="h-5 w-5" />
            Unable to Load Skill Details
          </CardTitle>
          <CardDescription>{effectiveError || 'Skill not found.'}</CardDescription>
        </CardHeader>
        <CardContent className="flex flex-wrap gap-2">
          <Button type="button" onClick={handleRetry}>
            Retry
          </Button>
          <Link to="/skills">
            <Button type="button" variant="outline">
              Back to Skill Explorer
            </Button>
          </Link>
        </CardContent>
      </Card>
    )
  }

  const isMeasured = taxonomy.evidenceStatus === 'MEASURED' && taxonomy.score !== null

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <Link
          to="/skills"
          className="inline-flex items-center gap-1.5 text-sm font-medium text-muted-foreground hover:text-foreground"
        >
          <ArrowLeft className="h-4 w-4" />
          All Skills
        </Link>
        <Badge variant="outline">{taxonomy.category}</Badge>
      </div>

      {/* Skill summary header */}
      <Card>
        <CardHeader>
          <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
            <div>
              <CardTitle className="text-2xl">{taxonomy.name}</CardTitle>
              <CardDescription className="mt-1">
                Curriculum map: {taxonomy.topics.length} ordered topics · {taxonomy.questionCount}{' '}
                curated questions, prerequisites, and learning resources.
              </CardDescription>
            </div>
            <div className="flex flex-wrap items-center gap-2">
              {isMeasured ? (
                <Badge className="bg-emerald-500/10 text-emerald-700 border-emerald-500/30 dark:text-emerald-300">
                  <ShieldCheck className="h-3.5 w-3.5" />
                  Skill Score: {Math.round(taxonomy.score ?? 0)}% (Measured)
                </Badge>
              ) : (
                <Badge variant="secondary">Skill Score: Not yet measured (UNKNOWN)</Badge>
              )}
              {competency?.profile && (
                <Badge variant="outline" className="text-xs">
                  Longitudinal:{' '}
                  {competency.profile.proficiencyScore != null
                    ? `${Math.round(competency.profile.proficiencyScore)}%`
                    : 'UNKNOWN'}{' '}
                  · {competency.profile.proficiencyBand}
                </Badge>
              )}
              <Link to={`/assessments?scopeType=SKILL&scopeId=${taxonomy.id}`}>
                <Button size="sm">
                  <Play className="h-3.5 w-3.5" />
                  Assess Skill
                </Button>
              </Link>
              <Link to="/competencies">
                <Button variant="outline" size="sm">
                  Mastery Profile
                </Button>
              </Link>
            </div>
          </div>

          {adaptiveResources.length > 0 && (
            <div className="mt-4 pt-3 border-t border-border space-y-1.5">
              <p className="text-xs font-medium text-foreground">
                Curated &amp; Discovered Resources ({adaptiveResources.length})
              </p>
              <div className="flex flex-wrap gap-2">
                {adaptiveResources.slice(0, 4).map((r) => (
                  <a
                    key={r.canonicalUrl}
                    href={r.canonicalUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center gap-1.5 rounded-md border border-border bg-muted/40 px-2.5 py-1 text-xs hover:bg-muted"
                  >
                    <span className="font-medium text-primary">{r.title}</span>
                    <Badge variant="outline" className="text-[10px]">{r.providerCode}</Badge>
                    <span className="text-[10px] text-muted-foreground">
                      {r.metadataVerified ? 'Verified' : r.metadataStatus}
                    </span>
                  </a>
                ))}
              </div>
            </div>
          )}

          {taxonomy.prerequisites.length > 0 && (
            <div className="mt-3 space-y-1.5 border-t border-border pt-3">
              <p className="flex items-center gap-1.5 text-xs font-medium text-muted-foreground">
                <GitBranch className="h-3.5 w-3.5" />
                Skill Prerequisites
              </p>
              <div className="flex flex-wrap gap-1.5">
                {taxonomy.prerequisites.map(renderPrereqBadge)}
              </div>
            </div>
          )}
        </CardHeader>
      </Card>

      {/* Ordered Topics & Subtopics */}
      <section aria-labelledby="topics-heading" className="space-y-3">
        <div className="flex flex-col gap-1 sm:flex-row sm:items-center sm:justify-between">
          <h2 id="topics-heading" className="flex items-center gap-2 text-lg font-semibold">
            <Layers className="h-5 w-5 text-primary" />
            Topics &amp; Subtopics (Prerequisite Order)
          </h2>
          <p className="text-xs text-muted-foreground">
            Topic mastery reflects your latest granular or skill-level evidence (MEASURED, INSUFFICIENT EVIDENCE, or UNKNOWN).
          </p>
        </div>

        {taxonomy.topics.map((topic: TopicSummary, idx: number) => {
          const isOpen = !!expandedTopicIds[topic.id]
          const panelId = `topic-panel-${topic.id}`
          return (
            <Card key={topic.id} className="overflow-hidden">
              <button
                type="button"
                aria-expanded={isOpen}
                aria-controls={panelId}
                onClick={() => toggleTopic(topic.id)}
                className="flex w-full items-start justify-between gap-3 p-4 text-left transition-colors hover:bg-muted/40 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary"
              >
                <div className="min-w-0 flex-1 space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-xs font-semibold text-primary">
                      Topic {idx + 1}
                    </span>
                    <Badge variant="outline" className="text-[11px]">
                      {topic.difficulty}
                    </Badge>
                    <Badge
                      variant={topic.masteryStatus === 'MEASURED' ? 'default' : 'secondary'}
                      className="text-[11px]"
                    >
                      Topic Mastery: {formatEvidenceStatusLabel(topic.masteryStatus)}
                    </Badge>
                    <span className="text-xs text-muted-foreground">
                      {topic.subtopics.length} subtopics · {topic.questionCount} questions
                    </span>
                  </div>
                  <h3 className="text-base font-semibold text-foreground">{topic.name}</h3>
                  <p className="text-sm text-muted-foreground">{topic.description}</p>
                </div>
                <span className="mt-1 shrink-0 text-muted-foreground">
                  {isOpen ? <ChevronDown className="h-5 w-5" /> : <ChevronRight className="h-5 w-5" />}
                </span>
              </button>

              {isOpen && (
                <div id={panelId} className="space-y-4 border-t border-border bg-muted/20 p-4">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-xs text-muted-foreground">
                      Practice or assess this topic directly without overwriting broad skill competency.
                    </span>
                    <Link
                      to={`/assessments?scopeType=TOPIC&scopeId=${topic.id}&skillId=${taxonomy.id}`}
                    >
                      <Button variant="outline" size="sm">
                        <Play className="h-3.5 w-3.5" />
                        Assess Topic
                      </Button>
                    </Link>
                  </div>
                  <div className="rounded-md border border-border bg-background p-3">
                    <p className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-primary">
                      <Target className="h-3.5 w-3.5" />
                      Learning Objective
                    </p>
                    <p className="mt-1 text-sm text-foreground">{topic.learningObjective}</p>
                  </div>

                  {topic.prerequisites.length > 0 && (
                    <div className="space-y-1.5">
                      <p className="flex items-center gap-1.5 text-xs font-medium text-muted-foreground">
                        <GitBranch className="h-3.5 w-3.5" />
                        Topic Prerequisites
                      </p>
                      <div className="flex flex-wrap gap-1.5">
                        {topic.prerequisites.map(renderPrereqBadge)}
                      </div>
                      <ul className="space-y-1 text-xs text-muted-foreground">
                        {topic.prerequisites.map((pre) => (
                          <li key={`rat-${pre.id}-${pre.strength}`}>
                            <span className="font-medium text-foreground">{pre.name}</span> ({pre.strength}): {pre.rationale}
                          </li>
                        ))}
                      </ul>
                    </div>
                  )}

                  {/* Subtopics */}
                  <div className="space-y-2">
                    <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                      Subtopics
                    </p>
                    <div className="grid gap-2.5 sm:grid-cols-2 lg:grid-cols-3">
                      {topic.subtopics.map((sub) => (
                        <div
                          key={sub.id}
                          className="flex flex-col justify-between rounded-md border border-border bg-background p-3"
                        >
                          <div className="space-y-1.5">
                            <div className="flex flex-wrap items-center justify-between gap-1">
                              <Badge variant="outline" className="text-[10px]">
                                {sub.difficulty}
                              </Badge>
                              <span className="text-[11px] text-muted-foreground">
                                {sub.questionCount} questions
                              </span>
                            </div>
                            <h4 className="text-sm font-semibold text-foreground">{sub.name}</h4>
                            <p className="text-xs text-muted-foreground">{sub.learningObjective}</p>
                          </div>
                          {sub.prerequisites.length > 0 && (
                            <div className="mt-2 flex flex-wrap gap-1 border-t border-border pt-2">
                              {sub.prerequisites.map(renderPrereqBadge)}
                            </div>
                          )}
                          {sub.questionCount > 0 && (
                            <div className="mt-2 border-t border-border pt-2">
                              <Link
                                to={`/assessments?scopeType=SUBTOPIC&scopeId=${sub.id}&skillId=${taxonomy.id}&topicId=${topic.id}`}
                                className="inline-flex items-center gap-1 text-xs font-medium text-primary hover:underline"
                              >
                                <Play className="h-3 w-3" />
                                Assess Subtopic
                              </Link>
                            </div>
                          )}
                        </div>
                      ))}
                    </div>
                  </div>

                  {/* Topic-focused Resources */}
                  {topic.resources.length > 0 && (
                    <div className="space-y-2">
                      <p className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                        <BookOpen className="h-3.5 w-3.5" />
                        Focused Learning Resources
                      </p>
                      <div className="grid gap-2 sm:grid-cols-2">
                        {topic.resources.map((res) => (
                          <a
                            key={res.id}
                            href={res.url}
                            target="_blank"
                            rel="noreferrer"
                            className="flex items-start justify-between gap-2 rounded-md border border-border bg-background p-3 transition-colors hover:border-primary/40"
                          >
                            <div className="min-w-0 space-y-1">
                              <p className="truncate text-sm font-medium text-foreground">
                                {res.title}
                              </p>
                              <p className="text-xs text-muted-foreground">
                                {res.provider} · {res.resourceType} · ~{res.estimatedMinutes} min
                              </p>
                            </div>
                            <ExternalLink className="mt-0.5 h-4 w-4 shrink-0 text-muted-foreground" />
                          </a>
                        ))}
                      </div>
                    </div>
                  )}
                </div>
              )}
            </Card>
          )
        })}
      </section>

      {/* Broad Skill-Level Resources (topicId === null) */}
      {taxonomy.skillLevelResources.length > 0 && (
        <section aria-labelledby="broad-resources-heading" className="space-y-3">
          <div>
            <h2 id="broad-resources-heading" className="flex items-center gap-2 text-lg font-semibold">
              <BookOpen className="h-5 w-5 text-primary" />
              Skill-Wide &amp; Multi-Topic References
            </h2>
            <p className="text-xs text-muted-foreground">
              Broad foundational guides spanning multiple topics within {taxonomy.name}.
            </p>
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            {taxonomy.skillLevelResources.map((res) => (
              <a
                key={res.id}
                href={res.url}
                target="_blank"
                rel="noreferrer"
                className="flex items-start justify-between gap-3 rounded-lg border border-border bg-card p-4 transition-colors hover:border-primary/40"
              >
                <div className="min-w-0 space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <Badge variant="outline" className="text-[10px]">
                      {res.resourceType}
                    </Badge>
                    <span className="text-xs text-muted-foreground">
                      {res.provider} · ~{res.estimatedMinutes} min
                    </span>
                  </div>
                  <p className="font-medium text-foreground">{res.title}</p>
                  <p className="text-xs text-muted-foreground">{res.learningObjective}</p>
                </div>
                <ExternalLink className="mt-1 h-4 w-4 shrink-0 text-muted-foreground" />
              </a>
            ))}
          </div>
        </section>
      )}
    </div>
  )
}

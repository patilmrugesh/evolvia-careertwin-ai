import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  AlertCircle,
  ArrowRight,
  BookOpen,
  GitBranch,
  Layers,
  Loader2,
  Search,
  ShieldCheck,
} from 'lucide-react'
import { fetchSkills } from '@/services/api'
import { ApiError, type SkillSummary } from '@/types/api'
import {
  extractSkillCategories,
  filterSkills,
  formatSkillCompetencyLabel,
  formatTaxonomyLoadError,
  isSkillMeasured,
} from '@/lib/taxonomy'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card'
import { Badge } from '@/components/ui/Badge'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'

/**
 * Skill Explorer Page (V1.1).
 *
 * Displays all 10 curated skills with their topic/subtopic counts, question coverage,
 * prerequisite dependencies, and honest MEASURED vs UNKNOWN skill competency status.
 */
export function SkillExplorerPage() {
  const [skills, setSkills] = useState<SkillSummary[]>([])
  const [loading, setLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [retryTick, setRetryTick] = useState(0)
  const [query, setQuery] = useState('')
  const [selectedCategory, setSelectedCategory] = useState<string>('ALL')

  function handleRetry() {
    setLoading(true)
    setErrorMessage(null)
    setRetryTick((t) => t + 1)
  }

  useEffect(() => {
    let active = true

    fetchSkills()
      .then((data) => {
        if (!active) return
        setSkills(data)
        setErrorMessage(null)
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
  }, [retryTick])

  const categories = useMemo(() => extractSkillCategories(skills), [skills])

  const filteredSkills = useMemo(
    () => filterSkills(skills, query, selectedCategory),
    [skills, query, selectedCategory]
  )

  if (loading) {
    return (
      <div className="flex min-h-[50vh] flex-col items-center justify-center gap-3 text-muted-foreground">
        <Loader2 className="h-6 w-6 animate-spin text-primary" />
        <p className="text-sm">Loading Skill &amp; Topic Taxonomy...</p>
      </div>
    )
  }

  if (errorMessage) {
    return (
      <Card className="mx-auto max-w-xl border-destructive/30">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-destructive">
            <AlertCircle className="h-5 w-5" />
            Unable to Load Skill Explorer
          </CardTitle>
          <CardDescription>{errorMessage}</CardDescription>
        </CardHeader>
        <CardContent>
          <Button type="button" onClick={handleRetry}>
            Retry
          </Button>
        </CardContent>
      </Card>
    )
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wider text-primary">
            Curriculum Taxonomy &amp; Prerequisite Graph
          </p>
          <h1 className="mt-1 text-2xl font-bold tracking-tight sm:text-3xl">
            Skill Explorer
          </h1>
          <p className="mt-1 max-w-2xl text-sm text-muted-foreground">
            Inspect how each technical skill breaks down into topics, subtopics, learning objectives,
            and prerequisite dependencies. Skill scores reflect your latest validated assessment;
            topic-level mastery remains <span className="font-medium text-foreground">Not yet measured</span> in V1.1.
          </p>
        </div>
        <Link to="/assessments" className="shrink-0">
          <Button variant="outline" size="sm">
            Take Assessment
          </Button>
        </Link>
      </div>

      {/* Filter bar */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="relative w-full sm:max-w-xs">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
          <Input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Filter skills..."
            aria-label="Filter skills"
            className="pl-9"
          />
        </div>
        <div className="flex flex-wrap gap-1.5" role="group" aria-label="Filter by category">
          {categories.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setSelectedCategory(cat)}
              aria-pressed={selectedCategory === cat}
              className={`rounded-full border px-3 py-1 text-xs font-medium transition-colors ${
                selectedCategory === cat
                  ? 'border-primary bg-primary text-primary-foreground'
                  : 'border-border bg-background text-muted-foreground hover:text-foreground'
              }`}
            >
              {cat === 'ALL' ? 'All Categories' : cat}
            </button>
          ))}
        </div>
      </div>

      {filteredSkills.length === 0 ? (
        <Card>
          <CardContent className="py-10 text-center text-sm text-muted-foreground">
            No skills match your current filter.
          </CardContent>
        </Card>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {filteredSkills.map((skill) => {
            const measured = isSkillMeasured(skill)
            return (
              <Card key={skill.id} className="flex flex-col justify-between transition-shadow hover:shadow-md">
                <CardHeader className="pb-3">
                  <div className="flex items-start justify-between gap-2">
                    <Badge variant="outline">{skill.category}</Badge>
                    {measured ? (
                      <Badge className="bg-emerald-500/10 text-emerald-700 border-emerald-500/30 dark:text-emerald-300">
                        <ShieldCheck className="h-3 w-3" />
                        {formatSkillCompetencyLabel(skill)}
                      </Badge>
                    ) : (
                      <Badge variant="secondary">{formatSkillCompetencyLabel(skill)}</Badge>
                    )}
                  </div>
                  <CardTitle className="mt-2 text-lg">{skill.name}</CardTitle>
                  <CardDescription className="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs">
                    <span className="inline-flex items-center gap-1">
                      <Layers className="h-3.5 w-3.5" />
                      {skill.topicCount} topics
                    </span>
                    <span>{skill.subtopicCount} subtopics</span>
                    <span className="inline-flex items-center gap-1">
                      <BookOpen className="h-3.5 w-3.5" />
                      {skill.resourceCount} resources
                    </span>
                  </CardDescription>
                </CardHeader>

                <CardContent className="space-y-4 pt-0">
                  {skill.prerequisites.length > 0 && (
                    <div className="space-y-1.5">
                      <p className="flex items-center gap-1 text-xs font-medium text-muted-foreground">
                        <GitBranch className="h-3.5 w-3.5" />
                        Prerequisites
                      </p>
                      <div className="flex flex-wrap gap-1.5">
                        {skill.prerequisites.map((pre) => (
                          <Badge
                            key={`${pre.id}-${pre.strength}`}
                            variant={pre.strength === 'REQUIRED' ? 'default' : 'outline'}
                            className="text-[11px]"
                          >
                            {pre.strength}: {pre.name}
                          </Badge>
                        ))}
                      </div>
                    </div>
                  )}

                  <div className="flex items-center justify-between border-t border-border pt-3 text-xs text-muted-foreground">
                    <span>{skill.questionCount} assessment questions</span>
                    <Link
                      to={`/skills/${skill.id}`}
                      className="inline-flex items-center gap-1 font-medium text-primary hover:underline"
                    >
                      Explore Topics
                      <ArrowRight className="h-3.5 w-3.5" />
                    </Link>
                  </div>
                </CardContent>
              </Card>
            )
          })}
        </div>
      )}
    </div>
  )
}

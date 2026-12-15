import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import {
  AlertCircle,
  ArrowRight,
  BookOpen,
  Clock,
  Info,
  Layers,
  Loader2,
  Play,
  Target,
} from 'lucide-react'
import {
  createReassessmentPlan,
  fetchAssessmentCoverage,
  fetchAssessmentHistory,
  fetchCareers,
  fetchReassessmentRecommendations,
  fetchSkills,
  fetchSkillTaxonomy,
  startAssessment,
  startReassessmentPlan,
} from '@/services/api'
import {
  ApiError,
  type AssessmentCoverage,
  type AssessmentHistoryItem,
  type AssessmentScopeType,
  type CareerRole,
  type ReassessmentPlan,
  type SkillSummary,
  type TopicSummary,
} from '@/types/api'
import {
  buildAssessmentScopeParams,
  formatScopeTypeLabel,
  isGranularScope,
  resolveAssessmentSelectionFromSearchParams,
} from '@/lib/assessment'
import { Button } from '@/components/ui/Button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/Card'
import { Badge } from '@/components/ui/Badge'

/**
 * Assessment Selection, Instructions, and Assessment History page.
 */
export function AssessmentsPage() {
  const navigate = useNavigate()
  const [searchParams, setSearchParams] = useSearchParams()

  const initialSelection = resolveAssessmentSelectionFromSearchParams(searchParams)
  const [activeTab, setActiveTab] = useState<AssessmentScopeType>(initialSelection.scopeType)
  const [careers, setCareers] = useState<CareerRole[]>([])
  const [skills, setSkills] = useState<SkillSummary[]>([])
  const [topics, setTopics] = useState<TopicSummary[]>([])
  const [selectedSkillId, setSelectedSkillId] = useState<string>(initialSelection.skillId)
  const [selectedTopicId, setSelectedTopicId] = useState<string>(initialSelection.topicId)
  const [selectedSubtopicId, setSelectedSubtopicId] = useState<string>(initialSelection.subtopicId)
  const [questionCount, setQuestionCount] = useState<string>('10')
  const [coverageState, setCoverageState] = useState<{
    key: string
    data: AssessmentCoverage
  } | null>(null)
  const [history, setHistory] = useState<AssessmentHistoryItem[]>([])
  const [targetedPlans, setTargetedPlans] = useState<ReassessmentPlan[]>([])
  const [loading, setLoading] = useState(true)
  const [startingId, setStartingId] = useState<string | null>(null)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false

    Promise.all([
      fetchCareers(),
      fetchAssessmentHistory(),
      fetchSkills(),
      fetchReassessmentRecommendations().catch(() => null),
    ])
      .then(([loadedCareers, loadedHistory, loadedSkills, loadedRecs]) => {
        if (cancelled) return
        setCareers(loadedCareers)
        setHistory(loadedHistory)
        setSkills(loadedSkills)
        setTargetedPlans(loadedRecs?.recommendations ?? [])
        setSelectedSkillId((prev) => prev || loadedSkills[0]?.id || '')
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

  useEffect(() => {
    if (!selectedSkillId) return
    let cancelled = false
    fetchSkillTaxonomy(selectedSkillId)
      .then((taxonomy) => {
        if (cancelled) return
        setTopics(taxonomy.topics)
        setSelectedTopicId((prevTopicId) => {
          if (prevTopicId && taxonomy.topics.some((t) => t.id === prevTopicId)) {
            return prevTopicId
          }
          return activeTab === 'TOPIC' || activeTab === 'SUBTOPIC'
            ? (taxonomy.topics[0]?.id ?? '')
            : ''
        })
        setSelectedSubtopicId((prevSubId) => {
          const targetTopic =
            taxonomy.topics.find((t) => t.id === selectedTopicId) ?? taxonomy.topics[0]
          const subtopics = targetTopic?.subtopics ?? []
          if (prevSubId && subtopics.some((st) => st.id === prevSubId)) {
            return prevSubId
          }
          return activeTab === 'SUBTOPIC' ? (subtopics[0]?.id ?? '') : ''
        })
      })
      .catch(() => {
        if (!cancelled) setTopics([])
      })
    return () => {
      cancelled = true
    }
    // Re-fetch taxonomy only when the selected skill changes.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedSkillId])

  const selectedTopic = topics.find((t) => t.id === selectedTopicId) ?? null
  const availableSubtopics = selectedTopic?.subtopics ?? []

  const previewScopeId =
    activeTab === 'SKILL'
      ? selectedSkillId
      : activeTab === 'TOPIC'
        ? selectedTopicId
        : activeTab === 'SUBTOPIC'
          ? selectedSubtopicId
          : activeTab === 'COMPREHENSIVE'
            ? null
            : undefined
  const previewKey =
    previewScopeId === undefined ||
    ((activeTab === 'SKILL' || activeTab === 'TOPIC' || activeTab === 'SUBTOPIC') && !previewScopeId)
      ? null
      : `${activeTab}:${previewScopeId ?? 'ALL'}`
  const coverage = previewKey && coverageState?.key === previewKey ? coverageState.data : null
  const coverageLoading = Boolean(previewKey && coverageState?.key !== previewKey)

  useEffect(() => {
    if (!previewKey) return
    let cancelled = false
    fetchAssessmentCoverage(activeTab, previewScopeId)
      .then((data) => {
        if (!cancelled) setCoverageState({ key: previewKey, data })
      })
      .catch(() => {
        // Keep previous state unset for this key
      })

    return () => {
      cancelled = true
    }
  }, [activeTab, previewKey, previewScopeId])

  function syncScopeUrl(
    nextScope: AssessmentScopeType,
    nextSkillId: string,
    nextTopicId: string,
    nextSubtopicId: string
  ) {
    setSearchParams(
      buildAssessmentScopeParams({
        scopeType: nextScope,
        skillId: nextSkillId,
        topicId: nextTopicId,
        subtopicId: nextSubtopicId,
      }),
      { replace: true }
    )
  }

  function handleTabChange(nextTab: AssessmentScopeType) {
    let nextTopic = selectedTopicId
    let nextSubtopic = selectedSubtopicId
    if (nextTab === 'SKILL') {
      nextTopic = ''
      nextSubtopic = ''
    } else if (nextTab === 'TOPIC') {
      nextTopic = nextTopic || topics[0]?.id || ''
      nextSubtopic = ''
    } else if (nextTab === 'SUBTOPIC') {
      nextTopic = nextTopic || topics[0]?.id || ''
      const topicObj = topics.find((t) => t.id === nextTopic) ?? topics[0]
      nextSubtopic =
        (nextSubtopic && topicObj?.subtopics.some((s) => s.id === nextSubtopic)
          ? nextSubtopic
          : topicObj?.subtopics[0]?.id) ?? ''
    }
    setActiveTab(nextTab)
    setSelectedTopicId(nextTopic)
    setSelectedSubtopicId(nextSubtopic)
    syncScopeUrl(nextTab, selectedSkillId, nextTopic, nextSubtopic)
  }

  function handleSkillChange(nextSkillId: string) {
    setSelectedSkillId(nextSkillId)
    setSelectedTopicId('')
    setSelectedSubtopicId('')
    const nextScope = isGranularScope(activeTab) ? 'SKILL' : activeTab
    setActiveTab(nextScope)
    syncScopeUrl(nextScope, nextSkillId, '', '')
  }

  function handleTopicChange(nextTopicId: string) {
    if (!nextTopicId) {
      setActiveTab('SKILL')
      setSelectedTopicId('')
      setSelectedSubtopicId('')
      syncScopeUrl('SKILL', selectedSkillId, '', '')
      return
    }
    setActiveTab('TOPIC')
    setSelectedTopicId(nextTopicId)
    setSelectedSubtopicId('')
    syncScopeUrl('TOPIC', selectedSkillId, nextTopicId, '')
  }

  function handleSubtopicChange(nextSubtopicId: string) {
    if (!nextSubtopicId) {
      setActiveTab('TOPIC')
      setSelectedSubtopicId('')
      syncScopeUrl('TOPIC', selectedSkillId, selectedTopicId, '')
      return
    }
    setActiveTab('SUBTOPIC')
    setSelectedSubtopicId(nextSubtopicId)
    syncScopeUrl('SUBTOPIC', selectedSkillId, selectedTopicId, nextSubtopicId)
  }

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

  async function handleStartScoped(scopeType: AssessmentScopeType, scopeId: string | null) {
    setErrorMessage(null)
    const key = `${scopeType}:${scopeId ?? 'ALL'}`
    setStartingId(key)
    try {
      const parsedCount = questionCount === 'ALL' ? null : Number(questionCount)
      const attempt = await startAssessment({
        scopeType,
        scopeId,
        questionCount: parsedCount,
      })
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

  async function handleStartTargeted(rec: ReassessmentPlan, idx: number) {
    setErrorMessage(null)
    setStartingId(`TARGETED:${idx}`)
    try {
      const created = await createReassessmentPlan({
        roleId: rec.roleId,
        questionCount: rec.requestedQuestionCount,
        targets: rec.targets.map((t) => ({ granularity: t.granularity, conceptId: t.conceptId })),
      })
      if (!created.planId) {
        throw new Error('Could not create reassessment plan.')
      }
      const attempt = await startReassessmentPlan(created.planId)
      navigate(`/assessments/${attempt.attemptId}`, { state: { attempt } })
    } catch (err) {
      if (err instanceof ApiError && err.code === 'PROFILE_REQUIRED') {
        navigate('/onboarding', { replace: true })
        return
      }
      setErrorMessage(err instanceof Error ? err.message : 'Could not start targeted reassessment.')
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

      {/* Assessment Tracks & Granular Scope Selector */}
      <div className="space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
          <h2 className="text-lg font-semibold text-foreground">Choose an Assessment</h2>
          <div className="flex flex-wrap gap-1.5" role="tablist" aria-label="Assessment scope">
            {(
              [
                { id: 'ROLE', label: 'Career Track' },
                { id: 'SKILL', label: 'By Skill' },
                { id: 'TOPIC', label: 'By Topic' },
                { id: 'SUBTOPIC', label: 'By Subtopic' },
                { id: 'TARGETED_REASSESSMENT', label: 'Targeted' },
                { id: 'COMPREHENSIVE', label: 'Comprehensive' },
              ] as const
            ).map((tab) => (
              <Button
                key={tab.id}
                type="button"
                role="tab"
                aria-selected={activeTab === tab.id}
                variant={activeTab === tab.id ? 'primary' : 'outline'}
                size="sm"
                onClick={() => handleTabChange(tab.id)}
              >
                {tab.label}
              </Button>
            ))}
          </div>
        </div>

        {activeTab === 'TARGETED_REASSESSMENT' && (
          <div className="space-y-4">
            {targetedPlans.length === 0 ? (
              <Card className="border-dashed">
                <CardContent className="p-6 text-sm text-muted-foreground text-center">
                  No targeted reassessment plans are available yet. Complete a Career Track or Skill
                  assessment first to generate individualized weakness and diagnostic plans.
                </CardContent>
              </Card>
            ) : (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {targetedPlans.map((rec, idx) => (
                  <Card key={`${rec.roleName ?? 'plan'}-${idx}`} className="border-primary/25 flex flex-col justify-between">
                    <CardHeader>
                      <div className="flex items-center justify-between gap-2">
                        <CardTitle className="text-base flex items-center gap-2">
                          <Target className="h-4 w-4 text-primary" />
                          {rec.roleName ?? 'Targeted Reassessment'}
                        </CardTitle>
                        <Badge variant={rec.freshnessStatus === 'READY' ? 'default' : 'secondary'}>
                          {rec.freshnessStatus.replaceAll('_', ' ')}
                        </Badge>
                      </div>
                      <CardDescription>
                        {rec.totalAllocatedQuestions} fresh non-saturated MCQ(s) allocated across{' '}
                        {rec.targets.length} prioritized target concept(s).
                      </CardDescription>
                    </CardHeader>
                    <CardContent className="space-y-3">
                      <div className="space-y-1.5 text-xs">
                        {rec.targets.map((t) => (
                          <div
                            key={`${t.granularity}-${t.conceptId}`}
                            className="flex items-center justify-between gap-2 rounded border border-border px-2.5 py-1.5"
                          >
                            <span className="font-medium text-foreground">
                              #{t.targetOrder} {t.conceptName} ({t.granularity})
                            </span>
                            <span className="text-muted-foreground">
                              {t.allocatedQuestionCount} Qs · {t.reasonCode.replaceAll('_', ' ')}
                            </span>
                          </div>
                        ))}
                      </div>
                      <Button
                        className="w-full"
                        disabled={!rec.canStart || startingId !== null}
                        onClick={() => void handleStartTargeted(rec, idx)}
                      >
                        {startingId === `TARGETED:${idx}` ? (
                          <Loader2 className="h-4 w-4 animate-spin" />
                        ) : (
                          <Play className="h-4 w-4" />
                        )}
                        Start Targeted Reassessment
                      </Button>
                    </CardContent>
                  </Card>
                ))}
              </div>
            )}
          </div>
        )}

        {(activeTab === 'SKILL' ||
          activeTab === 'TOPIC' ||
          activeTab === 'SUBTOPIC' ||
          activeTab === 'COMPREHENSIVE') && (
          <Card className="border-primary/25">
            <CardHeader>
              <CardTitle className="flex items-center gap-2 text-base">
                {activeTab === 'SKILL' && <Target className="h-4 w-4 text-primary" />}
                {(activeTab === 'TOPIC' || activeTab === 'SUBTOPIC') && (
                  <BookOpen className="h-4 w-4 text-primary" />
                )}
                {activeTab === 'COMPREHENSIVE' && <Layers className="h-4 w-4 text-primary" />}
                {formatScopeTypeLabel(activeTab)} Assessment
              </CardTitle>
              <CardDescription>
                {activeTab === 'SKILL' &&
                  'Practice or measure a single technical skill across its topics and difficulty levels.'}
                {activeTab === 'TOPIC' &&
                  'Drill into one topic without overwriting your broad skill competency in Career Match.'}
                {activeTab === 'SUBTOPIC' &&
                  'Target a specific subtopic without overwriting your broad skill competency in Career Match.'}
                {activeTab === 'COMPREHENSIVE' &&
                  'Balanced baseline across all 10 technical skills and 40 topics.'}
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
                {isGranularScope(activeTab) && (
                  <>
                    <label className="space-y-1 text-xs font-medium text-foreground">
                      <span>Skill</span>
                      <select
                        aria-label="Select skill"
                        value={selectedSkillId}
                        onChange={(e) => handleSkillChange(e.target.value)}
                        className="w-full rounded-md border border-border bg-background px-3 py-2 text-sm text-foreground"
                      >
                        {skills.map((s) => (
                          <option key={s.id} value={s.id}>
                            {s.name}
                          </option>
                        ))}
                      </select>
                    </label>

                    <label className="space-y-1 text-xs font-medium text-foreground">
                      <span>Topic</span>
                      <select
                        aria-label="Select topic"
                        value={selectedTopicId}
                        onChange={(e) => handleTopicChange(e.target.value)}
                        className="w-full rounded-md border border-border bg-background px-3 py-2 text-sm text-foreground"
                      >
                        <option value="">All topics (entire skill)</option>
                        {topics.map((t) => (
                          <option key={t.id} value={t.id}>
                            {t.name}
                          </option>
                        ))}
                      </select>
                    </label>

                    <label className="space-y-1 text-xs font-medium text-foreground">
                      <span>Subtopic</span>
                      <select
                        aria-label="Select subtopic"
                        value={selectedSubtopicId}
                        disabled={!selectedTopicId || availableSubtopics.length === 0}
                        onChange={(e) => handleSubtopicChange(e.target.value)}
                        className="w-full rounded-md border border-border bg-background px-3 py-2 text-sm text-foreground disabled:cursor-not-allowed disabled:opacity-60"
                      >
                        <option value="">
                          {selectedTopicId
                            ? 'All subtopics (entire topic)'
                            : 'Select a topic first'}
                        </option>
                        {availableSubtopics.map((st) => (
                          <option key={st.id} value={st.id}>
                            {st.name} ({st.questionCount} MCQs)
                          </option>
                        ))}
                      </select>
                    </label>
                  </>
                )}

                <label className="space-y-1 text-xs font-medium text-foreground">
                  <span>Question Count</span>
                  <select
                    aria-label="Select question count"
                    value={questionCount}
                    onChange={(e) => setQuestionCount(e.target.value)}
                    className="w-full rounded-md border border-border bg-background px-3 py-2 text-sm text-foreground"
                  >
                    <option value="5">5 questions (Quick)</option>
                    <option value="10">10 questions (Standard)</option>
                    <option value="15">15 questions (Deep)</option>
                    <option value="20">20 questions (Extended)</option>
                    <option value="ALL">All available</option>
                  </select>
                </label>
              </div>

              {coverageLoading ? (
                <div className="flex items-center gap-2 text-xs text-muted-foreground">
                  <Loader2 className="h-3.5 w-3.5 animate-spin" />
                  Checking curated question bank coverage...
                </div>
              ) : coverage ? (
                <div className="rounded-lg border border-border bg-muted/30 p-3.5 space-y-2 text-xs">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="font-medium text-foreground">
                      {coverage.scopeName} — {coverage.availableQuestions} curated MCQs available
                    </span>
                    <div className="flex flex-wrap gap-1.5">
                      <Badge variant="outline">Easy: {coverage.easyCount}</Badge>
                      <Badge variant="outline">Medium: {coverage.mediumCount}</Badge>
                      <Badge variant="outline">Hard: {coverage.hardCount}</Badge>
                      <Badge variant="secondary">
                        Topics: {coverage.coveredTopics}/{coverage.totalTopics}
                      </Badge>
                    </div>
                  </div>
                  <p className="text-muted-foreground">
                    Minimum recommended for MEASURED evidence: {coverage.minimumRecommendedForMeasured}{' '}
                    questions.{' '}
                    {activeTab === 'TOPIC' || activeTab === 'SUBTOPIC'
                      ? 'Topic and subtopic quizzes record granular scores only and never overwrite broad skill competency.'
                      : 'Skill-level assessments update Career Match only when coverage and difficulty thresholds are met.'}
                    {!coverage.canStart &&
                      ' No published questions are currently available for this selection.'}
                  </p>
                </div>
              ) : null}

              <Button
                className="w-full sm:w-auto"
                disabled={
                  startingId !== null ||
                  coverageLoading ||
                  (coverage !== null && !coverage.canStart) ||
                  (activeTab === 'SKILL' && !selectedSkillId) ||
                  (activeTab === 'TOPIC' && !selectedTopicId) ||
                  (activeTab === 'SUBTOPIC' && !selectedSubtopicId)
                }
                onClick={() =>
                  void handleStartScoped(
                    activeTab,
                    activeTab === 'SKILL'
                      ? selectedSkillId
                      : activeTab === 'TOPIC'
                        ? selectedTopicId
                        : activeTab === 'SUBTOPIC'
                          ? selectedSubtopicId
                          : null
                  )
                }
              >
                {startingId?.startsWith(`${activeTab}:`) ? (
                  <Loader2 className="h-4 w-4 animate-spin" />
                ) : (
                  <Play className="h-4 w-4" />
                )}
                Start {formatScopeTypeLabel(activeTab)} Assessment
              </Button>
            </CardContent>
          </Card>
        )}

        {activeTab === 'ROLE' && (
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
                  <Badge>All 10 Skills · 160 Bank</Badge>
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
        )}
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
                      <span className="font-medium text-sm text-foreground">
                        {item.scopeLabel ?? item.roleName}
                      </span>
                      {item.scopeType && (
                        <Badge variant="outline">{formatScopeTypeLabel(item.scopeType)}</Badge>
                      )}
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


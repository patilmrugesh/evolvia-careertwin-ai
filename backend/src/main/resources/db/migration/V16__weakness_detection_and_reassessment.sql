-- V16: Individual weakness diagnostics, targeted reassessment plans, and draft provenance support

CREATE TABLE reassessment_plans (
    id                       UUID PRIMARY KEY,
    user_id                  UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id                  UUID        REFERENCES career_roles(id) ON DELETE SET NULL,
    status                   VARCHAR(20) NOT NULL,
    algorithm_version        VARCHAR(64) NOT NULL,
    freshness_status         VARCHAR(32) NOT NULL,
    freshness_summary        JSONB       NOT NULL DEFAULT '{}'::jsonb,
    requested_question_count INTEGER     NOT NULL,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    started_at               TIMESTAMPTZ,
    completed_at             TIMESTAMPTZ,
    CONSTRAINT chk_reassessment_plans_status CHECK (status IN ('PROPOSED', 'STARTED', 'COMPLETED', 'EXPIRED')),
    CONSTRAINT chk_reassessment_plans_freshness CHECK (freshness_status IN ('READY', 'LIMITED_FRESH_QUESTIONS', 'BLOCKED_NO_FRESH_QUESTIONS')),
    CONSTRAINT chk_reassessment_plans_qcount CHECK (requested_question_count BETWEEN 1 AND 15)
);

CREATE INDEX idx_reassessment_plans_user_created
    ON reassessment_plans (user_id, created_at DESC);

CREATE TABLE reassessment_plan_targets (
    id                       UUID          PRIMARY KEY,
    plan_id                  UUID          NOT NULL REFERENCES reassessment_plans(id) ON DELETE CASCADE,
    granularity              VARCHAR(20)   NOT NULL,
    skill_id                 UUID          REFERENCES skills(id) ON DELETE RESTRICT,
    topic_id                 UUID          REFERENCES skill_topics(id) ON DELETE RESTRICT,
    subtopic_id              UUID          REFERENCES skill_subtopics(id) ON DELETE RESTRICT,
    target_order             INTEGER       NOT NULL,
    priority_score           NUMERIC(8,2)  NOT NULL DEFAULT 0,
    reason_code              VARCHAR(64)   NOT NULL,
    reason_params            JSONB         NOT NULL DEFAULT '{}'::jsonb,
    allocated_question_count INTEGER       NOT NULL,
    before_proficiency       NUMERIC(5,2),
    before_evidence_status   VARCHAR(30),
    after_proficiency        NUMERIC(5,2),
    after_evidence_status    VARCHAR(30),
    CONSTRAINT chk_reassessment_target_granularity CHECK (granularity IN ('SKILL', 'TOPIC', 'SUBTOPIC')),
    CONSTRAINT chk_reassessment_target_order CHECK (target_order >= 1),
    CONSTRAINT chk_reassessment_target_alloc CHECK (allocated_question_count >= 0),
    CONSTRAINT chk_reassessment_target_concept_xor CHECK (
        (granularity = 'SKILL'    AND skill_id IS NOT NULL AND topic_id IS NULL     AND subtopic_id IS NULL) OR
        (granularity = 'TOPIC'    AND skill_id IS NULL     AND topic_id IS NOT NULL AND subtopic_id IS NULL) OR
        (granularity = 'SUBTOPIC' AND skill_id IS NULL     AND topic_id IS NULL     AND subtopic_id IS NOT NULL)
    )
);

CREATE UNIQUE INDEX uq_reassessment_target_plan_order
    ON reassessment_plan_targets (plan_id, target_order);

CREATE UNIQUE INDEX uq_reassessment_target_plan_skill
    ON reassessment_plan_targets (plan_id, skill_id)
    WHERE granularity = 'SKILL';

CREATE UNIQUE INDEX uq_reassessment_target_plan_topic
    ON reassessment_plan_targets (plan_id, topic_id)
    WHERE granularity = 'TOPIC';

CREATE UNIQUE INDEX uq_reassessment_target_plan_subtopic
    ON reassessment_plan_targets (plan_id, subtopic_id)
    WHERE granularity = 'SUBTOPIC';

ALTER TABLE assessment_attempts
    ALTER COLUMN scope_type TYPE VARCHAR(32),
    ADD COLUMN reassessment_plan_id UUID REFERENCES reassessment_plans(id) ON DELETE RESTRICT;

ALTER TABLE assessment_attempts
    DROP CONSTRAINT chk_assessment_attempts_scope_type,
    DROP CONSTRAINT chk_assessment_attempts_scope_xor;

ALTER TABLE assessment_attempts
    ADD CONSTRAINT chk_assessment_attempts_scope_type CHECK (
        scope_type IN ('COMPREHENSIVE', 'ROLE', 'SKILL', 'TOPIC', 'SUBTOPIC', 'TARGETED_REASSESSMENT')
    ),
    ADD CONSTRAINT chk_assessment_attempts_scope_xor CHECK (
        (scope_type = 'COMPREHENSIVE'         AND role_id IS NULL     AND target_skill_id IS NULL     AND target_topic_id IS NULL     AND target_subtopic_id IS NULL     AND reassessment_plan_id IS NULL) OR
        (scope_type = 'ROLE'                  AND role_id IS NOT NULL AND target_skill_id IS NULL     AND target_topic_id IS NULL     AND target_subtopic_id IS NULL     AND reassessment_plan_id IS NULL) OR
        (scope_type = 'SKILL'                 AND role_id IS NULL     AND target_skill_id IS NOT NULL AND target_topic_id IS NULL     AND target_subtopic_id IS NULL     AND reassessment_plan_id IS NULL) OR
        (scope_type = 'TOPIC'                 AND role_id IS NULL     AND target_skill_id IS NULL     AND target_topic_id IS NOT NULL AND target_subtopic_id IS NULL     AND reassessment_plan_id IS NULL) OR
        (scope_type = 'SUBTOPIC'              AND role_id IS NULL     AND target_skill_id IS NULL     AND target_topic_id IS NULL     AND target_subtopic_id IS NOT NULL AND reassessment_plan_id IS NULL) OR
        (scope_type = 'TARGETED_REASSESSMENT' AND role_id IS NULL     AND target_skill_id IS NULL     AND target_topic_id IS NULL     AND target_subtopic_id IS NULL     AND reassessment_plan_id IS NOT NULL)
    );

CREATE UNIQUE INDEX uq_assessment_attempts_reassessment_plan
    ON assessment_attempts (reassessment_plan_id)
    WHERE reassessment_plan_id IS NOT NULL;

ALTER TABLE questions
    DROP CONSTRAINT chk_questions_provenance,
    ADD CONSTRAINT chk_questions_provenance CHECK (
        provenance IN ('CURATED', 'AI_GENERATED_REVIEWED', 'AI_GENERATED_DRAFT')
    );

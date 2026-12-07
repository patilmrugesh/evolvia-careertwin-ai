-- ──────────────────────────────────────────────────────────────
--  V13__longitudinal_competency_schema.sql
--  Milestone: V1.3 – Individual Mastery Tracking
--
--  Design guarantees:
--  - Additive only; all V1.0-V1.2 attempts, answers, and scores remain intact.
--  - Authoritative FK + strict XOR CHECK on concept granularity (no polymorphic UUIDs).
--  - Idempotent per-attempt ingestion tracked via competency_processing_log.
--  - Bounded per-submission audit deltas in student_competency_events.
-- ──────────────────────────────────────────────────────────────

CREATE TABLE student_competency_profiles (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    granularity VARCHAR(20) NOT NULL,
    skill_id UUID NULL REFERENCES skills(id) ON DELETE RESTRICT,
    topic_id UUID NULL REFERENCES skill_topics(id) ON DELETE RESTRICT,
    subtopic_id UUID NULL REFERENCES skill_subtopics(id) ON DELETE RESTRICT,
    proficiency_score NUMERIC(5,2) NULL,
    evidence_status VARCHAR(30) NOT NULL,
    proficiency_band VARCHAR(30) NOT NULL,
    trend VARCHAR(30) NOT NULL,
    consistency_score NUMERIC(4,2) NULL,
    distinct_question_groups INTEGER NOT NULL DEFAULT 0,
    effective_question_count NUMERIC(7,2) NOT NULL DEFAULT 0.00,
    correct_count INTEGER NOT NULL DEFAULT 0,
    total_answers INTEGER NOT NULL DEFAULT 0,
    contributing_attempts INTEGER NOT NULL DEFAULT 0,
    easy_count INTEGER NOT NULL DEFAULT 0,
    medium_count INTEGER NOT NULL DEFAULT 0,
    hard_count INTEGER NOT NULL DEFAULT 0,
    covered_topics INTEGER NOT NULL DEFAULT 0,
    total_topics INTEGER NOT NULL DEFAULT 0,
    first_assessed_at TIMESTAMPTZ NULL,
    last_assessed_at TIMESTAMPTZ NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    algorithm_version VARCHAR(40) NOT NULL DEFAULT 'EVOLVIA_LONGITUDINAL_V1',

    CONSTRAINT chk_competency_profile_granularity CHECK (
        granularity IN ('SKILL', 'TOPIC', 'SUBTOPIC')
    ),
    CONSTRAINT chk_competency_profile_concept_xor CHECK (
        (granularity = 'SKILL' AND skill_id IS NOT NULL AND topic_id IS NULL AND subtopic_id IS NULL) OR
        (granularity = 'TOPIC' AND skill_id IS NULL AND topic_id IS NOT NULL AND subtopic_id IS NULL) OR
        (granularity = 'SUBTOPIC' AND skill_id IS NULL AND topic_id IS NULL AND subtopic_id IS NOT NULL)
    ),
    CONSTRAINT chk_competency_profile_evidence_status CHECK (
        evidence_status IN ('UNKNOWN', 'INSUFFICIENT_EVIDENCE', 'MEASURED')
    ),
    CONSTRAINT chk_competency_profile_band CHECK (
        proficiency_band IN ('UNVERIFIED', 'FOUNDATIONAL', 'DEVELOPING', 'PROFICIENT', 'STRONG_KNOWLEDGE')
    ),
    CONSTRAINT chk_competency_profile_trend CHECK (
        trend IN ('INSUFFICIENT_HISTORY', 'IMPROVING', 'STABLE', 'DECLINING')
    )
);

CREATE UNIQUE INDEX uq_competency_profile_user_skill
    ON student_competency_profiles (user_id, skill_id)
    WHERE granularity = 'SKILL';

CREATE UNIQUE INDEX uq_competency_profile_user_topic
    ON student_competency_profiles (user_id, topic_id)
    WHERE granularity = 'TOPIC';

CREATE UNIQUE INDEX uq_competency_profile_user_subtopic
    ON student_competency_profiles (user_id, subtopic_id)
    WHERE granularity = 'SUBTOPIC';

CREATE INDEX idx_competency_profiles_user_granularity
    ON student_competency_profiles (user_id, granularity);

CREATE TABLE student_competency_events (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL REFERENCES student_competency_profiles(id) ON DELETE CASCADE,
    attempt_id UUID NOT NULL REFERENCES assessment_attempts(id) ON DELETE CASCADE,
    prior_proficiency NUMERIC(5,2) NULL,
    new_proficiency NUMERIC(5,2) NULL,
    prior_evidence_status VARCHAR(30) NOT NULL,
    new_evidence_status VARCHAR(30) NOT NULL,
    trend VARCHAR(30) NOT NULL,
    explanation_code VARCHAR(60) NOT NULL,
    explanation_params JSONB NOT NULL DEFAULT '{}'::jsonb,
    algorithm_version VARCHAR(40) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT uq_competency_event_attempt_profile UNIQUE (attempt_id, profile_id),
    CONSTRAINT chk_competency_event_prior_status CHECK (
        prior_evidence_status IN ('UNKNOWN', 'INSUFFICIENT_EVIDENCE', 'MEASURED')
    ),
    CONSTRAINT chk_competency_event_new_status CHECK (
        new_evidence_status IN ('UNKNOWN', 'INSUFFICIENT_EVIDENCE', 'MEASURED')
    ),
    CONSTRAINT chk_competency_event_trend CHECK (
        trend IN ('INSUFFICIENT_HISTORY', 'IMPROVING', 'STABLE', 'DECLINING')
    )
);

CREATE INDEX idx_competency_events_profile_created
    ON student_competency_events (profile_id, created_at DESC);

CREATE TABLE competency_processing_log (
    attempt_id UUID PRIMARY KEY REFERENCES assessment_attempts(id) ON DELETE CASCADE,
    algorithm_version VARCHAR(40) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

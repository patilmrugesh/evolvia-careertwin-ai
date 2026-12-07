-- ──────────────────────────────────────────────────────────────
--  V14__competency_versioning_and_backfill_hardening.sql
--  Milestone: V1.3 – Engineering Hardening
--
--  Fixes:
--  1. Algorithm-version-aware processing log PK: (attempt_id, algorithm_version).
--  2. Algorithm-version-aware uniqueness on student_competency_profiles
--     and student_competency_events + active-version flag for safe rebuilds.
--  3. Auditable question invalidation registry (question_invalidations)
--     preserving historical question & attempt immutability.
-- ──────────────────────────────────────────────────────────────

-- 1. Version-aware competency_processing_log PK
ALTER TABLE competency_processing_log
    DROP CONSTRAINT competency_processing_log_pkey,
    ADD CONSTRAINT competency_processing_log_pkey PRIMARY KEY (attempt_id, algorithm_version);

-- 2. Version-aware uniqueness + active flag on student_competency_profiles
DROP INDEX IF EXISTS uq_competency_profile_user_skill;
DROP INDEX IF EXISTS uq_competency_profile_user_topic;
DROP INDEX IF EXISTS uq_competency_profile_user_subtopic;

ALTER TABLE student_competency_profiles
    ADD COLUMN is_active BOOLEAN NOT NULL DEFAULT TRUE;

CREATE UNIQUE INDEX uq_competency_profile_user_skill_ver
    ON student_competency_profiles (user_id, algorithm_version, skill_id)
    WHERE granularity = 'SKILL';

CREATE UNIQUE INDEX uq_competency_profile_user_topic_ver
    ON student_competency_profiles (user_id, algorithm_version, topic_id)
    WHERE granularity = 'TOPIC';

CREATE UNIQUE INDEX uq_competency_profile_user_subtopic_ver
    ON student_competency_profiles (user_id, algorithm_version, subtopic_id)
    WHERE granularity = 'SUBTOPIC';

CREATE INDEX idx_competency_profiles_user_active_ver
    ON student_competency_profiles (user_id, algorithm_version, is_active, granularity);

-- 3. Version-aware uniqueness on student_competency_events
ALTER TABLE student_competency_events
    DROP CONSTRAINT uq_competency_event_attempt_profile,
    ADD CONSTRAINT uq_competency_event_attempt_profile_ver UNIQUE (attempt_id, profile_id, algorithm_version);

-- 4. Auditable question invalidation registry (excludes invalid evidence without mutating historical rows)
CREATE TABLE question_invalidations (
    question_id UUID PRIMARY KEY REFERENCES questions(id) ON DELETE RESTRICT,
    reason TEXT NOT NULL,
    invalidated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 5. Index supporting bounded chronological answer scans per user
CREATE INDEX idx_assessment_attempts_user_started_id
    ON assessment_attempts (user_id, started_at ASC, id ASC);

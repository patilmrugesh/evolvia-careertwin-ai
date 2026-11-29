-- ──────────────────────────────────────────────────────────────
--  V4__roadmap_schema.sql
--  Milestone: V0.5 – Personalized Learning Roadmap & Dashboard
--
--  Creates:
--  - learning_resources (curated catalogue across all 10 skills)
--  - roadmaps (at most one ACTIVE roadmap per user + role)
--  - roadmap_items (personalized tasks, provenance, lifecycle)
--  - roadmap_revisions (historical roadmap archival on regeneration)
-- ──────────────────────────────────────────────────────────────

CREATE TABLE learning_resources (
    id                UUID         PRIMARY KEY,
    skill_id          UUID         NOT NULL,
    title             VARCHAR(300) NOT NULL,
    learning_objective TEXT        NOT NULL,
    topic_identifier  VARCHAR(100) NOT NULL,
    difficulty        VARCHAR(20)  NOT NULL,
    resource_type     VARCHAR(50)  NOT NULL,
    provider          VARCHAR(200) NOT NULL,
    url               TEXT         NOT NULL,
    estimated_minutes INTEGER      NOT NULL,
    prerequisite_note TEXT         NULL,
    active            BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_learning_resources_skill
        FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE RESTRICT,
    CONSTRAINT chk_learning_resources_difficulty
        CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    CONSTRAINT chk_learning_resources_type
        CHECK (resource_type IN ('DOCUMENTATION', 'VIDEO', 'TUTORIAL', 'INTERACTIVE', 'EXERCISE', 'ARTICLE')),
    CONSTRAINT chk_learning_resources_minutes
        CHECK (estimated_minutes > 0)
);

CREATE INDEX idx_learning_resources_skill_active ON learning_resources (skill_id, active);

CREATE TABLE roadmaps (
    id                   UUID        PRIMARY KEY,
    user_id              UUID        NOT NULL,
    role_id              UUID        NOT NULL,
    status               VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    generation_basis     VARCHAR(30) NOT NULL,
    total_tasks          INTEGER     NOT NULL DEFAULT 0,
    completed_tasks      INTEGER     NOT NULL DEFAULT 0,
    weekly_hours         INTEGER     NOT NULL DEFAULT 10,
    preferred_format     VARCHAR(50) NULL,
    generated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    evidence_snapshot_at TIMESTAMPTZ NULL,

    CONSTRAINT fk_roadmaps_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_roadmaps_role
        FOREIGN KEY (role_id) REFERENCES career_roles (id) ON DELETE RESTRICT,
    CONSTRAINT chk_roadmaps_status
        CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    CONSTRAINT chk_roadmaps_basis
        CHECK (generation_basis IN ('INITIAL', 'REGENERATION')),
    CONSTRAINT chk_roadmaps_weekly_hours
        CHECK (weekly_hours BETWEEN 1 AND 80)
);

-- Enforce at most one ACTIVE roadmap per (student, career role)
CREATE UNIQUE INDEX uq_roadmaps_user_role_active
    ON roadmaps (user_id, role_id)
    WHERE status = 'ACTIVE';

CREATE INDEX idx_roadmaps_user_generated ON roadmaps (user_id, generated_at DESC);
CREATE INDEX idx_roadmaps_role ON roadmaps (role_id);

CREATE TABLE roadmap_items (
    id                UUID          PRIMARY KEY,
    roadmap_id        UUID          NOT NULL,
    skill_id          UUID          NOT NULL,
    position          INTEGER       NOT NULL,
    task_type         VARCHAR(30)   NOT NULL,
    title             VARCHAR(300)  NOT NULL,
    objective         TEXT          NOT NULL,
    status            VARCHAR(30)   NOT NULL DEFAULT 'NOT_STARTED',
    resource_id       UUID          NULL,
    estimated_minutes INTEGER       NOT NULL DEFAULT 30,
    week_number       INTEGER       NOT NULL DEFAULT 1,
    evidence_status   VARCHAR(20)   NOT NULL,
    measured_score    NUMERIC(5, 2) NULL,
    required_level    NUMERIC(5, 2) NOT NULL,
    gap               NUMERIC(5, 2) NULL,
    priority          NUMERIC(8, 2) NULL,
    source_attempt_id UUID          NULL,
    completed_at      TIMESTAMPTZ   NULL,
    notes             TEXT          NULL,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_roadmap_items_roadmap
        FOREIGN KEY (roadmap_id) REFERENCES roadmaps (id) ON DELETE CASCADE,
    CONSTRAINT fk_roadmap_items_skill
        FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE RESTRICT,
    CONSTRAINT fk_roadmap_items_resource
        FOREIGN KEY (resource_id) REFERENCES learning_resources (id) ON DELETE SET NULL,
    CONSTRAINT fk_roadmap_items_attempt
        FOREIGN KEY (source_attempt_id) REFERENCES assessment_attempts (id) ON DELETE SET NULL,
    CONSTRAINT uq_roadmap_items_position
        UNIQUE (roadmap_id, position),
    CONSTRAINT chk_roadmap_items_position
        CHECK (position > 0),
    CONSTRAINT chk_roadmap_items_task_type
        CHECK (task_type IN ('ASSESS_FIRST', 'LEARN', 'PRACTICE', 'MAINTAIN', 'REASSESS')),
    CONSTRAINT chk_roadmap_items_status
        CHECK (status IN ('NOT_STARTED', 'IN_PROGRESS', 'READY_FOR_REASSESSMENT', 'NEEDS_FURTHER_LEARNING', 'REQUIREMENT_MET')),
    CONSTRAINT chk_roadmap_items_minutes
        CHECK (estimated_minutes > 0),
    CONSTRAINT chk_roadmap_items_week
        CHECK (week_number > 0),
    CONSTRAINT chk_roadmap_items_evidence
        CHECK (evidence_status IN ('UNKNOWN', 'MEASURED'))
);

CREATE INDEX idx_roadmap_items_roadmap ON roadmap_items (roadmap_id, position);
CREATE INDEX idx_roadmap_items_skill ON roadmap_items (skill_id);

CREATE TABLE roadmap_revisions (
    id                       UUID         PRIMARY KEY,
    original_roadmap_id      UUID         NOT NULL,
    superseded_by_roadmap_id UUID         NULL,
    archived_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    archived_reason          VARCHAR(100) NOT NULL,
    completed_tasks          INTEGER      NOT NULL DEFAULT 0,
    total_tasks              INTEGER      NOT NULL DEFAULT 0,

    CONSTRAINT fk_roadmap_revisions_original
        FOREIGN KEY (original_roadmap_id) REFERENCES roadmaps (id) ON DELETE CASCADE,
    CONSTRAINT fk_roadmap_revisions_superseded
        FOREIGN KEY (superseded_by_roadmap_id) REFERENCES roadmaps (id) ON DELETE SET NULL
);

CREATE INDEX idx_roadmap_revisions_original ON roadmap_revisions (original_roadmap_id);


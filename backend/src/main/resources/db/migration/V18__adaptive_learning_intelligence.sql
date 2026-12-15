-- V18: Adaptive Learning Intelligence & Dynamic Resource Discovery (Evolvia V1.5)
-- Strictly additive migration; preserves all V1.4 data and LATEST_ELIGIBLE Career Match parity.

CREATE TABLE discovered_resources (
    id UUID PRIMARY KEY,
    canonical_url_hash VARCHAR(64) NOT NULL UNIQUE,
    canonical_url TEXT NOT NULL,
    provider_code VARCHAR(32) NOT NULL,
    external_id VARCHAR(200),
    title VARCHAR(300) NOT NULL,
    summary TEXT,
    resource_type VARCHAR(40) NOT NULL,
    difficulty VARCHAR(20),
    estimated_minutes INTEGER,
    metadata_verified BOOLEAN NOT NULL DEFAULT FALSE,
    attribution_text VARCHAR(300) NOT NULL,
    license_name VARCHAR(120),
    etag VARCHAR(200),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    fetched_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_dr_provider CHECK (provider_code IN ('CURATED', 'MDN', 'YOUTUBE', 'STACKEXCHANGE', 'GITHUB')),
    CONSTRAINT chk_dr_type CHECK (resource_type IN ('DOCUMENTATION', 'VIDEO', 'INTERACTIVE', 'EXERCISE', 'TUTORIAL', 'Q_AND_A', 'PROJECT_REPO'))
);

CREATE INDEX idx_dr_provider_expires ON discovered_resources (provider_code, expires_at) WHERE active = true;

CREATE TABLE discovered_resource_concepts (
    id UUID PRIMARY KEY,
    discovered_resource_id UUID NOT NULL REFERENCES discovered_resources(id) ON DELETE CASCADE,
    granularity VARCHAR(20) NOT NULL CHECK (granularity IN ('SKILL', 'TOPIC', 'SUBTOPIC')),
    skill_id UUID REFERENCES skills(id) ON DELETE CASCADE,
    topic_id UUID REFERENCES skill_topics(id) ON DELETE CASCADE,
    subtopic_id UUID REFERENCES skill_subtopics(id) ON DELETE CASCADE,
    relevance_score NUMERIC(5,2) NOT NULL,
    CONSTRAINT chk_drc_concept_xor CHECK (
        (granularity = 'SKILL' AND skill_id IS NOT NULL AND topic_id IS NULL AND subtopic_id IS NULL)
        OR (granularity = 'TOPIC' AND topic_id IS NOT NULL AND skill_id IS NULL AND subtopic_id IS NULL)
        OR (granularity = 'SUBTOPIC' AND subtopic_id IS NOT NULL AND skill_id IS NULL AND topic_id IS NULL)
    )
);

CREATE UNIQUE INDEX uq_drc_skill ON discovered_resource_concepts (discovered_resource_id, skill_id) WHERE granularity = 'SKILL';
CREATE UNIQUE INDEX uq_drc_topic ON discovered_resource_concepts (discovered_resource_id, topic_id) WHERE granularity = 'TOPIC';
CREATE UNIQUE INDEX uq_drc_subtopic ON discovered_resource_concepts (discovered_resource_id, subtopic_id) WHERE granularity = 'SUBTOPIC';

CREATE TABLE adaptive_strategy_history (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID REFERENCES career_roles(id) ON DELETE SET NULL,
    granularity VARCHAR(20) NOT NULL CHECK (granularity IN ('SKILL', 'TOPIC', 'SUBTOPIC')),
    skill_id UUID REFERENCES skills(id) ON DELETE CASCADE,
    topic_id UUID REFERENCES skill_topics(id) ON DELETE CASCADE,
    subtopic_id UUID REFERENCES skill_subtopics(id) ON DELETE CASCADE,
    algorithm_version VARCHAR(40) NOT NULL,
    selected_strategy VARCHAR(40) NOT NULL,
    previous_strategy VARCHAR(40),
    adaptation_reason_code VARCHAR(64) NOT NULL,
    reason_params JSONB NOT NULL DEFAULT '{}'::jsonb,
    cycle_number INTEGER NOT NULL DEFAULT 1,
    source_reassessment_plan_id UUID REFERENCES reassessment_plans(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_ash_concept_xor CHECK (
        (granularity = 'SKILL' AND skill_id IS NOT NULL AND topic_id IS NULL AND subtopic_id IS NULL)
        OR (granularity = 'TOPIC' AND topic_id IS NOT NULL AND skill_id IS NULL AND subtopic_id IS NULL)
        OR (granularity = 'SUBTOPIC' AND subtopic_id IS NOT NULL AND skill_id IS NULL AND topic_id IS NULL)
    )
);

CREATE INDEX idx_ash_user_created ON adaptive_strategy_history (user_id, created_at DESC);
CREATE UNIQUE INDEX uq_ash_reassessment_plan
    ON adaptive_strategy_history (user_id, source_reassessment_plan_id, granularity, COALESCE(skill_id, topic_id, subtopic_id))
    WHERE source_reassessment_plan_id IS NOT NULL;

CREATE TABLE learning_sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID REFERENCES career_roles(id) ON DELETE SET NULL,
    granularity VARCHAR(20) NOT NULL CHECK (granularity IN ('SKILL', 'TOPIC', 'SUBTOPIC')),
    skill_id UUID REFERENCES skills(id) ON DELETE CASCADE,
    topic_id UUID REFERENCES skill_topics(id) ON DELETE CASCADE,
    subtopic_id UUID REFERENCES skill_subtopics(id) ON DELETE CASCADE,
    client_request_id VARCHAR(64),
    selected_strategy VARCHAR(40) NOT NULL,
    strategy_algorithm_version VARCHAR(40) NOT NULL,
    strategy_explanation TEXT NOT NULL,
    learning_objective TEXT NOT NULL,
    curated_resource_id UUID REFERENCES learning_resources(id) ON DELETE SET NULL,
    discovered_resource_id UUID REFERENCES discovered_resources(id) ON DELETE SET NULL,
    resource_title_snapshot VARCHAR(300),
    resource_url_snapshot TEXT,
    resource_provider_snapshot VARCHAR(100),
    available_minutes INTEGER NOT NULL DEFAULT 30,
    reported_minutes INTEGER,
    practice_notes TEXT,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'COMPLETED', 'SKIPPED')),
    linked_reassessment_plan_id UUID REFERENCES reassessment_plans(id) ON DELETE SET NULL,
    before_proficiency NUMERIC(5,2),
    before_evidence_status VARCHAR(30),
    after_proficiency NUMERIC(5,2),
    after_evidence_status VARCHAR(30),
    next_action_code VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    CONSTRAINT chk_ls_concept_xor CHECK (
        (granularity = 'SKILL' AND skill_id IS NOT NULL AND topic_id IS NULL AND subtopic_id IS NULL)
        OR (granularity = 'TOPIC' AND topic_id IS NOT NULL AND skill_id IS NULL AND subtopic_id IS NULL)
        OR (granularity = 'SUBTOPIC' AND subtopic_id IS NOT NULL AND skill_id IS NULL AND topic_id IS NULL)
    ),
    CONSTRAINT chk_ls_resource_xor CHECK (
        curated_resource_id IS NULL OR discovered_resource_id IS NULL
    )
);

CREATE INDEX idx_ls_user_created ON learning_sessions (user_id, created_at DESC);
CREATE UNIQUE INDEX uq_ls_user_client_req
    ON learning_sessions (user_id, client_request_id)
    WHERE client_request_id IS NOT NULL;

CREATE TABLE resource_feedback (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    granularity VARCHAR(20) NOT NULL CHECK (granularity IN ('SKILL', 'TOPIC', 'SUBTOPIC')),
    skill_id UUID REFERENCES skills(id) ON DELETE CASCADE,
    topic_id UUID REFERENCES skill_topics(id) ON DELETE CASCADE,
    subtopic_id UUID REFERENCES skill_subtopics(id) ON DELETE CASCADE,
    curated_resource_id UUID REFERENCES learning_resources(id) ON DELETE CASCADE,
    discovered_resource_id UUID REFERENCES discovered_resources(id) ON DELETE CASCADE,
    rating VARCHAR(20) NOT NULL CHECK (rating IN ('HELPFUL', 'NOT_HELPFUL', 'TOO_EASY', 'TOO_HARD')),
    comment VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_rf_concept_xor CHECK (
        (granularity = 'SKILL' AND skill_id IS NOT NULL AND topic_id IS NULL AND subtopic_id IS NULL)
        OR (granularity = 'TOPIC' AND topic_id IS NOT NULL AND skill_id IS NULL AND subtopic_id IS NULL)
        OR (granularity = 'SUBTOPIC' AND subtopic_id IS NOT NULL AND skill_id IS NULL AND topic_id IS NULL)
    ),
    CONSTRAINT chk_rf_resource_xor CHECK (
        (curated_resource_id IS NOT NULL AND discovered_resource_id IS NULL)
        OR (curated_resource_id IS NULL AND discovered_resource_id IS NOT NULL)
    )
);

CREATE INDEX idx_rf_user_active ON resource_feedback (user_id, active, updated_at DESC);

CREATE TABLE provider_quota_usage (
    provider_code VARCHAR(32) NOT NULL,
    window_date DATE NOT NULL,
    units_used INTEGER NOT NULL DEFAULT 0,
    daily_limit INTEGER NOT NULL,
    backoff_until TIMESTAMPTZ,
    PRIMARY KEY (provider_code, window_date)
);

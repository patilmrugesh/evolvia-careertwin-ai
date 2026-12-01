-- ──────────────────────────────────────────────────────────────
--  V7__taxonomy_schema.sql
--  Milestone: V1.1 – Scalable Skill, Topic, Subtopic & Prerequisite Taxonomy
--
--  Design guarantees:
--  - Additive only; all V1.0 tables, constraints, and student data remain intact.
--  - Hierarchical consistency enforced via composite FKs:
--      (topic_id, skill_id) -> skill_topics(id, skill_id)
--      (subtopic_id, topic_id, skill_id) -> skill_subtopics(id, topic_id, skill_id)
--  - Prerequisite endpoints use explicit nullable FKs + strict XOR CHECKs
--    supporting SKILL, TOPIC, and SUBTOPIC nodes without polymorphic orphans.
-- ──────────────────────────────────────────────────────────────

-- 1. Topics (belong to exactly one Skill)
CREATE TABLE skill_topics (
    id                 UUID         PRIMARY KEY,
    skill_id           UUID         NOT NULL,
    slug               VARCHAR(120) NOT NULL,
    name               VARCHAR(150) NOT NULL,
    description        TEXT         NOT NULL,
    learning_objective TEXT         NOT NULL,
    difficulty         VARCHAR(20)  NOT NULL,
    display_order      INTEGER      NOT NULL,
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_skill_topics_skill
        FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE RESTRICT,
    CONSTRAINT uq_skill_topics_slug
        UNIQUE (slug),
    CONSTRAINT uq_skill_topics_order
        UNIQUE (skill_id, display_order),
    CONSTRAINT uq_skill_topics_id_skill
        UNIQUE (id, skill_id),
    CONSTRAINT chk_skill_topics_difficulty
        CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    CONSTRAINT chk_skill_topics_order
        CHECK (display_order > 0)
);

CREATE INDEX idx_skill_topics_skill_active_order
    ON skill_topics (skill_id, active, display_order);

-- 2. Subtopics (belong to exactly one Topic and its parent Skill)
CREATE TABLE skill_subtopics (
    id                 UUID         PRIMARY KEY,
    skill_id           UUID         NOT NULL,
    topic_id           UUID         NOT NULL,
    slug               VARCHAR(150) NOT NULL,
    name               VARCHAR(150) NOT NULL,
    description        TEXT         NOT NULL,
    learning_objective TEXT         NOT NULL,
    difficulty         VARCHAR(20)  NOT NULL,
    display_order      INTEGER      NOT NULL,
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_skill_subtopics_skill
        FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE RESTRICT,
    CONSTRAINT fk_skill_subtopics_topic_skill
        FOREIGN KEY (topic_id, skill_id) REFERENCES skill_topics (id, skill_id) ON DELETE RESTRICT,
    CONSTRAINT uq_skill_subtopics_slug
        UNIQUE (slug),
    CONSTRAINT uq_skill_subtopics_order
        UNIQUE (topic_id, display_order),
    CONSTRAINT uq_skill_subtopics_id_topic_skill
        UNIQUE (id, topic_id, skill_id),
    CONSTRAINT chk_skill_subtopics_difficulty
        CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    CONSTRAINT chk_skill_subtopics_order
        CHECK (display_order > 0)
);

CREATE INDEX idx_skill_subtopics_topic_active_order
    ON skill_subtopics (topic_id, active, display_order);
CREATE INDEX idx_skill_subtopics_skill
    ON skill_subtopics (skill_id);

-- 3. Explicit Prerequisite DAG (supports SKILL, TOPIC, and SUBTOPIC endpoints)
CREATE TABLE concept_prerequisites (
    id                      UUID         PRIMARY KEY,
    target_type             VARCHAR(20)  NOT NULL,
    target_skill_id         UUID         NULL,
    target_topic_id         UUID         NULL,
    target_subtopic_id      UUID         NULL,
    prerequisite_type       VARCHAR(20)  NOT NULL,
    prerequisite_skill_id   UUID         NULL,
    prerequisite_topic_id   UUID         NULL,
    prerequisite_subtopic_id UUID        NULL,
    strength                VARCHAR(20)  NOT NULL DEFAULT 'REQUIRED',
    rationale               VARCHAR(300) NOT NULL,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_prereq_target_skill
        FOREIGN KEY (target_skill_id) REFERENCES skills (id) ON DELETE RESTRICT,
    CONSTRAINT fk_prereq_target_topic
        FOREIGN KEY (target_topic_id) REFERENCES skill_topics (id) ON DELETE RESTRICT,
    CONSTRAINT fk_prereq_target_subtopic
        FOREIGN KEY (target_subtopic_id) REFERENCES skill_subtopics (id) ON DELETE RESTRICT,
    CONSTRAINT fk_prereq_source_skill
        FOREIGN KEY (prerequisite_skill_id) REFERENCES skills (id) ON DELETE RESTRICT,
    CONSTRAINT fk_prereq_source_topic
        FOREIGN KEY (prerequisite_topic_id) REFERENCES skill_topics (id) ON DELETE RESTRICT,
    CONSTRAINT fk_prereq_source_subtopic
        FOREIGN KEY (prerequisite_subtopic_id) REFERENCES skill_subtopics (id) ON DELETE RESTRICT,

    CONSTRAINT chk_prereq_target_type
        CHECK (target_type IN ('SKILL', 'TOPIC', 'SUBTOPIC')),
    CONSTRAINT chk_prereq_source_type
        CHECK (prerequisite_type IN ('SKILL', 'TOPIC', 'SUBTOPIC')),
    CONSTRAINT chk_prereq_strength
        CHECK (strength IN ('REQUIRED', 'RECOMMENDED')),

    CONSTRAINT chk_prereq_target_xor CHECK (
        (target_type = 'SKILL'    AND target_skill_id IS NOT NULL AND target_topic_id IS NULL     AND target_subtopic_id IS NULL) OR
        (target_type = 'TOPIC'    AND target_skill_id IS NULL     AND target_topic_id IS NOT NULL AND target_subtopic_id IS NULL) OR
        (target_type = 'SUBTOPIC' AND target_skill_id IS NULL     AND target_topic_id IS NULL     AND target_subtopic_id IS NOT NULL)
    ),
    CONSTRAINT chk_prereq_source_xor CHECK (
        (prerequisite_type = 'SKILL'    AND prerequisite_skill_id IS NOT NULL AND prerequisite_topic_id IS NULL     AND prerequisite_subtopic_id IS NULL) OR
        (prerequisite_type = 'TOPIC'    AND prerequisite_skill_id IS NULL     AND prerequisite_topic_id IS NOT NULL AND prerequisite_subtopic_id IS NULL) OR
        (prerequisite_type = 'SUBTOPIC' AND prerequisite_skill_id IS NULL     AND prerequisite_topic_id IS NULL     AND prerequisite_subtopic_id IS NOT NULL)
    ),
    CONSTRAINT chk_prereq_no_self_loop CHECK (
        NOT (
            target_type = prerequisite_type
            AND COALESCE(target_skill_id, target_topic_id, target_subtopic_id)
              = COALESCE(prerequisite_skill_id, prerequisite_topic_id, prerequisite_subtopic_id)
        )
    )
);

CREATE UNIQUE INDEX uq_concept_prerequisites_edge ON concept_prerequisites (
    target_type,
    COALESCE(target_skill_id, target_topic_id, target_subtopic_id),
    prerequisite_type,
    COALESCE(prerequisite_skill_id, prerequisite_topic_id, prerequisite_subtopic_id)
);

CREATE INDEX idx_prereq_target_skill ON concept_prerequisites (target_skill_id) WHERE target_skill_id IS NOT NULL;
CREATE INDEX idx_prereq_target_topic ON concept_prerequisites (target_topic_id) WHERE target_topic_id IS NOT NULL;
CREATE INDEX idx_prereq_target_subtopic ON concept_prerequisites (target_subtopic_id) WHERE target_subtopic_id IS NOT NULL;

-- 4. Additive nullable taxonomy links on questions & learning_resources
ALTER TABLE questions
    ADD COLUMN topic_id UUID NULL,
    ADD COLUMN subtopic_id UUID NULL,
    ADD CONSTRAINT chk_questions_hierarchy
        CHECK (subtopic_id IS NULL OR topic_id IS NOT NULL),
    ADD CONSTRAINT fk_questions_topic_skill
        FOREIGN KEY (topic_id, skill_id) REFERENCES skill_topics (id, skill_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_questions_subtopic_hierarchy
        FOREIGN KEY (subtopic_id, topic_id, skill_id) REFERENCES skill_subtopics (id, topic_id, skill_id) ON DELETE RESTRICT;

CREATE INDEX idx_questions_topic_active ON questions (topic_id, active) WHERE topic_id IS NOT NULL;
CREATE INDEX idx_questions_subtopic_active ON questions (subtopic_id, active) WHERE subtopic_id IS NOT NULL;

ALTER TABLE learning_resources
    ADD COLUMN topic_id UUID NULL,
    ADD COLUMN subtopic_id UUID NULL,
    ADD CONSTRAINT chk_learning_resources_hierarchy
        CHECK (subtopic_id IS NULL OR topic_id IS NOT NULL),
    ADD CONSTRAINT fk_learning_resources_topic_skill
        FOREIGN KEY (topic_id, skill_id) REFERENCES skill_topics (id, skill_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_learning_resources_subtopic_hierarchy
        FOREIGN KEY (subtopic_id, topic_id, skill_id) REFERENCES skill_subtopics (id, topic_id, skill_id) ON DELETE RESTRICT;

CREATE INDEX idx_learning_resources_topic_active ON learning_resources (topic_id, active) WHERE topic_id IS NOT NULL;

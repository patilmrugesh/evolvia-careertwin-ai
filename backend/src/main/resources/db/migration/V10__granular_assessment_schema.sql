-- ──────────────────────────────────────────────────────────────
--  V10__granular_assessment_schema.sql
--  Milestone: V1.2 – Granular Assessment Engine
--
--  Design guarantees:
--  - Additive only; all V1.0/V1.1 attempts, answers, scores, and questions remain intact.
--  - Question versioning & DB-level immutability for PUBLISHED questions.
--  - Single authoritative scope representation on assessment_attempts via strict XOR CHECK.
--  - Granular topic & subtopic score tables with explicit MEASURED vs INSUFFICIENT_EVIDENCE.
-- ──────────────────────────────────────────────────────────────

-- 1. Question versioning, provenance, review status, and immutability
ALTER TABLE questions
    ADD COLUMN question_group_id UUID NULL,
    ADD COLUMN version INTEGER NOT NULL DEFAULT 1,
    ADD COLUMN question_type VARCHAR(30) NOT NULL DEFAULT 'MCQ_SINGLE',
    ADD COLUMN provenance VARCHAR(30) NOT NULL DEFAULT 'CURATED',
    ADD COLUMN review_status VARCHAR(30) NOT NULL DEFAULT 'PUBLISHED',
    ADD COLUMN learning_objective TEXT NULL;

UPDATE questions SET question_group_id = id WHERE question_group_id IS NULL;

ALTER TABLE questions
    ALTER COLUMN question_group_id SET NOT NULL,
    ADD CONSTRAINT chk_questions_version CHECK (version >= 1),
    ADD CONSTRAINT chk_questions_type CHECK (question_type IN ('MCQ_SINGLE')),
    ADD CONSTRAINT chk_questions_provenance CHECK (provenance IN ('CURATED', 'AI_GENERATED_REVIEWED')),
    ADD CONSTRAINT chk_questions_review_status CHECK (
        review_status IN ('DRAFT', 'REVIEWED', 'PUBLISHED', 'SUPERSEDED', 'ARCHIVED')
    ),
    ADD CONSTRAINT uq_questions_group_version UNIQUE (question_group_id, version),
    ADD CONSTRAINT uq_questions_id_version UNIQUE (id, version);

CREATE UNIQUE INDEX uq_questions_group_published
    ON questions (question_group_id)
    WHERE review_status = 'PUBLISHED';

CREATE INDEX idx_questions_published_scope
    ON questions (skill_id, topic_id, subtopic_id)
    WHERE review_status = 'PUBLISHED' AND active = TRUE;

CREATE OR REPLACE FUNCTION prevent_published_question_mutation()
RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        IF OLD.review_status IN ('PUBLISHED', 'SUPERSEDED', 'ARCHIVED') THEN
            RAISE EXCEPTION 'Published or historical question versions cannot be deleted (id=%)', OLD.id;
        END IF;
        RETURN OLD;
    END IF;

    IF OLD.review_status IN ('PUBLISHED', 'SUPERSEDED') THEN
        IF NEW.prompt IS DISTINCT FROM OLD.prompt
            OR NEW.options IS DISTINCT FROM OLD.options
            OR NEW.correct_option_id IS DISTINCT FROM OLD.correct_option_id
            OR NEW.explanation IS DISTINCT FROM OLD.explanation
            OR NEW.difficulty IS DISTINCT FROM OLD.difficulty
            OR NEW.skill_id IS DISTINCT FROM OLD.skill_id
            OR NEW.topic_id IS DISTINCT FROM OLD.topic_id
            OR NEW.subtopic_id IS DISTINCT FROM OLD.subtopic_id
            OR NEW.question_group_id IS DISTINCT FROM OLD.question_group_id
            OR NEW.version IS DISTINCT FROM OLD.version
            OR NEW.question_type IS DISTINCT FROM OLD.question_type
            OR NEW.learning_objective IS DISTINCT FROM OLD.learning_objective THEN
            RAISE EXCEPTION 'Published question content and taxonomy are immutable (id=%, version=%); create a new version instead',
                OLD.id, OLD.version;
        END IF;

        IF OLD.review_status = 'SUPERSEDED' AND NEW.review_status = 'PUBLISHED' THEN
            RAISE EXCEPTION 'Superseded question version cannot be re-published (id=%, version=%)', OLD.id, OLD.version;
        END IF;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_questions_immutable_published
    BEFORE UPDATE OR DELETE ON questions
    FOR EACH ROW
    EXECUTE FUNCTION prevent_published_question_mutation();

-- 2. Reference exact immutable question version in assessment_answers
ALTER TABLE assessment_answers
    ADD COLUMN question_version INTEGER NOT NULL DEFAULT 1,
    ADD CONSTRAINT fk_assessment_answers_question_version
        FOREIGN KEY (question_id, question_version) REFERENCES questions (id, version) ON DELETE RESTRICT;

-- 3. Authoritative assessment scope on assessment_attempts
ALTER TABLE assessment_attempts
    ADD COLUMN scope_type VARCHAR(20) NOT NULL DEFAULT 'COMPREHENSIVE',
    ADD COLUMN target_skill_id UUID NULL,
    ADD COLUMN target_topic_id UUID NULL,
    ADD COLUMN target_subtopic_id UUID NULL,
    ADD COLUMN requested_question_count INTEGER NULL,
    ADD COLUMN selection_seed VARCHAR(64) NULL,
    ADD CONSTRAINT fk_assessment_attempts_target_skill
        FOREIGN KEY (target_skill_id) REFERENCES skills (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_assessment_attempts_target_topic
        FOREIGN KEY (target_topic_id) REFERENCES skill_topics (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_assessment_attempts_target_subtopic
        FOREIGN KEY (target_subtopic_id) REFERENCES skill_subtopics (id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_assessment_attempts_scope_type
        CHECK (scope_type IN ('COMPREHENSIVE', 'ROLE', 'SKILL', 'TOPIC', 'SUBTOPIC')),
    ADD CONSTRAINT chk_assessment_attempts_requested_count
        CHECK (requested_question_count IS NULL OR requested_question_count > 0);

UPDATE assessment_attempts SET scope_type = 'ROLE' WHERE role_id IS NOT NULL;

ALTER TABLE assessment_attempts
    ADD CONSTRAINT chk_assessment_attempts_scope_xor CHECK (
        (scope_type = 'COMPREHENSIVE' AND role_id IS NULL     AND target_skill_id IS NULL     AND target_topic_id IS NULL     AND target_subtopic_id IS NULL) OR
        (scope_type = 'ROLE'          AND role_id IS NOT NULL AND target_skill_id IS NULL     AND target_topic_id IS NULL     AND target_subtopic_id IS NULL) OR
        (scope_type = 'SKILL'         AND role_id IS NULL     AND target_skill_id IS NOT NULL AND target_topic_id IS NULL     AND target_subtopic_id IS NULL) OR
        (scope_type = 'TOPIC'         AND role_id IS NULL     AND target_skill_id IS NULL     AND target_topic_id IS NOT NULL AND target_subtopic_id IS NULL) OR
        (scope_type = 'SUBTOPIC'      AND role_id IS NULL     AND target_skill_id IS NULL     AND target_topic_id IS NULL     AND target_subtopic_id IS NOT NULL)
    );

CREATE INDEX idx_assessment_attempts_user_scope_submitted
    ON assessment_attempts (user_id, scope_type, submitted_at DESC);

-- 4. Granular skill, topic, and subtopic score persistence
ALTER TABLE student_skill_scores
    ADD COLUMN correct_count INTEGER NULL,
    ADD COLUMN evidence_status VARCHAR(30) NOT NULL DEFAULT 'MEASURED',
    ADD CONSTRAINT chk_student_skill_scores_evidence
        CHECK (evidence_status IN ('MEASURED', 'INSUFFICIENT_EVIDENCE'));

CREATE TABLE student_topic_scores (
    attempt_id      UUID          NOT NULL,
    topic_id        UUID          NOT NULL,
    skill_id        UUID          NOT NULL,
    score           NUMERIC(5, 2) NOT NULL,
    question_count  INTEGER       NOT NULL,
    correct_count   INTEGER       NOT NULL,
    evidence_status VARCHAR(30)   NOT NULL,

    CONSTRAINT pk_student_topic_scores PRIMARY KEY (attempt_id, topic_id),
    CONSTRAINT fk_student_topic_scores_attempt FOREIGN KEY (attempt_id) REFERENCES assessment_attempts (id) ON DELETE CASCADE,
    CONSTRAINT fk_student_topic_scores_topic FOREIGN KEY (topic_id) REFERENCES skill_topics (id) ON DELETE RESTRICT,
    CONSTRAINT fk_student_topic_scores_skill FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE RESTRICT,
    CONSTRAINT chk_student_topic_scores_score CHECK (score >= 0 AND score <= 100),
    CONSTRAINT chk_student_topic_scores_count CHECK (question_count > 0 AND correct_count >= 0 AND correct_count <= question_count),
    CONSTRAINT chk_student_topic_scores_evidence CHECK (evidence_status IN ('MEASURED', 'INSUFFICIENT_EVIDENCE'))
);

CREATE INDEX idx_student_topic_scores_topic ON student_topic_scores (topic_id);
CREATE INDEX idx_student_topic_scores_skill ON student_topic_scores (skill_id);

CREATE TABLE student_subtopic_scores (
    attempt_id      UUID          NOT NULL,
    subtopic_id     UUID          NOT NULL,
    topic_id        UUID          NOT NULL,
    skill_id        UUID          NOT NULL,
    score           NUMERIC(5, 2) NOT NULL,
    question_count  INTEGER       NOT NULL,
    correct_count   INTEGER       NOT NULL,
    evidence_status VARCHAR(30)   NOT NULL,

    CONSTRAINT pk_student_subtopic_scores PRIMARY KEY (attempt_id, subtopic_id),
    CONSTRAINT fk_student_subtopic_scores_attempt FOREIGN KEY (attempt_id) REFERENCES assessment_attempts (id) ON DELETE CASCADE,
    CONSTRAINT fk_student_subtopic_scores_subtopic FOREIGN KEY (subtopic_id) REFERENCES skill_subtopics (id) ON DELETE RESTRICT,
    CONSTRAINT fk_student_subtopic_scores_topic FOREIGN KEY (topic_id) REFERENCES skill_topics (id) ON DELETE RESTRICT,
    CONSTRAINT fk_student_subtopic_scores_skill FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE RESTRICT,
    CONSTRAINT chk_student_subtopic_scores_score CHECK (score >= 0 AND score <= 100),
    CONSTRAINT chk_student_subtopic_scores_count CHECK (question_count > 0 AND correct_count >= 0 AND correct_count <= question_count),
    CONSTRAINT chk_student_subtopic_scores_evidence CHECK (evidence_status IN ('MEASURED', 'INSUFFICIENT_EVIDENCE'))
);

CREATE INDEX idx_student_subtopic_scores_subtopic ON student_subtopic_scores (subtopic_id);
CREATE INDEX idx_student_subtopic_scores_topic ON student_subtopic_scores (topic_id);

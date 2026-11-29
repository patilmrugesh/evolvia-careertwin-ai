-- ──────────────────────────────────────────────────────────────
--  V2__assessment_schema.sql
--  Milestone: V0.3 – Skill Assessment Engine
--
--  Creates domain catalogue (skills, career_roles, role_skills,
--  questions) and assessment persistence (assessment_attempts,
--  assessment_answers, student_skill_scores).
-- ──────────────────────────────────────────────────────────────

CREATE TABLE skills (
    id       UUID         PRIMARY KEY,
    name     VARCHAR(100) NOT NULL,
    category VARCHAR(100) NOT NULL,

    CONSTRAINT uq_skills_name UNIQUE (name)
);

CREATE TABLE career_roles (
    id          UUID         PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description TEXT         NOT NULL,

    CONSTRAINT uq_career_roles_name UNIQUE (name)
);

CREATE TABLE role_skills (
    role_id        UUID          NOT NULL,
    skill_id       UUID          NOT NULL,
    required_level NUMERIC(5, 2) NOT NULL,
    weight         NUMERIC(5, 2) NOT NULL,

    CONSTRAINT pk_role_skills PRIMARY KEY (role_id, skill_id),
    CONSTRAINT fk_role_skills_role FOREIGN KEY (role_id) REFERENCES career_roles (id) ON DELETE RESTRICT,
    CONSTRAINT fk_role_skills_skill FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE RESTRICT,
    CONSTRAINT chk_role_skills_required_level CHECK (required_level > 0 AND required_level <= 100),
    CONSTRAINT chk_role_skills_weight CHECK (weight > 0 AND weight <= 100)
);

CREATE INDEX idx_role_skills_skill_id ON role_skills (skill_id);

CREATE TABLE questions (
    id                UUID        PRIMARY KEY,
    skill_id          UUID        NOT NULL,
    difficulty        VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    prompt            TEXT        NOT NULL,
    options           JSONB       NOT NULL,
    correct_option_id VARCHAR(30) NOT NULL,
    explanation       TEXT        NOT NULL,
    active            BOOLEAN     NOT NULL DEFAULT TRUE,

    CONSTRAINT fk_questions_skill FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE RESTRICT,
    CONSTRAINT chk_questions_difficulty CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD'))
);

CREATE INDEX idx_questions_skill_active ON questions (skill_id, active);

CREATE TABLE assessment_attempts (
    id           UUID        PRIMARY KEY,
    user_id      UUID        NOT NULL,
    role_id      UUID        NULL,
    status       VARCHAR(20) NOT NULL,
    started_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    submitted_at TIMESTAMPTZ NULL,

    CONSTRAINT fk_assessment_attempts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_assessment_attempts_role FOREIGN KEY (role_id) REFERENCES career_roles (id) ON DELETE RESTRICT,
    CONSTRAINT chk_assessment_attempts_status CHECK (status IN ('STARTED', 'SUBMITTED'))
);

CREATE INDEX idx_assessment_attempts_user_submitted ON assessment_attempts (user_id, submitted_at DESC);
CREATE INDEX idx_assessment_attempts_user_started ON assessment_attempts (user_id, started_at DESC);

CREATE TABLE assessment_answers (
    attempt_id         UUID        NOT NULL,
    question_id        UUID        NOT NULL,
    selected_option_id VARCHAR(30) NULL,
    is_correct         BOOLEAN     NULL,

    CONSTRAINT pk_assessment_answers PRIMARY KEY (attempt_id, question_id),
    CONSTRAINT fk_assessment_answers_attempt FOREIGN KEY (attempt_id) REFERENCES assessment_attempts (id) ON DELETE CASCADE,
    CONSTRAINT fk_assessment_answers_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE RESTRICT
);

CREATE INDEX idx_assessment_answers_question_id ON assessment_answers (question_id);

CREATE TABLE student_skill_scores (
    attempt_id     UUID          NOT NULL,
    skill_id       UUID          NOT NULL,
    score          NUMERIC(5, 2) NOT NULL,
    question_count INTEGER       NOT NULL,

    CONSTRAINT pk_student_skill_scores PRIMARY KEY (attempt_id, skill_id),
    CONSTRAINT fk_student_skill_scores_attempt FOREIGN KEY (attempt_id) REFERENCES assessment_attempts (id) ON DELETE CASCADE,
    CONSTRAINT fk_student_skill_scores_skill FOREIGN KEY (skill_id) REFERENCES skills (id) ON DELETE RESTRICT,
    CONSTRAINT chk_student_skill_scores_score CHECK (score >= 0 AND score <= 100),
    CONSTRAINT chk_student_skill_scores_question_count CHECK (question_count > 0)
);

CREATE INDEX idx_student_skill_scores_skill_id ON student_skill_scores (skill_id);


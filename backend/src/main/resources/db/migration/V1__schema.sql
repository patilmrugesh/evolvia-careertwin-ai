-- ──────────────────────────────────────────────────────────────
--  V1__schema.sql
--  Milestone: V0.2 – Authentication and Student Profiling
--
--  Creates core identity (users) and student profile
--  (student_profiles) tables. Future milestone tables
--  (skills, career_roles, assessments, roadmaps) are deferred
--  to V0.3+.
-- ──────────────────────────────────────────────────────────────

CREATE TABLE users (
    id            UUID         PRIMARY KEY,
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(30)  NOT NULL DEFAULT 'STUDENT',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('STUDENT', 'TPO', 'ADMIN'))
);

CREATE INDEX idx_users_role ON users (role);

CREATE TABLE student_profiles (
    user_id              UUID         PRIMARY KEY,
    full_name            VARCHAR(100) NOT NULL,
    college              VARCHAR(200) NOT NULL,
    branch               VARCHAR(120) NOT NULL,
    academic_year        INTEGER      NOT NULL,
    interests            JSONB        NOT NULL DEFAULT '[]'::jsonb,
    self_reported_skills JSONB        NOT NULL DEFAULT '[]'::jsonb,
    goals                TEXT         NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_student_profiles_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_student_profiles_academic_year
        CHECK (academic_year BETWEEN 1 AND 6)
);


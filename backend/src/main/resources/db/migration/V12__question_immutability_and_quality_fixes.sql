-- ──────────────────────────────────────────────────────────────
--  V12__question_immutability_and_quality_fixes.sql
--  Milestone: V1.2 – Historical Question Immutability Hardening
--
--  Guarantees:
--  - Once a question enters PUBLISHED, SUPERSEDED, or ARCHIVED state,
--    its content, options, answer key, explanation, difficulty, taxonomy,
--    group, and version identity are permanently immutable and cannot be deleted.
--  - Neither SUPERSEDED nor ARCHIVED versions may transition back to PUBLISHED.
-- ──────────────────────────────────────────────────────────────

CREATE OR REPLACE FUNCTION prevent_published_question_mutation()
RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        IF OLD.review_status IN ('PUBLISHED', 'SUPERSEDED', 'ARCHIVED') THEN
            RAISE EXCEPTION 'Published or historical question versions cannot be deleted (id=%)', OLD.id;
        END IF;
        RETURN OLD;
    END IF;

    IF OLD.review_status IN ('PUBLISHED', 'SUPERSEDED', 'ARCHIVED') THEN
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
            RAISE EXCEPTION 'Historical question content and taxonomy are immutable (id=%, version=%, status=%); create a new version instead',
                OLD.id, OLD.version, OLD.review_status;
        END IF;

        IF OLD.review_status IN ('SUPERSEDED', 'ARCHIVED') AND NEW.review_status = 'PUBLISHED' THEN
            RAISE EXCEPTION 'Historical question version cannot be re-published (id=%, version=%, status=%)',
                OLD.id, OLD.version, OLD.review_status;
        END IF;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Guarantee backward compatibility when a rolled-back V1.1 backend inserts a ROLE attempt
-- without setting scope_type (so PostgreSQL defaults scope_type to 'COMPREHENSIVE').
CREATE OR REPLACE FUNCTION normalize_legacy_assessment_attempt_scope()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.role_id IS NOT NULL
        AND NEW.scope_type = 'COMPREHENSIVE'
        AND NEW.target_skill_id IS NULL
        AND NEW.target_topic_id IS NULL
        AND NEW.target_subtopic_id IS NULL THEN
        NEW.scope_type := 'ROLE';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_assessment_attempts_legacy_scope
    BEFORE INSERT ON assessment_attempts
    FOR EACH ROW
    EXECUTE FUNCTION normalize_legacy_assessment_attempt_scope();

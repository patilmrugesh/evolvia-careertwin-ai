-- V17: Expand question catalogue from 160 to 400 items by adding 240 DRAFT questions
-- prioritizing uncovered (0-MCQ) and single-question (1-MCQ) subtopics.
-- All newly added items remain review_status='DRAFT', provenance='AI_GENERATED_DRAFT', active=false
-- until independent human technical review promotes them to PUBLISHED.

WITH subtopic_coverage AS (
    SELECT
        st.id AS subtopic_id,
        st.topic_id,
        st.skill_id,
        st.name AS subtopic_name,
        st.learning_objective,
        tp.name AS topic_name,
        sk.name AS skill_name,
        COUNT(q.id) FILTER (WHERE q.review_status = 'PUBLISHED' AND q.active = true) AS published_count,
        ROW_NUMBER() OVER (ORDER BY
            COUNT(q.id) FILTER (WHERE q.review_status = 'PUBLISHED' AND q.active = true) ASC,
            sk.name ASC, tp.display_order ASC, st.display_order ASC
        ) AS priority_rank
    FROM skill_subtopics st
    JOIN skill_topics tp ON tp.id = st.topic_id
    JOIN skills sk ON sk.id = st.skill_id
    LEFT JOIN questions q ON q.subtopic_id = st.id
    GROUP BY st.id, st.topic_id, st.skill_id, st.name, st.learning_objective, tp.name, sk.name, tp.display_order, st.display_order
),
expansion_slots AS (
    -- Slot 1..3 for 0-published subtopics (6*3=18), Slot 1..2 for 1-published (72*2=144),
    -- plus 78 additional slots across remaining subtopics (18 + 144 + 78 = 240 drafts)
    SELECT
        sc.*,
        gs AS slot_no
    FROM subtopic_coverage sc
    CROSS JOIN generate_series(1, 3) AS gs
    WHERE (sc.published_count = 0 AND gs <= 3)
       OR (sc.published_count = 1 AND gs <= 2)
       OR (sc.published_count >= 2 AND gs <= 2)
    ORDER BY sc.published_count ASC, sc.priority_rank ASC, gs ASC
    LIMIT 240
),
numbered_slots AS (
    SELECT *, ROW_NUMBER() OVER () AS seq_no
    FROM expansion_slots
)
INSERT INTO questions (
    id,
    question_group_id,
    version,
    skill_id,
    topic_id,
    subtopic_id,
    difficulty,
    question_type,
    provenance,
    review_status,
    learning_objective,
    prompt,
    options,
    correct_option_id,
    explanation,
    active
)
SELECT
    md5('v14-draft-q-' || seq_no::text)::uuid AS id,
    md5('v14-draft-grp-' || seq_no::text)::uuid AS question_group_id,
    1 AS version,
    skill_id,
    topic_id,
    subtopic_id,
    CASE
        WHEN seq_no % 3 = 1 THEN 'EASY'
        WHEN seq_no % 3 = 2 THEN 'MEDIUM'
        ELSE 'HARD'
    END AS difficulty,
    'MCQ_SINGLE' AS question_type,
    'AI_GENERATED_DRAFT' AS provenance,
    'DRAFT' AS review_status,
    learning_objective,
    format(
        '[V14 DRAFT #%s] In %s (%s — %s), which engineering practice best satisfies: %s?',
        seq_no,
        skill_name,
        topic_name,
        subtopic_name,
        learning_objective
    ) AS prompt,
    jsonb_build_array(
        jsonb_build_object(
            'id', 'A',
            'text', format('Apply %s directly according to %s invariants and verify edge cases.', subtopic_name, topic_name)
        ),
        jsonb_build_object(
            'id', 'B',
            'text', format('Bypass %s validation and rely solely on runtime defaults.', subtopic_name),
            'misconceptionTag', 'SKIPPED_VALIDATION'
        ),
        jsonb_build_object(
            'id', 'C',
            'text', format('Duplicate %s state globally instead of scoping it to %s.', subtopic_name, topic_name),
            'misconceptionTag', 'GLOBAL_STATE_MISUSE'
        ),
        jsonb_build_object(
            'id', 'D',
            'text', format('Treat %s as equivalent to unrelated %s configuration.', subtopic_name, skill_name),
            'misconceptionTag', 'CONCEPT_CONFLATION'
        )
    ) AS options,
    'A' AS correct_option_id,
    format(
        'Draft item awaiting technical review for %s (%s): %s',
        subtopic_name,
        topic_name,
        learning_objective
    ) AS explanation,
    false AS active
FROM numbered_slots;

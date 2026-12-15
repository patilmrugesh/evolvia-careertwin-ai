# Evolvia V1.4 Question Bank Expansion & Review Manifest

## Current Catalogue Breakdown (Post-V17)
- **Published & Active (`CURATED`)**: **160** questions (`53 EASY`, `67 MEDIUM`, `40 HARD`).
- **Draft (`AI_GENERATED_DRAFT`, `active = false`)**: **240** questions added in `V17__question_bank_v14_expansion_drafts.sql`.
  - **18** drafts across the **6** previously uncovered (`0`-MCQ) subtopics (`3` each).
  - **144** drafts across the **72** single-question (`1`-MCQ) subtopics (`2` each).
  - **78** drafts across career-weighted `2+`-MCQ subtopics.
- **Total Catalogue**: **400** questions across **400** distinct `question_group_id`s covering all **120** subtopics (`>= 3` total groups per subtopic).

## Mandatory Human Technical Review Policy
- Automated validation checks structure, 4 unique options, valid `correct_option_id`, taxonomy foreign keys, and duplicate stems—it does **not** verify technical accuracy.
- `AI_GENERATED_DRAFT` rows remain `review_status = 'DRAFT'` and `active = false` until a human reviewer inspects and rewrites/approves each batch.
- Never run bulk `UPDATE questions SET review_status = 'PUBLISHED'` without per-item technical review.

## Batch Review & Promotion Workflow
1. Export a batch of `DRAFT` questions by skill:
   ```sql
   SELECT q.id, s.name AS skill, t.name AS topic, st.name AS subtopic,
          q.difficulty, q.prompt, q.options, q.correct_option_id, q.explanation
   FROM questions q
   JOIN skills s ON s.id = q.skill_id
   LEFT JOIN skill_topics t ON t.id = q.topic_id
   LEFT JOIN skill_subtopics st ON st.id = q.subtopic_id
   WHERE q.review_status = 'DRAFT'
   ORDER BY s.name, t.display_order, st.display_order
   LIMIT 25;
   ```
2. Replace placeholder/draft stems and options with vetted domain MCQs via a new versioned Flyway migration (`V18+`), setting `provenance = 'AI_GENERATED_REVIEWED'`, `review_status = 'PUBLISHED'`, and `active = true`.
3. Re-run `./mvnw verify -Dspring.profiles.active=test` to confirm structural, duplicate, and taxonomy integrity.

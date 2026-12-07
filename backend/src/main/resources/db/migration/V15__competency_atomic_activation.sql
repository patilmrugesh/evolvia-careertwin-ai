-- V15: Enforce single active competency profile per (user, concept) across algorithm versions

CREATE UNIQUE INDEX uq_competency_profile_active_skill
    ON student_competency_profiles (user_id, skill_id)
    WHERE granularity = 'SKILL' AND is_active = true;

CREATE UNIQUE INDEX uq_competency_profile_active_topic
    ON student_competency_profiles (user_id, topic_id)
    WHERE granularity = 'TOPIC' AND is_active = true;

CREATE UNIQUE INDEX uq_competency_profile_active_subtopic
    ON student_competency_profiles (user_id, subtopic_id)
    WHERE granularity = 'SUBTOPIC' AND is_active = true;

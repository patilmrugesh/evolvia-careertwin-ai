-- ──────────────────────────────────────────────────────────────
--  V0_1__baseline.sql
--  Milestone: V0.1 – Project Foundation
--
--  This migration establishes Flyway's baseline for the project.
--  No business tables are created yet; those belong to V0.2+.
--
--  Rules:
--  - Never edit applied migrations.
--  - Never use CREATE TABLE IF NOT EXISTS; let Flyway manage state.
--  - Use UTC timestamps (timestamptz) for all future tables.
-- ──────────────────────────────────────────────────────────────

-- Baseline marker: intentionally empty.
-- Flyway records this migration in its schema_history table,
-- which proves the migration mechanism is working before any
-- business tables are added.


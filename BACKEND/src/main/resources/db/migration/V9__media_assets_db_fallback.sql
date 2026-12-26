-- Persist uploaded media bytes in PostgreSQL when neither S3/R2 nor a persistent volume is mounted.
-- This prevents uploaded images from being wiped on ephemeral container restarts/redeploys or multi-machine routing.
ALTER TABLE media_assets ADD COLUMN IF NOT EXISTS data BYTEA;

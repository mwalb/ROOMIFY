-- Ensure media_assets stores storage metadata only (no binary BLOBs in database)
ALTER TABLE media_assets ADD COLUMN IF NOT EXISTS storage_provider VARCHAR(32) NOT NULL DEFAULT 'VOLUME';
ALTER TABLE media_assets ADD COLUMN IF NOT EXISTS storage_key VARCHAR(512);
UPDATE media_assets SET storage_key = path WHERE storage_key IS NULL;
ALTER TABLE media_assets ALTER COLUMN storage_key SET NOT NULL;
ALTER TABLE media_assets DROP COLUMN IF EXISTS data;

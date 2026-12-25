-- Add columns for passwordless phone OTP login (self-hosted SMS gateway / email / push fallback)
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone_otp_hash VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone_otp_expiry TIMESTAMP;
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone_otp_attempts INTEGER DEFAULT 0;

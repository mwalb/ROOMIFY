-- Add FUNDI (Service Assistant / Tradesperson) to users_role_check constraint.
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;
ALTER TABLE users ADD CONSTRAINT users_role_check
    CHECK (role IS NULL OR role IN ('TENANT', 'OWNER', 'DALALI', 'FURNITURE_SELLER', 'FUNDI', 'GUEST', 'USER', 'ADMIN', 'SUPER_ADMIN'));

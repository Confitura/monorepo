-- Tokens issued before a User's session cutoff are refused, which signs out every session started earlier.
-- Unlinking a Login sets it; null (every existing User) refuses none.
ALTER TABLE public.users ADD COLUMN session_cutoff timestamp with time zone;

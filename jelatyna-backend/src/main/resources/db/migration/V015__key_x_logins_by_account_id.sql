-- X Logins move from the username, which changes when people rename, to X's numeric account id (ADR-0003).
-- Only X knows the ids, so each existing Login is marked with an @ until scripts/x-login-ids.sh looks its id up.
UPDATE public.login SET external_id = '@' || external_id WHERE provider = 'twitter';

-- The previous image may still serve sign-ins during the deploy; this keeps it from adding a Login by plain username.
ALTER TABLE public.login ADD CONSTRAINT login_twitter_external_id_check
    CHECK (provider <> 'twitter' OR external_id LIKE '@%' OR external_id ~ '^[0-9]+$');

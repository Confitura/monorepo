-- The vote-for-papers window: ballots start and votes save only inside it. An unset end leaves that side open,
-- so existing Editions keep taking votes while current.
ALTER TABLE public.edition ADD COLUMN v4p_start timestamp with time zone;
ALTER TABLE public.edition ADD COLUMN v4p_end timestamp with time zone;

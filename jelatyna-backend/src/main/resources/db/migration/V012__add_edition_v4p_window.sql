-- The vote-for-papers window. No backfill: existing Editions keep taking votes.
ALTER TABLE public.edition ADD COLUMN v4p_start timestamp with time zone;
ALTER TABLE public.edition ADD COLUMN v4p_end timestamp with time zone;

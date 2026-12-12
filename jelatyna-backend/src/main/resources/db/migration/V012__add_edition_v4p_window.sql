-- The vote-for-papers window. No backfill: an Edition without one has voting closed until an admin sets it.
ALTER TABLE public.edition ADD COLUMN v4p_start timestamp with time zone;
ALTER TABLE public.edition ADD COLUMN v4p_end timestamp with time zone;

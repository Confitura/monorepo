-- A vote or a rating has no meaning without its talk, so deleting a talk or workshop deletes its votes and ratings.
-- No IF EXISTS: a missing constraint must fail the migration.
ALTER TABLE public.vote DROP CONSTRAINT fk2ln6e2bed6b276oata023atqf,
    ADD CONSTRAINT vote_presentation_id_fkey
        FOREIGN KEY (presentation_id) REFERENCES public.presentation (id) ON DELETE CASCADE;
ALTER TABLE public.presentation_rate DROP CONSTRAINT fk9annyamkkq777du05ffs7avl4,
    ADD CONSTRAINT presentation_rate_presentation_id_fkey
        FOREIGN KEY (presentation_id) REFERENCES public.presentation (id) ON DELETE CASCADE;

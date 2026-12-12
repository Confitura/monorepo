-- A ticket belongs to one User at most, whichever path writes it.
CREATE UNIQUE INDEX users_participation_data_id_key ON public.users (participation_data_id)
    WHERE participation_data_id IS NOT NULL;

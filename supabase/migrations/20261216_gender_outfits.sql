-- Run once before deploying the new server. Safe to run again.
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS gender_outfits integer[] NOT NULL DEFAULT array_fill(-1, ARRAY[16]);
NOTIFY pgrst, 'reload schema';

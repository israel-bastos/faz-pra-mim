CREATE TABLE tb_ai_repertoire_drafts (
    draft_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id UUID NOT NULL UNIQUE REFERENCES tb_account_profiles(account_id),
    duration_minutes INTEGER NOT NULL DEFAULT 60 CHECK (duration_minutes IN (60, 120, 180)),
    set_count INTEGER NOT NULL DEFAULT 2 CHECK (set_count BETWEEN 1 AND 3),
    show_genre VARCHAR(120),
    notes TEXT,
    intention TEXT
);

CREATE TABLE tb_ai_repertoire_draft_songs (
    draft_id UUID NOT NULL REFERENCES tb_ai_repertoire_drafts(draft_id) ON DELETE CASCADE,
    position INTEGER NOT NULL CHECK (position >= 0),
    song_id UUID NOT NULL REFERENCES tb_songs(song_id) ON DELETE CASCADE,
    stage INTEGER NOT NULL CHECK (stage BETWEEN 0 AND 4),
    set_number INTEGER NOT NULL CHECK (set_number BETWEEN 1 AND 3),
    PRIMARY KEY (draft_id, position),
    UNIQUE (draft_id, song_id)
);

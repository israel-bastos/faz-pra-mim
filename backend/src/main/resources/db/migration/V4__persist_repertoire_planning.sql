ALTER TABLE tb_songs ADD COLUMN stage INTEGER CHECK (stage IS NULL OR stage BETWEEN 0 AND 4);

CREATE TABLE tb_repertoire_drafts (
    draft_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id UUID NOT NULL UNIQUE REFERENCES tb_account_profiles(account_id),
    duration_minutes INTEGER NOT NULL DEFAULT 60 CHECK (duration_minutes IN (60, 120, 180)),
    set_count INTEGER NOT NULL DEFAULT 2 CHECK (set_count BETWEEN 1 AND 3),
    show_genre VARCHAR(120),
    notes TEXT,
    intention TEXT
);

CREATE TABLE tb_repertoire_draft_songs (
    draft_id UUID NOT NULL REFERENCES tb_repertoire_drafts(draft_id) ON DELETE CASCADE,
    position INTEGER NOT NULL CHECK (position >= 0),
    song_id UUID NOT NULL REFERENCES tb_songs(song_id) ON DELETE CASCADE,
    set_number INTEGER NOT NULL CHECK (set_number BETWEEN 1 AND 3),
    PRIMARY KEY (draft_id, position),
    UNIQUE (draft_id, song_id)
);

CREATE TABLE tb_repertoire_snapshots (
    snapshot_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id UUID NOT NULL REFERENCES tb_account_profiles(account_id),
    created_at TIMESTAMPTZ NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes IN (60, 120, 180)),
    set_count INTEGER NOT NULL CHECK (set_count BETWEEN 1 AND 3),
    show_genre VARCHAR(120),
    notes TEXT,
    intention TEXT
);

CREATE TABLE tb_repertoire_snapshot_songs (
    snapshot_id UUID NOT NULL REFERENCES tb_repertoire_snapshots(snapshot_id),
    position INTEGER NOT NULL CHECK (position >= 0),
    song_id UUID NOT NULL,
    title VARCHAR(240) NOT NULL,
    artist VARCHAR(240) NOT NULL,
    author VARCHAR(500),
    genre VARCHAR(120),
    duration_seconds INTEGER,
    stage INTEGER CHECK (stage IS NULL OR stage BETWEEN 0 AND 4),
    set_number INTEGER NOT NULL CHECK (set_number BETWEEN 1 AND 3),
    PRIMARY KEY (snapshot_id, position)
);

DELETE FROM tb_repertoire_snapshot_songs;
DELETE FROM tb_repertoire_snapshots;

ALTER TABLE tb_repertoire_snapshot_songs RENAME TO tb_repertoire_occurrence_songs;
ALTER TABLE tb_repertoire_snapshots RENAME TO tb_repertoire_occurrences;
ALTER TABLE tb_repertoire_occurrence_songs RENAME COLUMN snapshot_id TO occurrence_id;
ALTER TABLE tb_repertoire_occurrences RENAME COLUMN snapshot_id TO occurrence_id;
ALTER TABLE tb_repertoire_occurrences ADD COLUMN title VARCHAR(100) NOT NULL;
ALTER TABLE tb_repertoire_occurrences ADD COLUMN source_repertoire_id UUID;

CREATE TABLE tb_saved_repertoires (
    repertoire_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id UUID NOT NULL REFERENCES tb_account_profiles(account_id),
    title VARCHAR(100) NOT NULL CHECK (length(trim(title)) BETWEEN 1 AND 100),
    created_at TIMESTAMPTZ NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes IN (60, 120, 180)),
    set_count INTEGER NOT NULL CHECK (set_count BETWEEN 1 AND 3),
    show_genre VARCHAR(120),
    notes TEXT,
    intention TEXT
);

CREATE TABLE tb_saved_repertoire_songs (
    repertoire_id UUID NOT NULL REFERENCES tb_saved_repertoires(repertoire_id) ON DELETE CASCADE,
    position INTEGER NOT NULL CHECK (position >= 0),
    song_id UUID NOT NULL,
    title VARCHAR(240) NOT NULL,
    artist VARCHAR(240) NOT NULL,
    author VARCHAR(500),
    genre VARCHAR(120),
    duration_seconds INTEGER,
    stage INTEGER CHECK (stage IS NULL OR stage BETWEEN 0 AND 4),
    set_number INTEGER NOT NULL CHECK (set_number BETWEEN 1 AND 3),
    PRIMARY KEY (repertoire_id, position),
    UNIQUE (repertoire_id, song_id)
);

ALTER TABLE tb_repertoire_occurrences
    ADD CONSTRAINT fk_occurrence_saved_repertoire
    FOREIGN KEY (source_repertoire_id) REFERENCES tb_saved_repertoires(repertoire_id) ON DELETE SET NULL;

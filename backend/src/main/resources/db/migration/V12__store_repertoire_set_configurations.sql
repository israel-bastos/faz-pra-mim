ALTER TABLE tb_repertoire_drafts DROP COLUMN duration_minutes;
ALTER TABLE tb_repertoire_drafts DROP COLUMN set_count;
ALTER TABLE tb_ai_repertoire_drafts DROP COLUMN duration_minutes;
ALTER TABLE tb_ai_repertoire_drafts DROP COLUMN set_count;
ALTER TABLE tb_saved_repertoires DROP COLUMN duration_minutes;
ALTER TABLE tb_saved_repertoires DROP COLUMN set_count;
ALTER TABLE tb_repertoire_occurrences DROP COLUMN duration_minutes;
ALTER TABLE tb_repertoire_occurrences DROP COLUMN set_count;

CREATE TABLE tb_repertoire_draft_sets (
    draft_id UUID NOT NULL REFERENCES tb_repertoire_drafts(draft_id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    set_number INTEGER NOT NULL CHECK (set_number BETWEEN 1 AND 3),
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes BETWEEN 1 AND 120),
    target_song_count INTEGER NOT NULL CHECK (target_song_count > 0),
    PRIMARY KEY (draft_id, position),
    UNIQUE (draft_id, set_number)
);

CREATE TABLE tb_ai_repertoire_draft_sets (
    draft_id UUID NOT NULL REFERENCES tb_ai_repertoire_drafts(draft_id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    set_number INTEGER NOT NULL CHECK (set_number BETWEEN 1 AND 3),
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes BETWEEN 1 AND 120),
    target_song_count INTEGER NOT NULL CHECK (target_song_count > 0),
    PRIMARY KEY (draft_id, position),
    UNIQUE (draft_id, set_number)
);

CREATE TABLE tb_saved_repertoire_sets (
    repertoire_id UUID NOT NULL REFERENCES tb_saved_repertoires(repertoire_id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    set_number INTEGER NOT NULL CHECK (set_number BETWEEN 1 AND 3),
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes BETWEEN 1 AND 120),
    target_song_count INTEGER NOT NULL CHECK (target_song_count > 0),
    PRIMARY KEY (repertoire_id, position),
    UNIQUE (repertoire_id, set_number)
);

CREATE TABLE tb_repertoire_occurrence_sets (
    occurrence_id UUID NOT NULL REFERENCES tb_repertoire_occurrences(occurrence_id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    set_number INTEGER NOT NULL CHECK (set_number BETWEEN 1 AND 3),
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes BETWEEN 1 AND 120),
    target_song_count INTEGER NOT NULL CHECK (target_song_count > 0),
    PRIMARY KEY (occurrence_id, position),
    UNIQUE (occurrence_id, set_number)
);

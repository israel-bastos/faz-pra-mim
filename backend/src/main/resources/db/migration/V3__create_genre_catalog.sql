CREATE TABLE tb_genres (
    genre_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL UNIQUE
);

INSERT INTO tb_genres (name) VALUES
    ('Pagode'),
    ('Rock'),
    ('Samba'),
    ('Sertanejo');

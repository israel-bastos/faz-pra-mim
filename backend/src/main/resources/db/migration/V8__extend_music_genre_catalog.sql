INSERT INTO tb_genres (name) VALUES ('MPB'), ('Pop Rock')
ON CONFLICT (name) DO NOTHING;

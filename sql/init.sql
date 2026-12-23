CREATE TABLE dw_movies (
    id BIGINT PRIMARY KEY,
    titulo VARCHAR(200) NOT NULL,
    genero VARCHAR(100) NOT NULL,
    ano INTEGER NOT NULL,
    pais VARCHAR(100) NOT NULL
);

CREATE TABLE dw_users (
    id BIGINT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    idade INTEGER NOT NULL,
    pais VARCHAR(100) NOT NULL
);

CREATE TABLE dw_ratings (
    id BIGINT PRIMARY KEY,
    filme_id BIGINT NOT NULL REFERENCES dw_movies(id),
    usuario_id BIGINT NOT NULL REFERENCES dw_users(id),
    nota INTEGER NOT NULL CHECK (nota BETWEEN 1 AND 5),
    data_avaliacao DATE NOT NULL
);

\copy dw_movies(id,titulo,genero,ano,pais) FROM '/data-lake/movies.csv' WITH CSV HEADER
\copy dw_users(id,nome,idade,pais) FROM '/data-lake/users.csv' WITH CSV HEADER
\copy dw_ratings(id,filme_id,usuario_id,nota,data_avaliacao) FROM '/data-lake/ratings.csv' WITH CSV HEADER

CREATE VIEW dm_top_filmes AS
SELECT m.titulo,
       m.genero,
       ROUND(AVG(r.nota)::numeric, 2) AS nota_media,
       COUNT(r.id) AS quantidade_avaliacoes
FROM dw_movies m
JOIN dw_ratings r ON r.filme_id = m.id
GROUP BY m.id, m.titulo, m.genero
ORDER BY nota_media DESC, quantidade_avaliacoes DESC;

CREATE VIEW dm_avaliacao_por_genero AS
SELECT m.genero,
       ROUND(AVG(r.nota)::numeric, 2) AS nota_media,
       COUNT(r.id) AS quantidade_avaliacoes
FROM dw_movies m
JOIN dw_ratings r ON r.filme_id = m.id
GROUP BY m.genero;

CREATE VIEW dm_avaliacao_por_faixa_etaria AS
SELECT CASE
           WHEN u.idade < 18 THEN 'Menor de 18'
           WHEN u.idade BETWEEN 18 AND 24 THEN '18-24'
           WHEN u.idade BETWEEN 25 AND 34 THEN '25-34'
           WHEN u.idade BETWEEN 35 AND 44 THEN '35-44'
           ELSE '45+'
       END AS faixa_etaria,
       ROUND(AVG(r.nota)::numeric, 2) AS nota_media
FROM dw_users u
JOIN dw_ratings r ON r.usuario_id = u.id
GROUP BY CASE
           WHEN u.idade < 18 THEN 'Menor de 18'
           WHEN u.idade BETWEEN 18 AND 24 THEN '18-24'
           WHEN u.idade BETWEEN 25 AND 34 THEN '25-34'
           WHEN u.idade BETWEEN 35 AND 44 THEN '35-44'
           ELSE '45+'
         END;

CREATE VIEW dm_avaliacoes_por_pais AS
SELECT u.pais,
       COUNT(r.id) AS quantidade_avaliacoes
FROM dw_users u
JOIN dw_ratings r ON r.usuario_id = u.id
GROUP BY u.pais;

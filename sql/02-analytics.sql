-- 5 filmes mais populares pelo número de avaliações
SELECT titulo, quantidade_avaliacoes
FROM dm_top_filmes
ORDER BY quantidade_avaliacoes DESC
LIMIT 5;

-- Gênero com melhor avaliação média
SELECT genero, nota_media
FROM dm_avaliacao_por_genero
ORDER BY nota_media DESC
LIMIT 1;

-- País que realizou mais avaliações
SELECT pais, quantidade_avaliacoes
FROM dm_avaliacoes_por_pais
ORDER BY quantidade_avaliacoes DESC
LIMIT 1;

-- Ranking completo do Data Mart
SELECT * FROM dm_top_filmes;

-- Avaliação média por faixa etária
SELECT * FROM dm_avaliacao_por_faixa_etaria
ORDER BY faixa_etaria;

package com.ada.movieflix;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class RepositoryTests {

    @Autowired
    private FilmeRepository filmeRepository;

    @Autowired
    private AvaliacaoRepository avaliacaoRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void deveSalvarFilme() {
        Filme filme = new Filme();
        filme.setTitulo("Central do Brasil");
        filme.setGenero("Drama");
        filme.setAno(1998);
        filme.setPais("Brasil");

        Filme salvo = filmeRepository.save(filme);

        assertNotNull(salvo.getId());
        assertEquals("Central do Brasil", salvo.getTitulo());
    }

    @Test
    void deveGerarIdsNovosEManterVinculoEntreFilmeEAvaliacao() {
        jdbcTemplate.update("INSERT INTO dw_movies (id, titulo, genero, ano, pais) VALUES (5, ?, ?, ?, ?)",
                "Filme do data lake", "Drama", 2000, "Brasil");
        jdbcTemplate.update("ALTER TABLE dw_movies ALTER COLUMN id RESTART WITH 6");
        jdbcTemplate.update("INSERT INTO dw_ratings (id, filme_id, usuario_id, nota, data_avaliacao) "
                + "VALUES (10, 5, 1, 4, ?)", LocalDate.of(2026, 10, 1));
        jdbcTemplate.update("ALTER TABLE dw_ratings ALTER COLUMN id RESTART WITH 11");

        Filme filmeNovo = new Filme();
        filmeNovo.setTitulo("Filme criado pela API");
        filmeNovo.setGenero("Ação");
        filmeNovo.setAno(2026);
        filmeNovo.setPais("Brasil");
        Filme filmeSalvo = filmeRepository.saveAndFlush(filmeNovo);

        Avaliacao avaliacaoNova = new Avaliacao();
        avaliacaoNova.setFilmeId(filmeSalvo.getId());
        avaliacaoNova.setUsuarioId(1L);
        avaliacaoNova.setNota(5);
        avaliacaoNova.setData(LocalDate.of(2026, 12, 25));
        Avaliacao avaliacaoSalva = avaliacaoRepository.saveAndFlush(avaliacaoNova);

        assertEquals(6L, filmeSalvo.getId());
        assertEquals(11L, avaliacaoSalva.getId());
        assertEquals(filmeSalvo.getId(), avaliacaoRepository.findById(avaliacaoSalva.getId())
                .orElseThrow().getFilmeId());
    }

    @Test
    void deveSalvarAvaliacao() {
        Avaliacao avaliacao = new Avaliacao();
        avaliacao.setFilmeId(1L);
        avaliacao.setUsuarioId(1L);
        avaliacao.setNota(5);
        avaliacao.setData(LocalDate.of(2026, 10, 1));

        Avaliacao salva = avaliacaoRepository.save(avaliacao);

        assertNotNull(salva.getId());
        assertEquals(5, salva.getNota());
    }
}

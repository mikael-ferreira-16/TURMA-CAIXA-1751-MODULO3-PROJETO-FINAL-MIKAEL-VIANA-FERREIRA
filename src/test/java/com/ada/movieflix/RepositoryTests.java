package com.ada.movieflix;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DataJpaTest
@ActiveProfiles("test")
class RepositoryTests {

    @Autowired
    private FilmeRepository filmeRepository;

    @Autowired
    private AvaliacaoRepository avaliacaoRepository;

    @Test
    void deveSalvarFilme() {
        Filme filme = new Filme();
        filme.setTitulo("Central do Brasil");
        filme.setGenero("Drama");
        filme.setAno(1998);

        Filme salvo = filmeRepository.save(filme);

        assertNotNull(salvo.getId());
        assertEquals("Central do Brasil", salvo.getTitulo());
    }

    @Test
    void deveSalvarAvaliacao() {
        Avaliacao avaliacao = new Avaliacao();
        avaliacao.setFilmeId(1L);
        avaliacao.setUsuario("Ana");
        avaliacao.setNota(5);
        avaliacao.setData(LocalDate.of(2026, 10, 1));

        Avaliacao salva = avaliacaoRepository.save(avaliacao);

        assertNotNull(salva.getId());
        assertEquals(5, salva.getNota());
    }
}

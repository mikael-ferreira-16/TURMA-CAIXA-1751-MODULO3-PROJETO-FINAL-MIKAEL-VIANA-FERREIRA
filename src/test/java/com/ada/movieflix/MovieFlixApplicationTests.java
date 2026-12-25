package com.ada.movieflix;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MovieFlixApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private FilmeRepository filmeRepository;

    @Autowired
    private AvaliacaoRepository avaliacaoRepository;

    @Test
    void contextLoads() {
        assertNotNull(filmeRepository);
        assertNotNull(avaliacaoRepository);
    }

    @Test
    @Transactional
    void apiLeFilmesImportadosEGeraIdsSemColisao() throws Exception {
        jdbcTemplate.update("INSERT INTO dw_users (id, nome, idade, pais) VALUES (1, ?, ?, ?)",
                "Usuário importado", 30, "Brasil");
        jdbcTemplate.update("INSERT INTO dw_movies (id, titulo, genero, ano, pais) VALUES (5, ?, ?, ?, ?)",
                "Filme importado", "Drama", 2000, "Brasil");
        jdbcTemplate.update("ALTER TABLE dw_movies ALTER COLUMN id RESTART WITH 6");
        jdbcTemplate.update("INSERT INTO dw_ratings (id, filme_id, usuario_id, nota, data_avaliacao) "
                + "VALUES (10, 5, 1, 4, DATE '2026-10-01')");
        jdbcTemplate.update("ALTER TABLE dw_ratings ALTER COLUMN id RESTART WITH 11");

        String filmesJson = mockMvc.perform(get("/filmes"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode filmes = objectMapper.readTree(filmesJson);
        assertEquals("Filme importado", filmes.get(0).get("titulo").asText());

        String novoFilmeJson = """
                {"id":999,"titulo":"Filme de integração","genero":"Ação","ano":2026,"pais":"Brasil"}
                """;
        String filmeCriadoJson = mockMvc.perform(post("/filmes")
                        .contentType("application/json").content(novoFilmeJson))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode filmeCriado = objectMapper.readTree(filmeCriadoJson);
        long filmeId = filmeCriado.get("id").asLong();
        assertEquals(6L, filmeId);

        String avaliacaoJson = """
                {"id":999,"filmeId":%d,"usuarioId":1,"nota":5,"data":"2026-12-25"}
                """.formatted(filmeId);
        String avaliacaoCriadaJson = mockMvc.perform(post("/avaliacoes")
                        .contentType("application/json").content(avaliacaoJson))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode avaliacaoCriada = objectMapper.readTree(avaliacaoCriadaJson);
        assertEquals(11L, avaliacaoCriada.get("id").asLong());
        assertEquals(filmeId, avaliacaoCriada.get("filmeId").asLong());

        mockMvc.perform(get("/avaliacoes"))
                .andExpect(status().isOk());
    }

    @Test
    void rejeitaAvaliacaoQuandoFilmeNaoExiste() throws Exception {
        String avaliacaoJson = """
                {"filmeId":999999,"usuarioId":1,"nota":5,"data":"2026-12-25"}
                """;

        mockMvc.perform(post("/avaliacoes")
                        .contentType("application/json").content(avaliacaoJson))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void rejeitaAvaliacaoQuandoUsuarioNaoExiste() throws Exception {
        jdbcTemplate.update("INSERT INTO dw_movies (titulo, genero, ano, pais) VALUES (?, ?, ?, ?)",
                "Filme válido", "Drama", 2020, "Brasil");
        Long filmeId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM dw_movies", Long.class);

        String avaliacaoJson = """
                {"filmeId":%d,"usuarioId":999999,"nota":5,"data":"2026-12-25"}
                """.formatted(filmeId);

        mockMvc.perform(post("/avaliacoes")
                        .contentType("application/json").content(avaliacaoJson))
                .andExpect(status().isNotFound());
    }
}

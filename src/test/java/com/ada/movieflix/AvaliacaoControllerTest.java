package com.ada.movieflix;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AvaliacaoControllerTest {

    @Mock
    private AvaliacaoRepository avaliacaoRepository;

    @Mock
    private FilmeRepository filmeRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private AvaliacaoController controller;

    @Test
    void rejeitaAvaliacaoQuandoUsuarioNaoExisteSemPersistir() {
        Avaliacao avaliacao = new Avaliacao();
        avaliacao.setFilmeId(42L);
        avaliacao.setUsuarioId(999L);
        avaliacao.setNota(5);

        when(filmeRepository.existsById(42L)).thenReturn(true);
        when(usuarioRepository.existsById(999L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> controller.criar(avaliacao));

        assertEquals(404, exception.getStatusCode().value());
        verify(avaliacaoRepository, never()).save(avaliacao);
    }
}

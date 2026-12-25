package com.ada.movieflix;

import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/avaliacoes")
public class AvaliacaoController {

    private final AvaliacaoRepository repo;
    private final FilmeRepository filmeRepository;
    private final UsuarioRepository usuarioRepository;

    public AvaliacaoController(AvaliacaoRepository repo, FilmeRepository filmeRepository,
            UsuarioRepository usuarioRepository) {
        this.repo = repo;
        this.filmeRepository = filmeRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public List<Avaliacao> listar() {
        return repo.findAll();
    }

    @PostMapping
    public Avaliacao criar(@RequestBody Avaliacao avaliacao) {
        if (avaliacao.getNota() == null || avaliacao.getNota() < 1 || avaliacao.getNota() > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A nota deve estar entre 1 e 5.");
        }
        if (avaliacao.getFilmeId() == null || avaliacao.getUsuarioId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "O filmeId e o usuarioId são obrigatórios.");
        }
        if (!filmeRepository.existsById(avaliacao.getFilmeId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Filme não encontrado: " + avaliacao.getFilmeId());
        }
        if (!usuarioRepository.existsById(avaliacao.getUsuarioId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Usuário não encontrado: " + avaliacao.getUsuarioId());
        }
        if (avaliacao.getData() == null) {
            avaliacao.setData(LocalDate.now());
        }
        avaliacao.setId(null);
        return repo.save(avaliacao);
    }
}

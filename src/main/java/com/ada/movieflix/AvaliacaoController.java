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

    public AvaliacaoController(AvaliacaoRepository repo) {
        this.repo = repo;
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
        if (avaliacao.getFilmeId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O filmeId é obrigatório.");
        }
        if (avaliacao.getData() == null) {
            avaliacao.setData(LocalDate.now());
        }
        return repo.save(avaliacao);
    }
}

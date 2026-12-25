package com.ada.movieflix;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/filmes")
public class FilmeController {

    private final FilmeRepository repo;

    public FilmeController(FilmeRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Filme> listar() {
        return repo.findAll();
    }

    @PostMapping
    public Filme criar(@RequestBody Filme filme) {
        if (filme.getTitulo() == null || filme.getGenero() == null
                || filme.getAno() == null || filme.getPais() == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "titulo, genero, ano e pais são obrigatórios.");
        }
        filme.setId(null);
        return repo.save(filme);
    }
}

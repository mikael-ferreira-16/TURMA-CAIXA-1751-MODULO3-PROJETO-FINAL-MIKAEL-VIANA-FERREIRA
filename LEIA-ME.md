# movieflix (material extra do Projeto Final) - Spring Boot + PostgreSQL + Nginx com Docker Compose

1. Gere o projeto em https://start.spring.io
   - Maven | Java 21 | Group: com.ada | Artifact: movieflix | Package: com.ada.movieflix
   - Dependencies: Spring Web, Spring Data JPA, PostgreSQL Driver, Spring Boot Actuator
2. Copie os arquivos desta pasta para o projeto (mesma estrutura de diretórios).
   Use o Dockerfile de aula-02-servidores/exemplos/aula02-hello-spring.
3. docker compose up -d --build
4. Teste:
   curl -X POST localhost:8080/filmes -H 'Content-Type: application/json' \
        -d '{"titulo":"Central do Brasil","genero":"Drama","ano":1998}'
   curl localhost:8080/filmes
5. docker compose down      (dados ficam no volume)
   docker compose down -v   (apaga o volume - dados somem)
6. Escala: docker compose up -d --scale app=3 && docker compose restart proxy

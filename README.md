# MovieFlix

Projeto final da disciplina, implementado com Spring Boot, PostgreSQL, Nginx e Docker Compose.

## Arquitetura

```mermaid
flowchart LR
    Usuario -->|HTTP :8080| Nginx
    Nginx --> SpringBoot
    SpringBoot --> PostgreSQL
    CSV[CSV no Data Lake] -->|Carga inicial| PostgreSQL
    PostgreSQL -->|Views| DataMart
```

## Funcionalidades

- Cadastro de filmes.
- Listagem de filmes.
- Cadastro de avaliações com nota de 1 a 5.
- Listagem de avaliações.
- Health check em `/actuator/health`.

## Executar localmente quando o Docker estiver disponível

```bash
docker compose up -d --build
```

A API ficará disponível em `http://localhost:8080`.

### Exemplos

Cadastrar filme:

```bash
curl -X POST http://localhost:8080/filmes \
  -H "Content-Type: application/json" \
  -d '{"titulo":"Central do Brasil","genero":"Drama","ano":1998}'
```

Cadastrar avaliação:

```bash
curl -X POST http://localhost:8080/avaliacoes \
  -H "Content-Type: application/json" \
  -d '{"filmeId":1,"usuario":"Ana","nota":5}'
```

Listar:

```bash
curl http://localhost:8080/filmes
curl http://localhost:8080/avaliacoes
curl http://localhost:8080/actuator/health
```

## Testar sem Docker

```bash
mvn -B verify
```

Os testes usam H2 em memória e passaram no ambiente atual.

## Data Lake

Os arquivos CSV ficam em `data-lake/`:

- `movies.csv`
- `users.csv`
- `ratings.csv`

## Data Warehouse

O PostgreSQL cria as tabelas `dw_movies`, `dw_users` e `dw_ratings` a partir dos CSVs pelo script `sql/init.sql`.

## Data Mart

O script cria as views:

- `dm_top_filmes`
- `dm_avaliacao_por_genero`
- `dm_avaliacao_por_faixa_etaria`
- `dm_avaliacoes_por_pais`

As consultas de demonstração estão em `sql/analytics.sql`.

## CI/CD

O workflow `.github/workflows/ci-cd.yml` executa:

1. Testes Maven/JUnit.
2. Build da imagem Docker.
3. Smoke test do health check.
4. Push para o Docker Hub na branch `main`.

Configure no GitHub:

- `DOCKERHUB_USER`
- `DOCKERHUB_TOKEN`

## Limitações da máquina atual

Docker não está instalado ou não está disponível no terminal. Portanto, nesta máquina não foi possível executar o build da imagem, o Compose, o PostgreSQL em contêiner ou o smoke test via Docker. Todos esses recursos estão configurados nos arquivos do projeto e serão executados pelo GitHub Actions ou em uma máquina com Docker Desktop.

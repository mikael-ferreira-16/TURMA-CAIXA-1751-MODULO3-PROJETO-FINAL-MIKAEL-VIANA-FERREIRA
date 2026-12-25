# MovieFlix

API para cadastro de filmes e avaliações, com dados de origem em CSV, PostgreSQL e Nginx. O projeto usa Spring Boot e Docker Compose.

## Arquitetura

```mermaid
flowchart LR
    CSV[Data Lake: CSVs] -->|carga inicial| PG[PostgreSQL: Data Warehouse]
    PG -->|views e consultas| DM[Data Marts]
    Cliente -->|HTTP :8080| Nginx
    Nginx -->|proxy reverso| App[Spring Boot API]
    App -->|JPA| PG
```

## 1. Aplicação: filmes e avaliações

A API oferece:

- `GET /filmes` e `POST /filmes`
- `GET /avaliacoes` e `POST /avaliacoes`
- `GET /actuator/health`

Ao criar um filme, informe `titulo`, `genero`, `ano` e `pais`. Ao criar uma avaliação, informe IDs existentes de filme e usuário, além de `nota` entre 1 e 5.

## 2. Docker Compose e Nginx

Inicie os serviços na raiz do projeto:

```powershell
docker compose up --pull always --build -d
docker compose ps --all
```

Acesse a API em `http://localhost:8080`. O Nginx publica a porta `8080` e encaminha as requisições para o serviço `app`; o PostgreSQL fica na rede interna do Compose.

Exemplos de verificação:

```powershell
curl.exe http://localhost:8080/actuator/health
curl.exe http://localhost:8080/filmes
curl.exe http://localhost:8080/avaliacoes
```

## 3. GitHub Actions e Docker Hub

O workflow `.github/workflows/ci-cd.yml` roda em push para `main` e em pull request. Ele separa testes unitários e testes de integração com PostgreSQL; depois constrói a imagem e faz smoke test. Em push para `main`, publica a imagem no Docker Hub.

Imagem publicada: [`mikaelferreira/movieflix`](https://hub.docker.com/r/mikaelferreira/movieflix).

Para publicar, configure os secrets `DOCKERHUB_USER` e `DOCKERHUB_TOKEN` nas configurações do repositório GitHub. `DOCKERHUB_USER` deve corresponder ao namespace do Docker Hub que contém a imagem.

## 4. Data Lake → Data Warehouse → Data Mart

### Data Lake

Os arquivos fonte ficam em `data-lake/`:

- `movies.csv`
- `users.csv`
- `ratings.csv`

### Data Warehouse

Na primeira inicialização do volume PostgreSQL, `sql/01-init.sql` cria e carrega as tabelas `dw_movies`, `dw_users` e `dw_ratings`. As relações de avaliações apontam para os filmes e usuários carregados.

### Data Mart e IDs

O mesmo script cria as views:

- `dm_top_filmes`: filmes ordenados por quantidade de avaliações, depois média e título.
- `dm_avaliacao_por_genero`: média e quantidade de avaliações por gênero.
- `dm_avaliacao_por_faixa_etaria`: média agrupada por idade.
- `dm_avaliacoes_por_pais`: quantidade de avaliações por país.

`sql/02-analytics.sql` contém as consultas de negócio. O serviço `db-init` executa `sql/03-online-sequences.sql` para alinhar os IDs gerados pela API aos IDs já importados; o serviço `app` aguarda essa etapa.

> Os scripts `01-init.sql` e `02-analytics.sql` são executados automaticamente somente quando o volume do banco é inicializado pela primeira vez. Reiniciar os containers preservando o volume não recarrega os CSVs.

## 5. Consultas de negócio

Execute as consultas de demonstração dentro do container PostgreSQL:

```powershell
docker compose exec -T db psql -U movieflix -d movieflix -v ON_ERROR_STOP=1 -f /docker-entrypoint-initdb.d/02-analytics.sql
```

O script responde a perguntas como:

- Quais filmes receberam mais avaliações?
- Qual gênero tem a maior média de notas?
- Qual país registrou mais avaliações?
- Como variam as médias por faixa etária?

Para conferir as tabelas carregadas:

```powershell
docker compose exec -T db psql -U movieflix -d movieflix -c "SELECT 'dw_movies' AS tabela, COUNT(*) AS linhas FROM dw_movies UNION ALL SELECT 'dw_users', COUNT(*) FROM dw_users UNION ALL SELECT 'dw_ratings', COUNT(*) FROM dw_ratings;"
```

## 6. Testes automatizados

O workflow executa o teste unitário do controller e os testes HTTP/repositório contra PostgreSQL. Para executar a suíte localmente, use um banco temporário, nunca um banco com dados importantes. Os testes de integração criam o próprio schema.

O banco Compose mantém os dados no volume `pgdata`. **Não use `docker compose down -v` se quiser preservar esses dados**, pois esse comando remove o volume.

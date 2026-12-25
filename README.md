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

## Fluxo Data Lake → Data Warehouse → Data Mart

O fluxo tem três etapas, executadas pelo PostgreSQL na primeira inicialização do volume:

1. **Data Lake:** os arquivos-fonte ficam em `data-lake/` (`movies.csv`, `users.csv` e `ratings.csv`). O Compose monta essa pasta como somente leitura em `/data-lake` dentro do container `db`.
2. **Data Warehouse:** `sql/01-init.sql` cria `dw_movies`, `dw_users` e `dw_ratings`, importa cada CSV usando `\copy` e preserva os IDs de origem. As chaves estrangeiras das avaliações apontam para filmes e usuários.
3. **Data Mart:** o mesmo script cria as views `dm_top_filmes`, `dm_avaliacao_por_genero`, `dm_avaliacao_por_faixa_etaria` e `dm_avaliacoes_por_pais`. O ranking de popularidade prioriza quantidade de avaliações, depois nota média e título para desempate. Em seguida, `sql/02-analytics.sql` consulta essas views e mostra exemplos de análises.
4. **IDs para a camada online:** o container `db-init` executa `sql/03-online-sequences.sql` depois que o PostgreSQL fica saudável. Esse script cria/ajusta as identidades e posiciona as sequências depois dos IDs importados. O serviço `app` só inicia após `db-init` terminar com sucesso.

A inicialização de `sql/01-init.sql` e `sql/02-analytics.sql` é feita pelo entrypoint oficial da imagem PostgreSQL, que processa os arquivos em `/docker-entrypoint-initdb.d/` em ordem alfabética. Esses scripts de inicialização **só rodam quando o diretório de dados do PostgreSQL está vazio**. Reiniciar containers preservando o volume não importa os CSVs novamente; isso evita duplicações e preserva os dados já armazenados.

## Pré-requisitos

- Docker Desktop em execução.
- PowerShell aberto na pasta do projeto, onde estão `compose.yaml`, `Dockerfile` e `data-lake/`.

## Subir a aplicação e conferir a inicialização

```powershell
docker compose up --pull always --build -d
docker compose ps --all
docker compose logs --no-color db db-init app
```

Verifique que `db` está `healthy`, `db-init` terminou com código `0` e `app` está `Up`. Para acompanhar o motivo de uma falha de inicialização, examine os logs dos serviços com `docker compose logs --no-color db db-init app`.

## Testar cada etapa do fluxo

Execute os comandos a seguir no PowerShell, na pasta do projeto. Os comandos são somente de leitura e não apagam dados.

### 1. Conferir os arquivos no Data Lake

```powershell
Get-ChildItem .\data-lake
Get-Content .\data-lake\movies.csv -TotalCount 3
Get-Content .\data-lake\users.csv -TotalCount 3
Get-Content .\data-lake\ratings.csv -TotalCount 3
```

Confira os cabeçalhos e algumas linhas dos CSVs; a carga espera arquivos com esses nomes e colunas compatíveis com `sql/01-init.sql`.

### 2. Conferir a carga no Data Warehouse

```powershell
docker compose exec -T db psql -U movieflix -d movieflix -c "SELECT 'dw_movies' AS tabela, COUNT(*) AS linhas FROM dw_movies UNION ALL SELECT 'dw_users', COUNT(*) FROM dw_users UNION ALL SELECT 'dw_ratings', COUNT(*) FROM dw_ratings;"
```

Para examinar exemplos de linhas importadas:

```powershell
docker compose exec -T db psql -U movieflix -d movieflix -c "SELECT * FROM dw_movies ORDER BY id LIMIT 5;"
docker compose exec -T db psql -U movieflix -d movieflix -c "SELECT * FROM dw_users ORDER BY id LIMIT 5;"
docker compose exec -T db psql -U movieflix -d movieflix -c "SELECT * FROM dw_ratings ORDER BY id LIMIT 5;"
```

As contagens devem corresponder às linhas de dados nos CSVs, sem incluir o cabeçalho.

### 3. Conferir as views do Data Mart

```powershell
docker compose exec -T db psql -U movieflix -d movieflix -c "SELECT table_name FROM information_schema.views WHERE table_schema = 'public' ORDER BY table_name;"
docker compose exec -T db psql -U movieflix -d movieflix -c "SELECT * FROM dm_top_filmes;"
docker compose exec -T db psql -U movieflix -d movieflix -c "SELECT * FROM dm_avaliacao_por_genero ORDER BY nota_media DESC;"
docker compose exec -T db psql -U movieflix -d movieflix -c "SELECT * FROM dm_avaliacao_por_faixa_etaria ORDER BY faixa_etaria;"
docker compose exec -T db psql -U movieflix -d movieflix -c "SELECT * FROM dm_avaliacoes_por_pais ORDER BY quantidade_avaliacoes DESC;"
```

A lista de views deve conter as quatro views `dm_*` descritas acima. Para executar todas as consultas de demonstração em sequência:

```powershell
docker compose exec -T db psql -U movieflix -d movieflix -v ON_ERROR_STOP=1 -f /docker-entrypoint-initdb.d/02-analytics.sql
```

### 4. Conferir as sequências usadas pela camada online

```powershell
docker compose exec -T db psql -U movieflix -d movieflix -c "SELECT pg_get_serial_sequence('dw_movies','id') AS sequencia_filmes, pg_get_serial_sequence('dw_users','id') AS sequencia_usuarios, pg_get_serial_sequence('dw_ratings','id') AS sequencia_avaliacoes;"
docker compose exec -T db psql -U movieflix -d movieflix -c "SELECT (SELECT MAX(id) FROM dw_movies) AS maior_id_filme, (SELECT last_value FROM dw_movies_id_seq) AS sequencia_filme, (SELECT MAX(id) FROM dw_ratings) AS maior_id_avaliacao, (SELECT last_value FROM dw_ratings_id_seq) AS sequencia_avaliacao;"
```

A sequência de cada tabela deve estar sincronizada com o maior ID importado. O próximo registro gerado recebe um ID acima do maior ID utilizado.

## Testar a camada online

A API fica disponível através do Nginx em `http://localhost:8080`.

Listar os filmes e avaliações importados:

```powershell
curl.exe http://localhost:8080/filmes
curl.exe http://localhost:8080/avaliacoes
curl.exe http://localhost:8080/actuator/health
```

Criar um filme. Todos os campos da tabela de destino são necessários; o ID é gerado pelo banco:

```powershell
curl.exe -X POST http://localhost:8080/filmes -H "Content-Type: application/json" -d '{"titulo":"Filme de teste","genero":"Drama","ano":2026,"pais":"Brasil"}'
```

Criar uma avaliação usando um `filmeId` listado em `/filmes` e um `usuarioId` listado em `dw_users`/`ratings.csv`:

```powershell
curl.exe -X POST http://localhost:8080/avaliacoes -H "Content-Type: application/json" -d '{"filmeId":1,"usuarioId":1,"nota":5,"data":"2026-12-25"}'
```

A aplicação rejeita avaliações com filme ou usuário inexistente e notas fora do intervalo permitido. Use IDs que realmente existam no banco; não presuma que sejam `1` se os CSVs forem diferentes.

## Recarregar os dados em um ambiente local descartável

Os scripts `01-init.sql` e `02-analytics.sql` não rodam novamente enquanto o volume `pgdata` já contém um banco inicializado. Se quiser testar uma importação realmente limpa, primeiro confirme que está no ambiente local de desenvolvimento e que não precisa dos dados persistidos. O comando abaixo remove containers **e o volume `pgdata`, apagando todos os dados locais desse projeto**:

```powershell
docker compose down -v
docker compose up --pull always --build -d
docker compose ps --all
docker compose logs --no-color db db-init app
```

Depois, repita as consultas de contagem e de views acima. Não use `down -v` em um ambiente que contenha dados que deseja preservar.

## Testes automatizados

A suíte usa PostgreSQL para os testes HTTP e de repositório; o teste unitário do controller não precisa de banco. Para rodar localmente sem tocar no banco persistente do Compose, crie um PostgreSQL temporário isolado:

```powershell
$testDb = "movieflix-test-local"
docker rm -f $testDb 2>$null
docker run -d --name $testDb -e POSTGRES_DB=movieflix -e POSTGRES_USER=movieflix -e POSTGRES_PASSWORD=movieflix -p 55432:5432 postgres:16
for ($i = 0; $i -lt 30; $i++) {
    docker exec $testDb pg_isready -U movieflix -d movieflix
    if ($LASTEXITCODE -eq 0) { break }
    Start-Sleep -Seconds 2
}
docker run --rm --network host -v "${PWD}:/workspace" -w /workspace -e DB_URL=jdbc:postgresql://127.0.0.1:55432/movieflix -e DB_USER=movieflix -e DB_PASSWORD=movieflix maven:3.9.9-eclipse-temurin-21 mvn -B test
$testExitCode = $LASTEXITCODE
docker rm -f $testDb
if ($testExitCode -ne 0) { throw "A suíte Maven falhou com código $testExitCode" }
```

Esse banco temporário começa vazio e os testes criam seu próprio schema. O comando final remove apenas o container de teste; não remove o volume `pgdata` do Compose.

Para executar somente a categoria de integração contra PostgreSQL:

```powershell
docker run --rm --network host -v "${PWD}:/workspace" -w /workspace -e DB_URL=jdbc:postgresql://127.0.0.1:55432/movieflix -e DB_USER=movieflix -e DB_PASSWORD=movieflix maven:3.9.9-eclipse-temurin-21 mvn -B "-Dtest=MovieFlixApplicationTests,RepositoryTests" test
```

Os testes de integração configuram o schema com Hibernate no banco indicado. Use um banco de teste descartável, nunca um banco com dados importantes. Para o teste unitário separado:

```powershell
docker run --rm -v "${PWD}:/workspace" -w /workspace maven:3.9.9-eclipse-temurin-21 mvn -B -Dtest=AvaliacaoControllerTest test
```

## CI/CD no GitHub Actions

O workflow está em `.github/workflows/ci-cd.yml` e executa:

1. Testes unitários do controller.
2. Testes HTTP e de repositório usando PostgreSQL.
3. Build da imagem da aplicação.
4. Preparação do PostgreSQL e smoke test da aplicação.
5. Login e publicação da imagem no Docker Hub apenas na branch `main`.

Para publicar a imagem, configure os secrets `DOCKERHUB_USER` e `DOCKERHUB_TOKEN` nas configurações do repositório GitHub. `DOCKERHUB_USER` define o namespace de destino; neste projeto, a imagem publicada está em `https://hub.docker.com/r/mikaelferreira/movieflix`. Pull requests executam os testes e o build; a publicação só é executada em `main`.

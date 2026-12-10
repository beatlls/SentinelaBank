# SentinelaBank

## Deploy no Render

O `Dockerfile` da raiz sobe Spring Boot e FastAPI na mesma imagem. O Spring atende a porta `PORT` do Render e serve o Swagger, o portal do analista e o SenSen. A API Python treina o modelo na inicialização e atende apenas em `127.0.0.1:8000`, dentro do contêiner. O PostgreSQL gerenciado mantém os dados quando o Web Service reinicia ou recebe um novo deploy.

### Web Service existente

1. Crie um **Render Postgres** no mesmo workspace e na mesma região do Web Service. Prefira um plano pago para manter o banco ativo após o período de avaliação.
2. No banco, abra **Connect** e copie a **Internal Database URL**. No Web Service, salve essa URL em **Environment** com o nome `DATABASE_URL`. Caso tenha definido `SPRING_DATASOURCE_URL` antes, remova essa variável para usar a URL do Render.
3. Mantenha `GROQ_API_KEY` e `SENTINELA_JWT_SECRET`. Para cadastrar o primeiro analista no banco novo, configure também `SENTINELA_ANALISTA_BOOTSTRAP_KEY`.
4. Envie as mudanças ao GitHub, faça o deploy e confira `/saude` e `/swagger-ui/index.html` no endereço público. Use o grupo **Analistas** para cadastrar o primeiro analista e acesse o portal em `/analista/login.html`.

Se preferir provisionar via **Blueprint**, o `render.yaml` cria o Web Service no plano pago `1c-2g` e um PostgreSQL 17 no plano pago `0.1c-256mb`. O Blueprint injeta a URL interna em `DATABASE_URL` e solicita as chaves do passo 3.

O PostgreSQL novo começa vazio. Preserve os arquivos ou o disco do banco anterior caso precise migrar esses dados.

### Executar a imagem localmente

Crie um arquivo local `postgres.env` com `POSTGRES_PASSWORD` e um arquivo `.env` com as chaves do passo 3. No `.env`, inclua `SPRING_DATASOURCE_URL=jdbc:postgresql://sentinela-db:5432/sentinelabank`, `SPRING_DATASOURCE_USERNAME=sentinela` e `SPRING_DATASOURCE_PASSWORD` com a senha do `postgres.env`. Execute na raiz do projeto.

```powershell
docker network create sentinela-local
docker volume create sentinelabank-postgres
docker run -d --name sentinela-db --network sentinela-local --env-file postgres.env -e POSTGRES_USER=sentinela -e POSTGRES_DB=sentinelabank -p 127.0.0.1:5432:5432 -v sentinelabank-postgres:/var/lib/postgresql/data postgres:17
docker build -t sentinelabank .
docker run --rm --name sentinelabank --network sentinela-local --env-file .env -p 8081:10000 sentinelabank
```

Abra [http://localhost:8081/saude](http://localhost:8081/saude), o [Swagger](http://localhost:8081/swagger-ui/index.html) e o [portal do analista](http://localhost:8081/analista/login.html). Para verificar a integração com o ML, registre uma venda e confira em `GET /transacoes/{id}` se a origem passa para `MODELO`. Para verificar o SenSen, envie uma mensagem autenticada em `POST /chat`.

## Cadastro e autenticação

Defina `SENTINELA_JWT_SECRET` com uma chave aleatória de pelo menos 32 bytes codificada em Base64.
Para gerar a chave e iniciar a aplicação localmente no PowerShell:

```powershell
$env:SENTINELA_JWT_SECRET = [Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
.\mvnw.cmd spring-boot:run
```

No ambiente de deploy, configure uma chave persistente nas variáveis de ambiente do serviço. Trocar a chave invalida os tokens já emitidos.

- `POST /lojistas` cadastra o lojista e a conta comercial e retorna `201 Created`.
- Cada CPF ou CNPJ identifica uma única conta comercial. O cadastro e a atualização retornam `409 Conflict` quando o documento já pertence a outra conta, mesmo que tenha sido enviado com outra máscara.
- `POST /auth/login` recebe JSON com `email` e `senha`. Use o campo `dados.token` da resposta no cabeçalho `Authorization: Bearer <token>`. O token expira em 15 minutos.
- `GET /contas/minha` consulta a conta do lojista autenticado. `PUT /contas/minha` atualiza nome do estabelecimento e documento.
- Analistas podem listar, consultar, ativar e desativar contas. A consulta por ID também está disponível ao titular da conta.

### Cadastro de analistas

`POST /analistas` recebe `nome`, `email` e `senha`. A senha deve ter pelo menos 12 caracteres e no máximo 72 bytes em UTF-8. A API cria um usuário com perfil `ANALISTA` e sem conta comercial. Para cadastrar outros analistas, use o JWT de um analista ativo.

Em um banco novo, gere uma chave aleatória de pelo menos 32 bytes em Base64, diferente da chave JWT, e configure-a em `SENTINELA_ANALISTA_BOOTSTRAP_KEY` antes de iniciar a aplicação. Envie essa chave no cabeçalho `X-Chave-Provisionamento` da chamada a `POST /analistas`, com o cabeçalho `Authorization` omitido. No Swagger, selecione o grupo **Analistas** e use **Authorize** com `provisionamentoAnalista`. A chave só autoriza a criação do primeiro analista. Depois, remova a variável do ambiente.

### Banco local

Ao executar o Spring diretamente, o endereço padrão é `jdbc:postgresql://localhost:5432/sentinelabank` com usuário `sentinela`. Defina `SPRING_DATASOURCE_PASSWORD` com a senha local. Para outro endereço ou usuário, defina também `SPRING_DATASOURCE_URL` e `SPRING_DATASOURCE_USERNAME`.

Os testes de integração usam o banco local `sentinelabank_teste` e criam um schema temporário por contexto Spring. Com o PostgreSQL Docker acima em execução, crie esse banco e defina `TEST_DB_PASSWORD` com a senha local antes de rodar os testes. Se necessário, ajuste `TEST_DB_URL` e `TEST_DB_USER`.

```powershell
docker exec sentinela-db createdb -U sentinela sentinelabank_teste
$env:TEST_DB_PASSWORD = 'senha-do-banco-local'
.\mvnw.cmd test
```

No [Swagger UI](http://localhost:8081/swagger-ui/index.html), use o grupo **Autenticação** para fazer login e o botão **Authorize** nos grupos protegidos para informar o JWT.

## Respostas da API

Uma resposta de sucesso contém `status`, `mensagem` e `dados`. O campo `dados` contém o objeto ou a lista retornada pelo endpoint. Erros usam o status HTTP correspondente e um corpo como `{"message":"Informe um e-mail válido."}`. Quando vários campos falham na validação, a resposta traz a primeira mensagem.

## Transações, indicadores e investigações

Com o ML habilitado, novas vendas são registradas como `PENDENTE_CLASSIFICACAO` e processadas em segundo plano. Consulte `GET /transacoes/{id}` para ver o resultado. A indisponibilidade do Python mantém a venda pendente, com novas tentativas. Investigações iniciadas recebem um `riscoAutomatico` separado do parecer humano quando as vendas vinculadas estiverem classificadas. Veja a [configuração do serviço Python](ml/README.md).

| Rota | Uso |
| --- | --- |
| `GET /transacoes` | Listagem do analista. Aceita `contaIds` separados por vírgula. |
| `GET /transacoes/conta/{contaId}` | Histórico de uma conta, acessível ao titular e aos analistas. |
| `POST /transacoes/conta/{contaId}/importar` | Importação CSV pelo titular ou por um analista. A conta precisa estar ativa. |
| `GET /dashboards/meu` | Indicadores do próprio estabelecimento para o lojista. |
| `GET /dashboards/conjunto?contaIds=1,2` | Indicadores consolidados e padrões de pelo menos duas contas distintas para analistas. |
| `POST /investigacoes` | Abre uma investigação com `titulo`, `descricao` e ao menos um ID em `transacaoIds`. |
| `GET /investigacoes` e `GET /investigacoes/{id}` | Histórico e detalhes para analistas. |
| `PATCH /investigacoes/{id}/iniciar` e `PATCH /investigacoes/{id}/concluir` | Transições feitas pelo analista responsável. A conclusão exige `parecer` e `golpeConfirmado`. Vendas vinculadas em `EM_ANALISE` passam a `BLOQUEADA` se a decisão for `true` ou a `LIBERADA` se for `false`. |
| `GET /investigacoes/{id}/relatorio` | Download JSON da investigação e das transações associadas, para analistas. |

As listagens de transações aceitam `inicio` e `fim` como data e hora ISO, além de `classificacao` e `status`. Os dashboards aceitam `inicio` e `fim` como datas inclusivas (`AAAA-MM-DD`) e retornam a série diária para o gráfico. A proporção é o número de suspeitas dividido pelo total de transações. A regra de análise conjunta sinaliza o mesmo identificador de cartão em transações suspeitas de duas ou mais contas selecionadas. O parecer da investigação fica separado da classificação e do score da transação.

Para importar, envie o arquivo no campo multipart `arquivo`. Use CSV UTF-8 separado por vírgula, com cabeçalho e uma transação por linha. O limite é de 500 transações e 1 MiB. Se uma linha for rejeitada, o lote é revertido.

```csv
identificadorExterno,valor,dataHora,formaPagamento,identificadorCartao
venda-001,125.90,2026-12-08T14:30:00,PIX,
venda-002,5200.00,2026-12-08T15:00:00,CREDITO,cartao-teste-001
```

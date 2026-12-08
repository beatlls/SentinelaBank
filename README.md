# SentinelaBank

## Cadastro e autenticação

Defina `SENTINELA_JWT_SECRET` com uma chave aleatória de pelo menos 32 bytes codificada em Base64.
Para gerar a chave e iniciar a aplicação localmente no PowerShell:

```powershell
$env:SENTINELA_JWT_SECRET = [Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
.\mvnw.cmd spring-boot:run
```

No ambiente de deploy, configure uma chave persistente nas variáveis de ambiente do serviço. Trocar a chave invalida os tokens já emitidos.

- `POST /lojistas` cadastra o lojista e a conta comercial e retorna `201 Created`.
- `POST /auth/login` recebe JSON com `email` e `senha`. Use o campo `dados.token` da resposta no cabeçalho `Authorization: Bearer <token>`. O token expira em 15 minutos.
- `GET /contas/minha` consulta a conta do lojista autenticado. `PUT /contas/minha` atualiza nome do estabelecimento e documento.
- Analistas podem listar, consultar, ativar e desativar contas. A consulta por ID também está disponível ao titular da conta.

### Cadastro de analistas

`POST /analistas` recebe `nome`, `email` e `senha`. A senha deve ter pelo menos 12 caracteres e no máximo 72 bytes em UTF-8. A API cria um usuário com perfil `ANALISTA` e sem conta comercial. Para cadastrar outros analistas, use o JWT de um analista ativo.

Em um banco novo, gere uma chave aleatória de pelo menos 32 bytes em Base64, diferente da chave JWT, e configure-a em `SENTINELA_ANALISTA_BOOTSTRAP_KEY` antes de iniciar a aplicação. Envie essa chave no cabeçalho `X-Chave-Provisionamento` da chamada a `POST /analistas`, com o cabeçalho `Authorization` omitido. No Swagger, selecione o grupo **Analistas** e use **Authorize** com `provisionamentoAnalista`. A chave só autoriza a criação do primeiro analista. Depois, remova a variável do ambiente.

### Banco local

Ao iniciar a aplicação pela raiz do projeto, o H2 grava em `dados/sentinelabank.mv.db`. Os dados persistem após reiniciar. Os testes usam um banco H2 em memória.

No [Swagger UI](http://localhost:8081/swagger-ui/index.html), use o grupo **Autenticação** para fazer login e o botão **Authorize** nos grupos protegidos para informar o JWT.

## Respostas da API

Uma resposta de sucesso contém `status`, `mensagem` e `dados`. O campo `dados` contém o objeto ou a lista retornada pelo endpoint. Erros usam o status HTTP correspondente e um corpo como `{"message":"Informe um e-mail válido."}`. Quando vários campos falham na validação, a resposta traz a primeira mensagem.

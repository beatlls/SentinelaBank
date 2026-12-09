# Modelo de fraude e análise de investigações

## Execução local no Windows

Use Python 3.12+ e execute a partir da pasta `ml/`.

```powershell
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe -m uvicorn api:app --host 127.0.0.1 --port 8000
```

A API treina uma árvore em memória na inicialização, a partir do CSV versionado e com a semente 42. Os arquivos `.joblib` antigos são históricos. O serviço inicia com o modelo reconstruído.

Documentação interativa em [http://localhost:8000/docs](http://localhost:8000/docs).

## Contrato

- `GET /saude` indica que o serviço iniciou com o modelo.
- `POST /prever` recebe `{"valor":5200.0,"dataHora":"2026-12-09T16:40:00","transacoes24h":1}`. Retorna `suspeita` e a `probabilidade` sem arredondar. Use data e hora local ISO 8601 sem fuso.
- `POST /prever/investigacoes` recebe `totalTransacoes`, `transacoesSuspeitas`, `contasComSuspeitas` e `cartaoSuspeitoEmMultiplasContas`. A regra retorna `ELEVADO` para suspeitas em ao menos duas contas, `ATENCAO` para suspeitas em uma conta e `SEM_INDICIO` para casos sem transações suspeitas. O resultado é um indicador de triagem calculado por regras.

## Treino e avaliação

O treino e a API compartilham a extração de valor, hora, dia da semana e indicadores de fim de semana e madrugada. A janela de 24 horas é inclusiva nas duas pontas. No treino ela é recalculada por `conta_origem` a partir das linhas limpas do CSV, incluindo a transação atual e empates no horário. Em execução, usa o histórico já persistido da conta comercial na mesma janela.

Para imprimir precisão e recall com contas inéditas e com um período posterior ao treino, execute:

```powershell
.\.venv\Scripts\python.exe treinar_modelo.py
```

A aplicação guarda novos resultados de vendas com origem `MODELO` ou `SIMULACAO`. No Spring, mantenha `SENTINELA_ML_HABILITADO=true` para usar a API e configure `SENTINELA_ML_URL` com o endereço do serviço. O cadastro e a importação de CSV retornam inicialmente com as vendas pendentes. O processamento tenta novamente em segundo plano caso o Python esteja indisponível. Use `false` apenas para ativar a simulação local por valor.

Ao iniciar uma investigação, o Spring aguarda a classificação das vendas vinculadas e envia somente indicadores agregados. Consulte `analiseAutomaticaSolicitada` e `riscoAutomatico` em `GET /investigacoes/{id}` ou no relatório JSON. Quando a análise foi solicitada e o risco ainda está vazio, o processamento está pendente. O parecer do analista pode ser registrado nesse período.

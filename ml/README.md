# Modelo de fraude (machine learning)

O Spring chama esta API para obter o score de fraude de cada transação. Se a API estiver fora do ar, o `FraudeService` usa a regra antiga (valor ≥ 3500 → 0,90) como plano B.

## Como rodar (Windows / PowerShell, a partir da pasta `ml/`)

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python treinar_modelo.py          # gera modelo_sentinela.joblib e colunas_sentinela.joblib
uvicorn api:app --port 8000
```

Documentação interativa: http://localhost:8000/docs

## Arquivos

| Arquivo | Para que serve |
| --- | --- |
| `Projeto_3_Detector_De_Fraudes.ipynb` | Notebook original do Projeto 3 (caminho do CSV agora relativo) |
| `dados/transacoes_equipe_11.csv` | Dataset da equipe 11 |
| `treinar_modelo.py` | Retreina a árvore (profundidade 4) só com as colunas que o Java fornece |
| `api.py` | API FastAPI com `POST /prever` |
| `requirements.txt` | Versões exatas das bibliotecas |

## Colunas do modelo

`valor`, `hora`, `dia_semana`, `fim_de_semana`, `risco_madrugada` (0h a 5h) e `transacoes_24h` (transações da conta nas últimas 24 h, contando a atual).

## Resultado (validação cruzada, 5 partes)

| Modelo | Precisão | Recall |
| --- | --- | --- |
| Original do notebook (todas as colunas do banco) | 0,90 | 0,85 |
| SentinelaBank (sem `destino_novo`) | 0,79 | 0,73 |

O recall cai porque o SentinelaBank não tem a coluna `destino_novo`, a mais forte do dataset.

## Exemplo

```json
POST /prever
{"valor": 5200.00, "dataHora": "2026-06-06T16:40:00", "transacoes24h": 3}

{"suspeita": true, "probabilidade": 0.957}
```

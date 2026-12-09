"""
API de previsão de fraude do SentinelaBank.

Rodar a partir da pasta ml/:
    uvicorn api:app --port 8000

Documentação interativa: http://localhost:8000/docs
"""
from datetime import datetime
from pathlib import Path

import joblib
import pandas as pd
from fastapi import FastAPI
from pydantic import BaseModel, Field

PASTA = Path(__file__).resolve().parent

# Carrega uma única vez, na partida da API.
modelo = joblib.load(PASTA / "modelo_sentinela.joblib")
colunas = joblib.load(PASTA / "colunas_sentinela.joblib")
INDICE_FRAUDE = list(modelo.classes_).index(1)

app = FastAPI(title="SentinelaBank - Modelo de Fraude")


class Transacao(BaseModel):
    # Nomes iguais aos do record PrevisaoRequest do Java.
    valor: float = Field(gt=0, examples=[5200.00])
    dataHora: datetime = Field(examples=["2026-06-06T16:40:00"])
    transacoes24h: int = Field(ge=0, examples=[3])


class Previsao(BaseModel):
    suspeita: bool
    probabilidade: float


@app.post("/prever", response_model=Previsao)
def prever(t: Transacao) -> Previsao:
    # Mesmas regras de criar_colunas_de_data() do treinar_modelo.py.
    linha = {
        "valor": t.valor,
        "hora": t.dataHora.hour,
        "dia_semana": t.dataHora.weekday(),  # 0 = segunda ... 6 = domingo (igual ao pandas)
        "fim_de_semana": int(t.dataHora.weekday() >= 5),
        "risco_madrugada": int(0 <= t.dataHora.hour <= 5),
        "transacoes_24h": t.transacoes24h,
    }
    entrada = pd.DataFrame([linha])[colunas]  # garante a ordem do treino
    probabilidade = float(modelo.predict_proba(entrada)[0, INDICE_FRAUDE])
    return Previsao(suspeita=probabilidade >= 0.5, probabilidade=round(probabilidade, 3))


@app.get("/saude")
def saude():
    return {"status": "ok"}

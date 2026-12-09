"""API de previsão de fraude e análise de investigações do SentinelaBank."""
from contextlib import asynccontextmanager
from typing import Literal

import pandas as pd
from fastapi import FastAPI, Request
from pydantic import BaseModel, Field, NaiveDatetime, model_validator

from atributos import COLUNAS_SENTINELA, extrair_atributos
from treinar_modelo import treinar


@asynccontextmanager
async def lifespan(app: FastAPI):
    modelo = treinar()
    app.state.modelo = modelo
    app.state.indice_fraude = list(modelo.classes_).index(1)
    yield


app = FastAPI(title="SentinelaBank - Modelo de Fraude", lifespan=lifespan)


class Transacao(BaseModel):
    valor: float = Field(gt=0, allow_inf_nan=False, examples=[5200.00])
    dataHora: NaiveDatetime = Field(examples=["2026-06-06T16:40:00"])
    transacoes24h: int = Field(ge=1, examples=[3])


class Previsao(BaseModel):
    suspeita: bool
    probabilidade: float


class Investigacao(BaseModel):
    totalTransacoes: int = Field(gt=0)
    transacoesSuspeitas: int = Field(ge=0)
    contasComSuspeitas: int = Field(ge=0)
    cartaoSuspeitoEmMultiplasContas: bool

    @model_validator(mode="after")
    def validar_totais(self):
        if not self.contasComSuspeitas <= self.transacoesSuspeitas <= self.totalTransacoes:
            raise ValueError("Os totais de suspeitas e contas são inconsistentes.")
        if self.transacoesSuspeitas > 0 and self.contasComSuspeitas == 0:
            raise ValueError("Transações suspeitas precisam estar vinculadas a uma conta.")
        if self.cartaoSuspeitoEmMultiplasContas and self.contasComSuspeitas < 2:
            raise ValueError("O padrão de cartão exige suspeitas em pelo menos duas contas.")
        return self


class AnaliseInvestigacao(BaseModel):
    risco: Literal["SEM_INDICIO", "ATENCAO", "ELEVADO"]


@app.post("/prever", response_model=Previsao)
def prever(transacao: Transacao, request: Request) -> Previsao:
    atributos = extrair_atributos(transacao.valor, transacao.dataHora, transacao.transacoes24h)
    entrada = pd.DataFrame([atributos], columns=COLUNAS_SENTINELA)
    probabilidade = float(request.app.state.modelo.predict_proba(entrada)[0, request.app.state.indice_fraude])
    return Previsao(suspeita=probabilidade >= 0.5, probabilidade=probabilidade)


@app.post("/prever/investigacoes", response_model=AnaliseInvestigacao)
def analisar_investigacao(caso: Investigacao) -> AnaliseInvestigacao:
    if caso.cartaoSuspeitoEmMultiplasContas or caso.contasComSuspeitas >= 2:
        return AnaliseInvestigacao(risco="ELEVADO")
    if caso.transacoesSuspeitas > 0:
        return AnaliseInvestigacao(risco="ATENCAO")
    return AnaliseInvestigacao(risco="SEM_INDICIO")

@app.get("/saude")
def saude():
    return {"status": "ok"}
"""Treina o modelo com os atributos que o SentinelaBank envia em produção."""
from bisect import bisect_left, bisect_right
from pathlib import Path

import pandas as pd
from sklearn.metrics import make_scorer, precision_score, recall_score
from sklearn.model_selection import StratifiedGroupKFold, cross_validate
from sklearn.tree import DecisionTreeClassifier

from atributos import COLUNAS_SENTINELA, extrair_atributos

CSV = Path(__file__).resolve().parent / "dados" / "transacoes_equipe_11.csv"


def carregar_dados():
    brutos = pd.read_csv(CSV).drop_duplicates()
    brutos["data_hora"] = pd.to_datetime(brutos["data_hora"], errors="coerce", format="mixed")
    df = brutos[
        brutos["valor"].gt(0)
        & brutos["data_hora"].notna()
        & brutos["conta_origem"].notna()
        & brutos["idade_cliente"].gt(0)
        & brutos["suspeita"].isin([0, 1])
    ].copy()
    return df.sort_values("data_hora").reset_index(drop=True)


def criar_atributos(df):
    # O banco conta por conta comercial em [dataHora - 24h, dataHora], incluindo empates.
    janela = pd.Timedelta(hours=24)
    horarios = df.groupby("conta_origem")["data_hora"].agg(lambda valores: sorted(valores)).to_dict()
    linhas = []
    for t in df.itertuples(index=False):
        tempos = horarios[t.conta_origem]
        total = bisect_right(tempos, t.data_hora) - bisect_left(tempos, t.data_hora - janela)
        linhas.append(extrair_atributos(t.valor, t.data_hora, total))
    return pd.DataFrame(linhas, columns=COLUNAS_SENTINELA, index=df.index)


def nova_arvore():
    return DecisionTreeClassifier(max_depth=4, random_state=42)


def treinar():
    df = carregar_dados()
    return nova_arvore().fit(criar_atributos(df), df["suspeita"])


def avaliar():
    df = carregar_dados()
    x, y = criar_atributos(df), df["suspeita"]
    resultados = cross_validate(
        nova_arvore(), x, y, groups=df["conta_origem"],
        cv=StratifiedGroupKFold(n_splits=5, shuffle=True, random_state=42),
        scoring={
            "precisao": make_scorer(precision_score, zero_division=0),
            "recall": make_scorer(recall_score, zero_division=0),
        },
    )
    print(f"Por conta (5 partes): precisão={resultados['test_precisao'].mean():.3f}, "
          f"recall={resultados['test_recall'].mean():.3f}")

    corte = df["data_hora"].iloc[int(len(df) * 0.8)]
    treino = df["data_hora"] < corte
    previsto = nova_arvore().fit(x[treino], y[treino]).predict(x[~treino])
    print(f"Por período (corte em {corte}): "
          f"precisão={precision_score(y[~treino], previsto, zero_division=0):.3f}, "
          f"recall={recall_score(y[~treino], previsto, zero_division=0):.3f}, "
          f"suspeitas no teste={y[~treino].sum()}")


if __name__ == "__main__":
    avaliar()

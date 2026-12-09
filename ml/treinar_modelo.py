"""
Retreina a árvore de decisão do Projeto 3 usando SÓ as colunas que o
SentinelaBank (Java) consegue fornecer.

Rodar a partir da pasta ml/:
    python treinar_modelo.py

Gera:
    modelo_sentinela.joblib   -> árvore treinada
    colunas_sentinela.joblib  -> lista de colunas, na ordem do treino
"""
from pathlib import Path

import joblib
import pandas as pd
from sklearn.model_selection import StratifiedKFold, cross_validate
from sklearn.tree import DecisionTreeClassifier, export_text

PASTA = Path(__file__).resolve().parent
CSV = PASTA / "dados" / "transacoes_equipe_11.csv"  # caminho relativo (antes: /content/...)

# Colunas que o Java tem (valor e dataHora) ou consegue calcular (transacoes_24h).
COLUNAS_SENTINELA = [
    "valor",
    "hora",
    "dia_semana",
    "fim_de_semana",
    "risco_madrugada",
    "transacoes_24h",
]


def limpar(df: pd.DataFrame) -> pd.DataFrame:
    """Mesma limpeza da Parte 1 do notebook."""
    df = df.copy()
    df = df.drop_duplicates()
    df["modalidade"] = df["modalidade"].str.strip().str.lower()
    df = df.dropna(subset=["valor"])
    df["categoria"] = df["categoria"].fillna("nao_informada")
    df["idade_conta_destino_dias"] = df["idade_conta_destino_dias"].fillna(-1)
    df = df[df["idade_cliente"] > 0]
    df = df[df["transacoes_24h"] >= 0]
    df["data_hora"] = pd.to_datetime(df["data_hora"])
    return df


def criar_colunas_de_data(df: pd.DataFrame) -> pd.DataFrame:
    """As MESMAS regras ficam repetidas na api.py. Se mudar aqui, mude lá."""
    df = df.copy()
    df["hora"] = df["data_hora"].dt.hour
    df["dia_semana"] = df["data_hora"].dt.dayofweek  # 0 = segunda ... 6 = domingo
    df["fim_de_semana"] = (df["dia_semana"] >= 5).astype(int)
    df["risco_madrugada"] = df["hora"].between(0, 5).astype(int)
    return df


def avaliar(nome, X, y, cv):
    arvore = DecisionTreeClassifier(max_depth=4, random_state=42)
    r = cross_validate(arvore, X, y, cv=cv, scoring=["precision", "recall"])
    precisao = r["test_precision"].mean()
    recall = r["test_recall"].mean()
    print(f"{nome:<45} precisão {precisao:.2f} | recall {recall:.2f}")
    return precisao, recall


def main():
    df = criar_colunas_de_data(limpar(pd.read_csv(CSV)))
    y = df["suspeita"]
    cv = StratifiedKFold(n_splits=5, shuffle=True, random_state=42)

    print(f"Transações após limpeza: {len(df)} ({y.sum()} fraudes)\n")

    # Referência: o modelo original (todas as colunas do banco), igual à Parte 4.
    colunas_remover = ["id_transacao", "conta_origem", "conta_destino", "data_hora", "suspeita",
                       "fim_de_semana", "risco_madrugada"]
    base = df.drop(columns=colunas_remover)
    # mesma ordem de colunas do notebook: ..., dia_semana, hora
    base = base[[c for c in base.columns if c not in ("hora", "dia_semana")] + ["dia_semana", "hora"]]
    X_original = pd.get_dummies(base, dtype=int)
    avaliar("Original (todas as colunas do banco)", X_original, y, cv)

    # Versão SentinelaBank: só o que o Java fornece.
    X = df[COLUNAS_SENTINELA]
    avaliar("SentinelaBank (sem destino_novo)", X, y, cv)

    # Só para a apresentação: quanto a coluna destino_novo pesa sozinha.
    X_com_destino = X.assign(destino_novo=(df["destino_novo"] == "sim").astype(int))
    avaliar("SentinelaBank + destino_novo (referência)", X_com_destino, y, cv)

    # Modelo final: treina com todas as linhas e salva.
    modelo = DecisionTreeClassifier(max_depth=4, random_state=42).fit(X, y)
    joblib.dump(modelo, PASTA / "modelo_sentinela.joblib")
    joblib.dump(COLUNAS_SENTINELA, PASTA / "colunas_sentinela.joblib")

    print("\nÁrvore salva em modelo_sentinela.joblib:\n")
    print(export_text(modelo, feature_names=COLUNAS_SENTINELA))


if __name__ == "__main__":
    main()

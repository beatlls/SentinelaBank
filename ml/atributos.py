from datetime import datetime

COLUNAS_SENTINELA = [
    "valor", "hora", "dia_semana", "fim_de_semana", "risco_madrugada", "transacoes_24h",
]


def extrair_atributos(valor: float, data_hora: datetime, transacoes_24h: int) -> dict:
    dia = data_hora.weekday()
    return {
        "valor": valor,
        "hora": data_hora.hour,
        "dia_semana": dia,
        "fim_de_semana": int(dia >= 5),
        "risco_madrugada": int(data_hora.hour <= 5),
        "transacoes_24h": transacoes_24h,
    }

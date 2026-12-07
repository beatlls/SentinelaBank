package com.sentinelabank.service;

import com.sentinelabank.dto.TransacaoResponse;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ExportacaoCsvService {

    public String gerarCsv(List<TransacaoResponse> transacoes) {
        StringBuilder csv = new StringBuilder();
        csv.append("ID;Identificador;Conta;Data e Hora;Valor;")
                .append("Forma de Pagamento;Movimentacao;")
                .append("Remetente;Destinatario;Classificacao;")
                .append("Score de Fraude;Status\n");

        for (TransacaoResponse transacao : transacoes) {

            csv.append(transacao.id()).append(";")
                    .append(escapar(transacao.identificadorExterno())).append(";")
                    .append(transacao.contaId()).append(";")
                    .append(transacao.dataHora()).append(";")
                    .append(transacao.valor().toPlainString()
                            .replace(".", ",")).append(";")
                    .append(transacao.formaPagamento()).append(";")
                    .append(transacao.tipoMovimentacao()).append(";")
                    .append(escapar(transacao.remetente())).append(";")
                    .append(escapar(transacao.destinatario())).append(";")
                    .append(transacao.classificacao()).append(";")
                    .append(transacao.scoreFraude() == null ? "" :
                            transacao.scoreFraude().toString()
                                    .replace(".", ",")).append(";")
                    .append(transacao.status()).append("\n");
        }
        return csv.toString();
    }
    private String escapar(String valor) {

        if (valor == null) {
            return "";
        }
        String texto = valor.stripLeading();

        if (texto.startsWith("=") ||
                texto.startsWith("+") ||
                texto.startsWith("-") ||
                texto.startsWith("@") ||
                valor.startsWith("\t") ||
                valor.startsWith("\r") ||
                valor.startsWith("\n")) {
            valor = "'" + valor;
        }
        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }
}

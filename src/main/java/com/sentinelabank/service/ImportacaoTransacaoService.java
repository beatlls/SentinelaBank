package com.sentinelabank.service;

import com.sentinelabank.dto.TransacaoRequest;
import com.sentinelabank.dto.TransacaoResponse;
import com.sentinelabank.enums.FormaPagamento;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ImportacaoTransacaoService {

    private static final List<String> CABECALHO = List.of(
            "identificadorExterno", "valor", "dataHora", "formaPagamento", "identificadorCartao");
    private static final Pattern CAMPO = Pattern.compile("\"((?:[^\"]++|\"\")*)\"|([^\",]*)");
    private static final int LIMITE_TRANSACOES = 500;

    private final TransacaoService transacoes;
    private final Validator validator;

    @Transactional
    public List<TransacaoResponse> importar(Long contaId, MultipartFile arquivo) {
        if (arquivo.isEmpty() || arquivo.getSize() > 1024 * 1024) {
            throw erro("Envie um arquivo CSV de até 1 MiB.");
        }
        List<TransacaoResponse> cadastradas = new ArrayList<>();
        try (var leitor = new BufferedReader(new InputStreamReader(arquivo.getInputStream(),
                StandardCharsets.UTF_8.newDecoder()))) {
            String cabecalho = leitor.readLine();
            if (cabecalho == null || !campos(cabecalho.replaceFirst("^\uFEFF", ""), 1).equals(CABECALHO)) {
                throw erro("Cabeçalho esperado: " + String.join(",", CABECALHO) + ".");
            }
            String linha;
            int numero = 1;
            while ((linha = leitor.readLine()) != null) {
                numero++;
                if (linha.isBlank()) {
                    continue;
                }
                if (cadastradas.size() == LIMITE_TRANSACOES) {
                    throw erro("O CSV deve conter no máximo 500 transações.");
                }
                var request = interpretar(campos(linha, numero), contaId, numero);
                try {
                    cadastradas.add(transacoes.registrar(request));
                } catch (ResponseStatusException ex) {
                    throw new ResponseStatusException(ex.getStatusCode(),
                            "Linha " + numero + ": " + ex.getReason(), ex);
                }
            }
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não foi possível ler o CSV em UTF-8.", ex);
        }
        if (cadastradas.isEmpty()) {
            throw erro("O CSV deve conter ao menos uma transação.");
        }
        return cadastradas;
    }

    private TransacaoRequest interpretar(List<String> campos, Long contaId, int numero) {
        if (campos.size() != CABECALHO.size()) {
            throw erro("Linha " + numero + ": quantidade de colunas inválida.");
        }
        TransacaoRequest request;
        try {
            request = new TransacaoRequest(campos.get(0), new BigDecimal(campos.get(1)),
                    LocalDateTime.parse(campos.get(2)), FormaPagamento.valueOf(campos.get(3)),
                    campos.get(4).isEmpty() ? null : campos.get(4), contaId);
        } catch (IllegalArgumentException | java.time.format.DateTimeParseException ex) {
            throw erro("Linha " + numero + ": valor, data/hora ou forma de pagamento inválida.");
        }
        var erros = validator.validate(request);
        if (!erros.isEmpty()) {
            var erro = erros.iterator().next();
            throw erro("Linha " + numero + ": " + erro.getPropertyPath() + " " + erro.getMessage());
        }
        return request;
    }

    private List<String> campos(String linha, int numero) {
        if (linha.length() > 2048) {
            throw erro("Linha " + numero + ": excede o limite de 2048 caracteres.");
        }
        var campos = new ArrayList<String>();
        var matcher = CAMPO.matcher(linha);
        int inicio = 0;
        do {
            if (!matcher.region(inicio, linha.length()).lookingAt()) {
                throw erro("Linha " + numero + ": campo CSV inválido.");
            }
            String comAspas = matcher.group(1);
            campos.add(comAspas == null ? matcher.group(2).strip() : comAspas.replace("\"\"", "\"").strip());
            int fim = matcher.end();
            if (fim == linha.length()) {
                return campos;
            }
            if (linha.charAt(fim) != ',') {
                throw erro("Linha " + numero + ": separador CSV inválido.");
            }
            inicio = fim + 1;
        } while (true);
    }

    private ResponseStatusException erro(String mensagem) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensagem);
    }
}

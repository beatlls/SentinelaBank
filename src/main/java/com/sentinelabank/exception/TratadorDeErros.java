package com.sentinelabank.exception;

import com.sentinelabank.entity.Conta;
import com.sentinelabank.entity.Usuario;
import lombok.extern.slf4j.Slf4j;
import org.postgresql.util.PSQLException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.databind.exc.InvalidFormatException;

import java.util.Arrays;
import java.util.Objects;

@Slf4j
@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResposta> violacaoDeIntegridade(DataIntegrityViolationException ex) {
        for (Throwable causa = ex; causa != null; causa = causa.getCause()) {
            if (causa instanceof PSQLException violacao && violacao.getServerErrorMessage() != null) {
                String restricao = violacao.getServerErrorMessage().getConstraint();
                if (Conta.UK_DOCUMENTO.equals(restricao)) {
                    return ResponseEntity.status(HttpStatus.CONFLICT).body(conflito(new DocumentoEmUsoException()));
                }
                if (Usuario.UK_EMAIL.equals(restricao)) {
                    return ResponseEntity.status(HttpStatus.CONFLICT)
                            .body(new ErroResposta("Já existe um usuário cadastrado com esse e-mail."));
                }
            }
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(erroInterno(ex));
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErroResposta naoEncontrado(RecursoNaoEncontradoException ex) {
        return new ErroResposta(ex.getMessage());
    }

    @ExceptionHandler(ConflitoException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroResposta conflito(ConflitoException ex) {
        return new ErroResposta(ex.getMessage());
    }

    @ExceptionHandler(RegraNegocioException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ErroResposta regraDeNegocio(RegraNegocioException ex) {
        return new ErroResposta(ex.getMessage());
    }

    @ExceptionHandler(AcessoNegadoException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErroResposta acessoNegado(AcessoNegadoException ex) {
        return new ErroResposta(ex.getMessage());
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErroResposta acessoNegado() {
        return new ErroResposta("Você não tem permissão para acessar este recurso.");
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErroResposta erroInterno(Exception ex) {
        log.error("Erro inesperado no processamento da requisição", ex);
        return new ErroResposta("Ocorreu um erro interno.");
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return super.handleExceptionInternal(ex, new ErroResposta(mensagem(ex, status)), headers, status, request);
    }

    private String mensagem(Exception ex, HttpStatusCode status) {
        if (status.is5xxServerError()) {
            log.error("Erro interno no processamento da requisição", ex);
            return "Ocorreu um erro interno.";
        }
        if (ex instanceof MethodArgumentNotValidException validacao) {
            return validacao.getBindingResult().getAllErrors().stream()
                    .map(erro -> erro.getDefaultMessage())
                    .filter(Objects::nonNull)
                    .findFirst().orElse("Dados inválidos.");
        }
        if (ex instanceof HandlerMethodValidationException validacao) {
            return validacao.getAllErrors().stream()
                    .map(erro -> erro.getDefaultMessage())
                    .filter(Objects::nonNull)
                    .findFirst().orElse("Parâmetros inválidos.");
        }
        if (ex instanceof TypeMismatchException tipo) {
            String nome = tipo instanceof MethodArgumentTypeMismatchException argumento
                    ? argumento.getName() : tipo.getPropertyName();
            return nome == null ? "Parâmetro com tipo inválido." : "Valor inválido para o parâmetro '" + nome + "'.";
        }
        if (ex instanceof HttpMessageNotReadableException json) {
            if (json.getCause() instanceof InvalidFormatException formato
                    && formato.getTargetType() != null && formato.getTargetType().isEnum()) {
                return "Valor inválido. Valores permitidos: " + Arrays.toString(formato.getTargetType().getEnumConstants());
            }
            return "JSON inválido ou com valores incompatíveis.";
        }
        if (ex instanceof ResponseStatusException resposta && resposta.getReason() != null) {
            return resposta.getReason();
        }
        return switch (status.value()) {
            case 400 -> "Requisição inválida.";
            case 404 -> "Recurso não encontrado.";
            case 405 -> "Método HTTP não permitido.";
            case 406 -> "Formato de resposta não aceito.";
            case 415 -> "Tipo de conteúdo não suportado.";
            default -> "Não foi possível processar a requisição.";
        };
    }
}

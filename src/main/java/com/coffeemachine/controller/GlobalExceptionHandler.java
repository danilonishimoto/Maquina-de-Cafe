package com.coffeemachine.controller;

import com.coffeemachine.dto.response.ErroResponse;
import com.coffeemachine.exception.BusinessException;
import com.coffeemachine.exception.CapacidadeExcedidaException;
import com.coffeemachine.exception.ConflitoOperacaoException;
import com.coffeemachine.exception.CreditoInsuficienteException;
import com.coffeemachine.exception.MaquinaIndisponivelException;
import com.coffeemachine.exception.NaoAutorizadoException;
import com.coffeemachine.exception.RecursoNaoEncontradoException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErroResponse> handleBusiness(BusinessException ex) {
        return buildResponse(HttpStatus.BAD_REQUEST, "REQUISICAO_INVALIDA", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> handleValidation(MethodArgumentNotValidException ex) {
        String mensagem = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        if (mensagem.isBlank()) {
            mensagem = "Dados de entrada inválidos.";
        }
        return buildResponse(HttpStatus.BAD_REQUEST, "VALIDACAO_INVALIDA", mensagem);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponse> handleNotReadable(HttpMessageNotReadableException ex) {
        return buildResponse(HttpStatus.BAD_REQUEST, "CORPO_REQUISICAO_INVALIDO",
                "Corpo da requisição malformado ou com tipo de dado inválido.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String mensagem = String.format("Parâmetro '%s' com valor inválido.", ex.getName());
        return buildResponse(HttpStatus.BAD_REQUEST, "PARAMETRO_INVALIDO", mensagem);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErroResponse> handleMissingParam(MissingServletRequestParameterException ex) {
        String mensagem = String.format("Parâmetro obrigatório '%s' não informado.", ex.getParameterName());
        return buildResponse(HttpStatus.BAD_REQUEST, "PARAMETRO_AUSENTE", mensagem);
    }

    @ExceptionHandler(NaoAutorizadoException.class)
    public ResponseEntity<ErroResponse> handleNaoAutorizado(NaoAutorizadoException ex) {
        return buildResponse(HttpStatus.UNAUTHORIZED, "NAO_AUTORIZADO", ex.getMessage());
    }

    @ExceptionHandler(CreditoInsuficienteException.class)
    public ResponseEntity<ErroResponse> handleCreditoInsuficiente(CreditoInsuficienteException ex) {
        return buildResponse(HttpStatus.PAYMENT_REQUIRED, "CREDITO_INSUFICIENTE", ex.getMessage());
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> handleRecursoNaoEncontrado(RecursoNaoEncontradoException ex) {
        return buildResponse(HttpStatus.NOT_FOUND, "RECURSO_NAO_ENCONTRADO", ex.getMessage());
    }

    @ExceptionHandler(ConflitoOperacaoException.class)
    public ResponseEntity<ErroResponse> handleConflitoOperacao(ConflitoOperacaoException ex) {
        return buildResponse(HttpStatus.CONFLICT, "CONFLITO_OPERACAO", ex.getMessage());
    }

    @ExceptionHandler(CapacidadeExcedidaException.class)
    public ResponseEntity<ErroResponse> handleCapacidadeExcedida(CapacidadeExcedidaException ex) {
        return buildResponse(HttpStatus.UNPROCESSABLE_ENTITY, "CAPACIDADE_EXCEDIDA", ex.getMessage());
    }

    @ExceptionHandler(MaquinaIndisponivelException.class)
    public ResponseEntity<ErroResponse> handleMaquinaIndisponivel(MaquinaIndisponivelException ex) {
        return buildResponse(HttpStatus.SERVICE_UNAVAILABLE, "MAQUINA_INDISPONIVEL", ex.getMessage());
    }

    private ResponseEntity<ErroResponse> buildResponse(HttpStatus status, String erro, String mensagem) {
        return ResponseEntity.status(status)
                .body(ErroResponse.builder()
                        .erro(erro)
                        .mensagem(mensagem)
                        .build());
    }
}

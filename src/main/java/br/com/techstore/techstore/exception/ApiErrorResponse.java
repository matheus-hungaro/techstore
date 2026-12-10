package br.com.techstore.techstore.exception;

import java.time.LocalDateTime;
import java.util.Map;

public record ApiErrorResponse(
        LocalDateTime timestamp,
        int status,
        String erro,
        String mensagem,
        Map<String, String> detalhes
) {
    public static ApiErrorResponse of(int status, String erro, String mensagem) {
        return new ApiErrorResponse(LocalDateTime.now(), status, erro, mensagem, null);
    }

    public static ApiErrorResponse of(int status, String erro, String mensagem, Map<String, String> detalhes) {
        return new ApiErrorResponse(LocalDateTime.now(), status, erro, mensagem, detalhes);
    }
}
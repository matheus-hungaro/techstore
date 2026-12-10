package br.com.techstore.techstore.dto;

import jakarta.validation.constraints.NotNull;

public record AtualizarItemCarrinhoRequest(
        @NotNull(message = "A quantidade é obrigatória.")
        Integer quantidade
) {
}
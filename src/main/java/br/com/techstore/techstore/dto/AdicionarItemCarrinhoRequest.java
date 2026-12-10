package br.com.techstore.techstore.dto;

import jakarta.validation.constraints.NotNull;

public record AdicionarItemCarrinhoRequest(
        @NotNull(message = "O produto é obrigatório.")
        Long produtoId,

        @NotNull(message = "A quantidade é obrigatória.")
        Integer quantidade
) {
}
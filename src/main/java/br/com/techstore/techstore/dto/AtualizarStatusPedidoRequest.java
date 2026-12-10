package br.com.techstore.techstore.dto;

import br.com.techstore.techstore.model.StatusPedido;
import jakarta.validation.constraints.NotNull;

public record AtualizarStatusPedidoRequest(
        @NotNull(message = "O novo status do pedido é obrigatório.")
        StatusPedido status
) {
}
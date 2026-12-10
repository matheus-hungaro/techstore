package br.com.techstore.techstore.dto;

import br.com.techstore.techstore.model.Pedido;
import br.com.techstore.techstore.model.StatusPedido;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PedidoResponse(
        Long id,
        Long clienteId,
        String nomeCliente,
        String emailCliente,
        LocalDateTime dataPedido,
        StatusPedido status,
        BigDecimal valorTotal,
        List<ItemPedidoResponse> itens,
        String mensagem
) {
    public static PedidoResponse from(Pedido pedido) {
        return from(pedido, null);
    }

    public static PedidoResponse from(Pedido pedido, String mensagem) {
        List<ItemPedidoResponse> itensResp = pedido.getItens().stream()
                .map(ItemPedidoResponse::from)
                .toList();
        return new PedidoResponse(
                pedido.getId(),
                pedido.getCliente().getId(),
                pedido.getCliente().getNome(),
                pedido.getCliente().getEmail(),
                pedido.getDataPedido(),
                pedido.getStatus(),
                pedido.getValorTotal(),
                itensResp,
                mensagem
        );
    }
}
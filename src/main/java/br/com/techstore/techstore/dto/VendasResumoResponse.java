package br.com.techstore.techstore.dto;

import java.math.BigDecimal;
import java.util.List;

public record VendasResumoResponse(
        int quantidadeVendas,
        BigDecimal valorTotalFaturado,
        List<PedidoResponse> vendas
) {
}
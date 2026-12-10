package br.com.techstore.techstore.dto;

import br.com.techstore.techstore.model.ItemCarrinho;

import java.math.BigDecimal;

public record ItemCarrinhoResponse(
        Long itemId,
        Long produtoId,
        String nomeProduto,
        BigDecimal precoUnitario,
        Integer quantidade,
        Integer estoqueDisponivel,
        BigDecimal subtotal
) {
    public static ItemCarrinhoResponse from(ItemCarrinho item) {
        return new ItemCarrinhoResponse(
                item.getId(),
                item.getProduto().getId(),
                item.getProduto().getNome(),
                item.getProduto().getPreco(),
                item.getQuantidade(),
                item.getProduto().getEstoque(),
                item.getSubtotal()
        );
    }
}
package br.com.techstore.techstore.dto;

import br.com.techstore.techstore.model.Carrinho;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CarrinhoResponse(
        Long id,
        List<ItemCarrinhoResponse> itens,
        BigDecimal valorTotal,
        String mensagem
) {
    public static CarrinhoResponse from(Carrinho carrinho, String mensagem) {
        List<ItemCarrinhoResponse> itensResp = carrinho.getItens().stream()
                .map(ItemCarrinhoResponse::from)
                .toList();
        return new CarrinhoResponse(
                carrinho.getId(),
                itensResp,
                carrinho.getValorTotal(),
                mensagem
        );
    }
}
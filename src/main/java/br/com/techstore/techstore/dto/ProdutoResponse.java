package br.com.techstore.techstore.dto;

import br.com.techstore.techstore.model.Produto;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProdutoResponse(
        Long id,
        String nome,
        String descricao,
        String categoria,
        BigDecimal preco,
        Integer estoque,
        Boolean ativo,
        String imagemUrl,
        String mensagem
) {
    public static ProdutoResponse from(Produto produto) {
        return from(produto, null);
    }

    public static ProdutoResponse from(Produto produto, String mensagem) {
        return new ProdutoResponse(
                produto.getId(),
                produto.getNome(),
                produto.getDescricao(),
                produto.getCategoria(),
                produto.getPreco(),
                produto.getEstoque(),
                produto.getAtivo(),
                produto.getImagemUrl(),
                mensagem
        );
    }
}
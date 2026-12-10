package br.com.techstore.techstore.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ProdutoRequest(
        @NotBlank(message = "O nome do produto é obrigatório.")
        String nome,

        @NotBlank(message = "A descrição do produto é obrigatória.")
        String descricao,

        @NotBlank(message = "A categoria do produto é obrigatória.")
        String categoria,

        @NotNull(message = "O preço do produto é obrigatório.")
        @DecimalMin(value = "0.01", message = "O preço do produto deve ser maior que zero.")
        BigDecimal preco,

        @NotNull(message = "O estoque inicial é obrigatório.")
        @Min(value = 0, message = "A quantidade em estoque não pode ser negativa.")
        Integer estoque,

        String imagemUrl
) {
    public ProdutoRequest(String nome, String descricao, String categoria, BigDecimal preco, Integer estoque) {
        this(nome, descricao, categoria, preco, estoque, null);
    }
}
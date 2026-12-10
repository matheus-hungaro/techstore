package br.com.techstore.techstore.dto;

public record LoginRequest(
        String email,
        String senha
) {
}
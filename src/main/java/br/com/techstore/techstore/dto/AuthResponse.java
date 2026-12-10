package br.com.techstore.techstore.dto;

import br.com.techstore.techstore.model.PerfilUsuario;

public record AuthResponse(
        String token,
        String tipo,
        Long id,
        String nome,
        String email,
        PerfilUsuario perfil,
        String mensagem
) {
}
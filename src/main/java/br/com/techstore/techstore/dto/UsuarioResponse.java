package br.com.techstore.techstore.dto;

import br.com.techstore.techstore.model.PerfilUsuario;
import br.com.techstore.techstore.model.Usuario;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String cpf,
        PerfilUsuario perfil,
        String mensagem
) {
    public static UsuarioResponse from(Usuario usuario, String mensagem) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getCpf(),
                usuario.getPerfil(),
                mensagem
        );
    }
}
package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Usuario;

import java.time.LocalDateTime;

/** Dados públicos de um usuário. Nunca inclui a senha. */
public record UsuarioResponse(Long id, String nome, String email, String perfil, LocalDateTime dataCriacao) {

    public static UsuarioResponse de(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPerfil().name(),
                usuario.getDataCriacao());
    }
}

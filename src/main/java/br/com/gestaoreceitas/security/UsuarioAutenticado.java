package br.com.gestaoreceitas.security;

import br.com.gestaoreceitas.model.Perfil;
import br.com.gestaoreceitas.model.Usuario;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Usuário logado, guardado na sessão HTTP pelo Spring Security.
 *
 * Guarda só o necessário (id, nome, e-mail e perfil) em vez da entidade JPA.
 * O hash da senha é apagado da memória logo após o login (CredentialsContainer).
 */
public class UsuarioAutenticado implements UserDetails, CredentialsContainer {

    private final Long id;
    private final String nome;
    private final String email;
    private final Perfil perfil;
    private final boolean ativo;
    private String senhaHash;

    public UsuarioAutenticado(Usuario usuario) {
        this.id = usuario.getId();
        this.nome = usuario.getNome();
        this.email = usuario.getEmail();
        this.perfil = usuario.getPerfil();
        this.ativo = usuario.isAtivo();
        this.senhaHash = usuario.getSenhaHash();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public boolean isAdmin() {
        return perfil == Perfil.ADMIN;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + perfil.name()));
    }

    @Override
    public String getPassword() {
        return senhaHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return ativo;
    }

    @Override
    public void eraseCredentials() {
        this.senhaHash = null;
    }

    @Override
    public String toString() {
        return "UsuarioAutenticado{id=" + id + ", email='" + email + "', perfil=" + perfil + "}";
    }
}

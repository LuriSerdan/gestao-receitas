package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.model.Perfil;
import br.com.gestaoreceitas.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPerfil(Perfil perfil);

    List<Usuario> findAllByOrderByNomeAsc();
}

package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.model.Ingrediente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IngredienteRepository extends JpaRepository<Ingrediente, Long> {

    List<Ingrediente> findAllByOrderByNomeAsc();

    List<Ingrediente> findByAtivoTrueOrderByNomeAsc();

    List<Ingrediente> findByNomeContainingIgnoreCaseOrderByNomeAsc(String nome);

    List<Ingrediente> findByNomeContainingIgnoreCaseAndAtivoTrueOrderByNomeAsc(String nome);

    boolean existsByNomeIgnoreCase(String nome);

    Optional<Ingrediente> findFirstByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    long countByPreCadastradoTrue();

    long countByAtivoTrue();
}

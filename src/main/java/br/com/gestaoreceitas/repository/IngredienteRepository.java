package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.model.Ingrediente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface IngredienteRepository extends JpaRepository<Ingrediente, Long> {

    List<Ingrediente> findAllByOrderByNomeAsc();

    List<Ingrediente> findByAtivoTrueOrderByNomeAsc();

    List<Ingrediente> findByNomeContainingIgnoreCaseOrderByNomeAsc(String nome);

    List<Ingrediente> findByNomeContainingIgnoreCaseAndAtivoTrueOrderByNomeAsc(String nome);

    boolean existsByNomeIgnoreCase(String nome);

    Optional<Ingrediente> findFirstByNomeIgnoreCase(String nome);

    /** Ingredientes ativos com estoque mínimo definido e estoque atual vazio ou igual/abaixo dele. */
    @Query("""
            select i from Ingrediente i
            where i.ativo = true and i.estoqueMinimo is not null
              and (i.estoqueAtual is null or i.estoqueAtual <= i.estoqueMinimo)
            order by i.nome
            """)
    List<Ingrediente> findComEstoqueBaixo();

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    long countByPreCadastradoTrue();

    long countByAtivoTrue();
}

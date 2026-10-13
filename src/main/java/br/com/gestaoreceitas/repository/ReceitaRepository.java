package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.model.Receita;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReceitaRepository extends JpaRepository<Receita, Long> {

    long countByCategoriaId(Long categoriaId);

    /**
     * Busca por nome (parcial, sem diferenciar maiúsculas) e/ou categoria.
     * Parâmetros nulos são ignorados. Mais recentes primeiro.
     */
    @Query("""
            select r from Receita r
            join fetch r.categoria c
            where (:nome is null or lower(r.nome) like lower(concat('%', :nome, '%')))
              and (:categoriaId is null or c.id = :categoriaId)
            order by r.dataCriacao desc, r.id desc
            """)
    List<Receita> buscar(@Param("nome") String nome, @Param("categoriaId") Long categoriaId);

    /** Receita com categoria e ingredientes carregados de uma vez (evita várias consultas). */
    @EntityGraph(attributePaths = {"categoria", "itens", "itens.ingrediente"})
    Optional<Receita> findComItensById(Long id);

    /** Receitas que usam um ingrediente (para recalcular quando o preço dele muda). */
    @Query("select distinct ri.receita from ReceitaIngrediente ri where ri.ingrediente.id = :ingredienteId")
    List<Receita> findByIngredienteId(@Param("ingredienteId") Long ingredienteId);

    /**
     * Receitas criadas no período [inicio, fim) pela data de criação.
     * Parâmetros nulos significam "sem limite". Mais recentes primeiro.
     */
    @Query("""
            select r from Receita r
            join fetch r.categoria
            where (:inicio is null or r.dataCriacao >= :inicio)
              and (:fim is null or r.dataCriacao < :fim)
            order by r.dataCriacao desc, r.id desc
            """)
    List<Receita> buscarPorPeriodo(@Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim);

    /** Pares [id da categoria, quantidade de receitas]. */
    @Query("select r.categoria.id, count(r) from Receita r group by r.categoria.id")
    List<Object[]> contarPorCategoria();
}

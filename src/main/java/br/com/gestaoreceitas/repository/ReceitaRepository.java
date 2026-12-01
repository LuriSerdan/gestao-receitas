package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.dto.TotaisCategoria;
import br.com.gestaoreceitas.dto.TotaisReceitas;
import br.com.gestaoreceitas.model.Receita;
import org.springframework.data.domain.Pageable;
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
    @EntityGraph(attributePaths = {"categoria", "itens", "itens.ingrediente", "itens.medida"})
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

    // ---------- consultas dos relatórios (agregação feita no banco) ----------
    // Em todas: período [inicio, fim) pela data de criação; parâmetro nulo = sem limite.

    /** COUNT e SUM das receitas do período, numa única consulta. */
    @Query("""
            select new br.com.gestaoreceitas.dto.TotaisReceitas(
                count(r), sum(r.custoTotal), sum(r.precoVendaSugerido), sum(r.lucroEstimado))
            from Receita r
            where (:inicio is null or r.dataCriacao >= :inicio)
              and (:fim is null or r.dataCriacao < :fim)
            """)
    TotaisReceitas totalizar(@Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim);

    /**
     * Totais por categoria (GROUP BY). Todas as categorias aparecem, inclusive as sem
     * receitas no período (LEFT JOIN com o filtro de data na condição de junção).
     * Ordenado pela quantidade de receitas e depois pelo nome.
     */
    @Query("""
            select new br.com.gestaoreceitas.dto.TotaisCategoria(
                c.id, c.nome, count(r), sum(r.custoTotal), sum(r.lucroEstimado))
            from Categoria c
            left join Receita r on r.categoria = c
                 and (:inicio is null or r.dataCriacao >= :inicio)
                 and (:fim is null or r.dataCriacao < :fim)
            group by c.id, c.nome
            order by count(r) desc, c.nome asc
            """)
    List<TotaisCategoria> totalizarPorCategoria(@Param("inicio") LocalDateTime inicio,
                                                @Param("fim") LocalDateTime fim);

    /**
     * Receitas do período com a ordenação e o limite informados no Pageable
     * (ex.: as 5 de maior custo). A ordenação e o LIMIT são aplicados no banco.
     */
    @Query("""
            select r from Receita r
            join fetch r.categoria
            where (:inicio is null or r.dataCriacao >= :inicio)
              and (:fim is null or r.dataCriacao < :fim)
            """)
    List<Receita> buscarNoPeriodo(@Param("inicio") LocalDateTime inicio, @Param("fim") LocalDateTime fim,
                                  Pageable pagina);
}

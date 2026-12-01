package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.model.MovimentacaoEstoque;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MovimentacaoEstoqueRepository extends JpaRepository<MovimentacaoEstoque, Long> {

    /** Movimentações de um ingrediente, das mais recentes para as mais antigas. */
    @Query("""
            select m from MovimentacaoEstoque m
            join fetch m.ingrediente i
            left join fetch m.producao
            where i.id = :ingredienteId
            order by m.dataMovimento desc, m.id desc
            """)
    List<MovimentacaoEstoque> doIngrediente(@Param("ingredienteId") Long ingredienteId, Pageable pagina);

    /** Últimas movimentações de todos os ingredientes. */
    @Query("""
            select m from MovimentacaoEstoque m
            join fetch m.ingrediente
            left join fetch m.producao
            order by m.dataMovimento desc, m.id desc
            """)
    List<MovimentacaoEstoque> recentes(Pageable pagina);

    /** Movimentações geradas por uma produção. */
    @Query("select m from MovimentacaoEstoque m join fetch m.ingrediente where m.producao.id = :producaoId order by m.id")
    List<MovimentacaoEstoque> daProducao(@Param("producaoId") Long producaoId);

    long countByIngredienteId(Long ingredienteId);

    @Modifying
    @Query("delete from MovimentacaoEstoque m where m.ingrediente.id = :ingredienteId")
    void excluirDoIngrediente(@Param("ingredienteId") Long ingredienteId);
}

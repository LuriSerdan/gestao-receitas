package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.model.HistoricoPreco;
import br.com.gestaoreceitas.model.Ingrediente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface HistoricoPrecoRepository extends JpaRepository<HistoricoPreco, Long> {

    /** Linha do tempo do preço, do registro mais antigo para o mais recente. */
    List<HistoricoPreco> findByIngredienteIdOrderByDataRegistroAscIdAsc(Long ingredienteId);

    long countByIngredienteId(Long ingredienteId);

    /** Ingredientes que ainda não têm nenhum registro de preço (ex.: cadastrados antes desta funcionalidade). */
    @Query("""
            select i from Ingrediente i
            where not exists (select h.id from HistoricoPreco h where h.ingrediente = i)
            """)
    List<Ingrediente> findIngredientesSemHistorico();

    @Modifying
    @Query("delete from HistoricoPreco h where h.ingrediente.id = :ingredienteId")
    void excluirDoIngrediente(@Param("ingredienteId") Long ingredienteId);
}

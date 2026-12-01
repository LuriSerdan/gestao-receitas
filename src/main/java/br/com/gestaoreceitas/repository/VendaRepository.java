package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.model.Venda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface VendaRepository extends JpaRepository<Venda, Long> {

    /**
     * Vendas no período [inicio, fim] pela data da venda (as duas datas incluídas).
     * Parâmetros nulos significam "sem limite". Mais recentes primeiro.
     */
    @Query("""
            select v from Venda v
            join fetch v.receita
            where (:inicio is null or v.dataVenda >= :inicio)
              and (:fim is null or v.dataVenda <= :fim)
            order by v.dataVenda desc, v.id desc
            """)
    List<Venda> buscarPorPeriodo(@Param("inicio") LocalDate inicio, @Param("fim") LocalDate fim);

    long countByReceitaId(Long receitaId);
}

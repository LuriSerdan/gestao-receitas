package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.model.MedidaCaseira;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MedidaCaseiraRepository extends JpaRepository<MedidaCaseira, Long> {

    @Query("select m from MedidaCaseira m join fetch m.ingrediente i where i.id = :ingredienteId order by m.nome")
    List<MedidaCaseira> findByIngredienteIdOrderByNomeAsc(@Param("ingredienteId") Long ingredienteId);

    /** Todas as medidas, com o ingrediente, para o formulário de receita. */
    @Query("select m from MedidaCaseira m join fetch m.ingrediente order by m.nome")
    List<MedidaCaseira> findAllByOrderByNomeAsc();

    boolean existsByIngredienteIdAndNomeIgnoreCase(Long ingredienteId, String nome);

    long countByIngredienteId(Long ingredienteId);

    @Modifying
    @Query("delete from MedidaCaseira m where m.ingrediente.id = :ingredienteId")
    void excluirDoIngrediente(@Param("ingredienteId") Long ingredienteId);
}

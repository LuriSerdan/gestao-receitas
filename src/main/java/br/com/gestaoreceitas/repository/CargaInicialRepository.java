package br.com.gestaoreceitas.repository;

import br.com.gestaoreceitas.model.CargaInicial;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CargaInicialRepository extends JpaRepository<CargaInicial, Long> {

    boolean existsByChave(String chave);
}

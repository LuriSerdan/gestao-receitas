package br.com.gestaoreceitas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/**
 * Registro de controle das cargas iniciais já executadas.
 *
 * Cada carga tem uma chave única (ex.: "categorias-v1"). Se a chave já existe,
 * a carga não é executada de novo. Assim, reiniciar a aplicação não duplica
 * dados, e itens iniciais excluídos ou editados pelo usuário não são recriados.
 */
@Entity
@Table(name = "cargas_iniciais",
        uniqueConstraints = @UniqueConstraint(name = "uk_cargas_iniciais_chave", columnNames = "chave"))
public class CargaInicial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String chave;

    @Column(name = "data_execucao", nullable = false, updatable = false)
    private LocalDateTime dataExecucao;

    protected CargaInicial() {
        // exigido pela JPA
    }

    public CargaInicial(String chave) {
        this.chave = chave;
    }

    @PrePersist
    void aoCriar() {
        if (dataExecucao == null) {
            dataExecucao = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getChave() {
        return chave;
    }

    public LocalDateTime getDataExecucao() {
        return dataExecucao;
    }
}

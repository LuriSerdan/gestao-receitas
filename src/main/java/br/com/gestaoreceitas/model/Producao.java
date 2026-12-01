package br.com.gestaoreceitas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Produção de uma receita: quantas vezes a receita inteira foi feita (lotes).
 *
 * Não há ajuste de porções: cada lote é a receita completa, com as porções
 * cadastradas. O custo e as porções são guardados no momento do registro, para
 * que mudanças futuras de preço não alterem o histórico.
 */
@Entity
@Table(name = "producoes", indexes = @Index(name = "idx_producoes_data", columnList = "data_producao"))
public class Producao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receita_id", nullable = false, foreignKey = @ForeignKey(name = "fk_producoes_receita"))
    private Receita receita;

    @Column(nullable = false)
    private Integer lotes;

    /** Porções produzidas = porções da receita x lotes. */
    @Column(nullable = false)
    private Integer porcoes;

    /** Custo da produção = custo total da receita x lotes, com os preços do dia do registro. */
    @Column(name = "custo_total", nullable = false, precision = 15, scale = 4)
    private BigDecimal custoTotal;

    @Column(name = "data_producao", nullable = false)
    private LocalDate dataProducao;

    @Column(length = 255)
    private String observacao;

    @Column(name = "data_registro", nullable = false, updatable = false)
    private LocalDateTime dataRegistro;

    protected Producao() {
        // exigido pela JPA
    }

    public Producao(Receita receita, int lotes, LocalDate dataProducao, String observacao) {
        this.receita = receita;
        this.lotes = lotes;
        this.porcoes = receita.getPorcoes() * lotes;
        this.custoTotal = receita.getCustoTotal().multiply(BigDecimal.valueOf(lotes));
        this.dataProducao = dataProducao;
        this.observacao = observacao;
    }

    @PrePersist
    void aoCriar() {
        dataRegistro = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Receita getReceita() {
        return receita;
    }

    public Integer getLotes() {
        return lotes;
    }

    public Integer getPorcoes() {
        return porcoes;
    }

    public BigDecimal getCustoTotal() {
        return custoTotal;
    }

    public LocalDate getDataProducao() {
        return dataProducao;
    }

    public String getObservacao() {
        return observacao;
    }

    public LocalDateTime getDataRegistro() {
        return dataRegistro;
    }
}

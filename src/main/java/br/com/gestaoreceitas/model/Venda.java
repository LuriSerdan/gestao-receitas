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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Venda de porções de uma receita: o faturamento real.
 *
 * O preço unitário é o preço de fato cobrado por porção. O custo unitário é o
 * custo por porção da receita no momento da venda, guardado para que mudanças
 * futuras de preço dos ingredientes não alterem o lucro já realizado.
 *
 * - valor total = preço unitário x porções
 * - custo total = custo unitário x porções
 * - lucro       = valor total - custo total
 */
@Entity
@Table(name = "vendas", indexes = @Index(name = "idx_vendas_data", columnList = "data_venda"))
public class Venda {

    private static final int ESCALA = 4;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receita_id", nullable = false, foreignKey = @ForeignKey(name = "fk_vendas_receita"))
    private Receita receita;

    @Column(name = "data_venda", nullable = false)
    private LocalDate dataVenda;

    @Column(name = "quantidade_porcoes", nullable = false)
    private Integer quantidadePorcoes;

    @Column(name = "preco_unitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoUnitario;

    @Column(name = "custo_unitario", nullable = false, precision = 15, scale = 4)
    private BigDecimal custoUnitario;

    @Column(name = "valor_total", nullable = false, precision = 15, scale = 4)
    private BigDecimal valorTotal;

    @Column(name = "custo_total", nullable = false, precision = 15, scale = 4)
    private BigDecimal custoTotal;

    @Column(nullable = false, precision = 15, scale = 4)
    private BigDecimal lucro;

    @Column(length = 255)
    private String observacao;

    @Column(name = "data_registro", nullable = false, updatable = false)
    private LocalDateTime dataRegistro;

    protected Venda() {
        // exigido pela JPA
    }

    public Venda(Receita receita, LocalDate dataVenda, int quantidadePorcoes, BigDecimal precoUnitario,
                 String observacao) {
        this.receita = receita;
        this.dataVenda = dataVenda;
        this.quantidadePorcoes = quantidadePorcoes;
        this.precoUnitario = precoUnitario;
        this.custoUnitario = receita.getCustoPorPorcao();
        BigDecimal porcoes = BigDecimal.valueOf(quantidadePorcoes);
        this.valorTotal = precoUnitario.multiply(porcoes).setScale(ESCALA, RoundingMode.HALF_UP);
        this.custoTotal = custoUnitario.multiply(porcoes).setScale(ESCALA, RoundingMode.HALF_UP);
        this.lucro = valorTotal.subtract(custoTotal);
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

    public LocalDate getDataVenda() {
        return dataVenda;
    }

    public Integer getQuantidadePorcoes() {
        return quantidadePorcoes;
    }

    public BigDecimal getPrecoUnitario() {
        return precoUnitario;
    }

    public BigDecimal getCustoUnitario() {
        return custoUnitario;
    }

    public BigDecimal getValorTotal() {
        return valorTotal;
    }

    public BigDecimal getCustoTotal() {
        return custoTotal;
    }

    public BigDecimal getLucro() {
        return lucro;
    }

    public String getObservacao() {
        return observacao;
    }

    public LocalDateTime getDataRegistro() {
        return dataRegistro;
    }
}

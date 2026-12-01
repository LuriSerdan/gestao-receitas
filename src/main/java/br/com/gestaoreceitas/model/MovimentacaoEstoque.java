package br.com.gestaoreceitas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import java.time.LocalDateTime;

/**
 * Movimentação do estoque de um ingrediente.
 *
 * A quantidade tem sinal: positiva aumenta o estoque (entrada, ajuste para cima),
 * negativa diminui (saída por produção, ajuste para baixo). Fica sempre na
 * unidade de compra do ingrediente no momento da movimentação.
 */
@Entity
@Table(name = "movimentacoes_estoque",
        indexes = @Index(name = "idx_movimentacoes_ingrediente_data", columnList = "ingrediente_id, data_movimento"))
public class MovimentacaoEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ingrediente_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_movimentacoes_estoque_ingrediente"))
    private Ingrediente ingrediente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private TipoMovimentacao tipo;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "unidade_medida", nullable = false, length = 10, columnDefinition = "VARCHAR(10)")
    private UnidadeMedida unidadeMedida;

    /** Estoque do ingrediente logo após esta movimentação. */
    @Column(name = "estoque_resultante", nullable = false, precision = 12, scale = 3)
    private BigDecimal estoqueResultante;

    @Column(length = 255)
    private String observacao;

    /** Produção que gerou a saída (somente SAIDA_PRODUCAO). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producao_id", foreignKey = @ForeignKey(name = "fk_movimentacoes_estoque_producao"))
    private Producao producao;

    @Column(name = "data_movimento", nullable = false, updatable = false)
    private LocalDateTime dataMovimento;

    protected MovimentacaoEstoque() {
        // exigido pela JPA
    }

    public MovimentacaoEstoque(Ingrediente ingrediente, TipoMovimentacao tipo, BigDecimal quantidade,
                               BigDecimal estoqueResultante, String observacao, Producao producao) {
        this.ingrediente = ingrediente;
        this.tipo = tipo;
        this.quantidade = quantidade;
        this.unidadeMedida = ingrediente.getUnidadeMedida();
        this.estoqueResultante = estoqueResultante;
        this.observacao = observacao;
        this.producao = producao;
    }

    @PrePersist
    void aoCriar() {
        dataMovimento = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Ingrediente getIngrediente() {
        return ingrediente;
    }

    public TipoMovimentacao getTipo() {
        return tipo;
    }

    public BigDecimal getQuantidade() {
        return quantidade;
    }

    public UnidadeMedida getUnidadeMedida() {
        return unidadeMedida;
    }

    public BigDecimal getEstoqueResultante() {
        return estoqueResultante;
    }

    public String getObservacao() {
        return observacao;
    }

    public Producao getProducao() {
        return producao;
    }

    public LocalDateTime getDataMovimento() {
        return dataMovimento;
    }
}

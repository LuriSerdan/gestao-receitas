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
 * Registro do preço de compra de um ingrediente em um momento.
 *
 * Um registro é criado quando o ingrediente é cadastrado e sempre que o preço,
 * a quantidade de compra ou a unidade mudam. Os registros nunca são alterados:
 * formam a linha do tempo do preço.
 */
@Entity
@Table(name = "historico_precos",
        indexes = @Index(name = "idx_historico_precos_ingrediente", columnList = "ingrediente_id, data_registro"))
public class HistoricoPreco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ingrediente_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_historico_precos_ingrediente"))
    private Ingrediente ingrediente;

    @Column(name = "preco_compra", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoCompra;

    @Column(name = "quantidade_compra", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidadeCompra;

    @Enumerated(EnumType.STRING)
    @Column(name = "unidade_medida", nullable = false, length = 10, columnDefinition = "VARCHAR(10)")
    private UnidadeMedida unidadeMedida;

    @Column(name = "data_registro", nullable = false, updatable = false)
    private LocalDateTime dataRegistro;

    protected HistoricoPreco() {
        // exigido pela JPA
    }

    /** Fotografia do preço atual do ingrediente. */
    public HistoricoPreco(Ingrediente ingrediente) {
        this.ingrediente = ingrediente;
        this.precoCompra = ingrediente.getPrecoCompra();
        this.quantidadeCompra = ingrediente.getQuantidadeCompra();
        this.unidadeMedida = ingrediente.getUnidadeMedida();
    }

    @PrePersist
    void aoCriar() {
        if (dataRegistro == null) {
            dataRegistro = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Ingrediente getIngrediente() {
        return ingrediente;
    }

    public BigDecimal getPrecoCompra() {
        return precoCompra;
    }

    public BigDecimal getQuantidadeCompra() {
        return quantidadeCompra;
    }

    public UnidadeMedida getUnidadeMedida() {
        return unidadeMedida;
    }

    public LocalDateTime getDataRegistro() {
        return dataRegistro;
    }
}

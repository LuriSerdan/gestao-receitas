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
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;

/**
 * Medida caseira cadastrada para um ingrediente, com a equivalência explícita
 * em uma unidade da mesma grandeza da unidade de compra.
 * Ex.: "xícara (chá)" de farinha de trigo = 120 g.
 *
 * É a "conversão cadastrada" do sistema: a receita pode informar 2 xícaras
 * e o custo é calculado como 240 g de farinha.
 */
@Entity
@Table(name = "medidas_caseiras",
        uniqueConstraints = @UniqueConstraint(name = "uk_medida_caseira_ingrediente_nome",
                columnNames = {"ingrediente_id", "nome"}))
public class MedidaCaseira {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ingrediente_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_medidas_caseiras_ingrediente"))
    private Ingrediente ingrediente;

    @Column(nullable = false, length = 60)
    private String nome;

    /** Quanto 1 medida representa, na unidadeMedida abaixo. */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "unidade_medida", nullable = false, length = 10, columnDefinition = "VARCHAR(10)")
    private UnidadeMedida unidadeMedida;

    protected MedidaCaseira() {
        // exigido pela JPA
    }

    public MedidaCaseira(Ingrediente ingrediente, String nome, BigDecimal quantidade, UnidadeMedida unidadeMedida) {
        this.ingrediente = ingrediente;
        this.nome = nome;
        this.quantidade = quantidade;
        this.unidadeMedida = unidadeMedida;
    }

    public Long getId() {
        return id;
    }

    public Ingrediente getIngrediente() {
        return ingrediente;
    }

    public String getNome() {
        return nome;
    }

    public BigDecimal getQuantidade() {
        return quantidade;
    }

    public UnidadeMedida getUnidadeMedida() {
        return unidadeMedida;
    }

    /** Converte uma quantidade de medidas para a unidade equivalente. Ex.: 2 xícaras -> 240 (g). */
    public BigDecimal equivalente(BigDecimal quantidadeDeMedidas) {
        return quantidadeDeMedidas.multiply(quantidade);
    }

    @Override
    public String toString() {
        return "MedidaCaseira{id=" + id + ", nome='" + nome + "', " + quantidade + " " + unidadeMedida + "}";
    }
}

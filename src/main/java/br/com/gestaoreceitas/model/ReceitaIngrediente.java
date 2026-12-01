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
 * Item de uma receita: qual ingrediente, quanto e em qual unidade.
 *
 * A unidade do item pode ser diferente da unidade de compra do ingrediente,
 * desde que compatível (ex.: compra em KG, uso em G). O custo do item é
 * calculado na camada service a partir do preço atual do ingrediente.
 *
 * Quando o item usa uma medida caseira (ex.: 2 xícaras), a quantidade é o número
 * de medidas e a unidadeMedida é a unidade equivalente da medida (ex.: G).
 */
@Entity
@Table(name = "receita_ingredientes",
        uniqueConstraints = @UniqueConstraint(name = "uk_receita_ingrediente",
                columnNames = {"receita_id", "ingrediente_id"}))
public class ReceitaIngrediente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receita_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_receita_ingredientes_receita"))
    private Receita receita;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ingrediente_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_receita_ingredientes_ingrediente"))
    private Ingrediente ingrediente;

    /** Medida caseira usada (opcional). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medida_id", foreignKey = @ForeignKey(name = "fk_receita_ingredientes_medida"))
    private MedidaCaseira medida;

    /** Quantidade usada: na unidadeMedida, ou em número de medidas quando há medida caseira. */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "unidade_medida", nullable = false, length = 10, columnDefinition = "VARCHAR(10)")
    private UnidadeMedida unidadeMedida;

    /** Custo calculado deste item (R$), com 4 casas para preservar a precisão. */
    @Column(nullable = false, precision = 15, scale = 4)
    private BigDecimal custo = BigDecimal.ZERO;

    protected ReceitaIngrediente() {
        // exigido pela JPA
    }

    public ReceitaIngrediente(Ingrediente ingrediente, BigDecimal quantidade, UnidadeMedida unidadeMedida) {
        this.ingrediente = ingrediente;
        this.quantidade = quantidade;
        this.unidadeMedida = unidadeMedida;
    }

    public ReceitaIngrediente(Ingrediente ingrediente, BigDecimal quantidade, MedidaCaseira medida) {
        this(ingrediente, quantidade, medida.getUnidadeMedida());
        this.medida = medida;
    }

    public Long getId() {
        return id;
    }

    public Receita getReceita() {
        return receita;
    }

    /** Use Receita.adicionarItem/removerItem em vez de chamar diretamente. */
    void setReceita(Receita receita) {
        this.receita = receita;
    }

    public Ingrediente getIngrediente() {
        return ingrediente;
    }

    public void setIngrediente(Ingrediente ingrediente) {
        this.ingrediente = ingrediente;
    }

    public BigDecimal getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(BigDecimal quantidade) {
        this.quantidade = quantidade;
    }

    public UnidadeMedida getUnidadeMedida() {
        return unidadeMedida;
    }

    public void setUnidadeMedida(UnidadeMedida unidadeMedida) {
        this.unidadeMedida = unidadeMedida;
    }

    public MedidaCaseira getMedida() {
        return medida;
    }

    /** Define a medida caseira (ou null) e ajusta a unidade para a unidade equivalente da medida. */
    public void usar(MedidaCaseira medida, UnidadeMedida unidadeMedida) {
        this.medida = medida;
        this.unidadeMedida = medida != null ? medida.getUnidadeMedida() : unidadeMedida;
    }

    /** Quantidade na unidadeMedida (2 xícaras de 120 g -> 240). */
    public BigDecimal getQuantidadeEquivalente() {
        return medida != null ? medida.equivalente(quantidade) : quantidade;
    }

    public BigDecimal getCusto() {
        return custo;
    }

    public void setCusto(BigDecimal custo) {
        this.custo = custo;
    }

    @Override
    public String toString() {
        return "ReceitaIngrediente{id=" + id + ", quantidade=" + quantidade + " " + unidadeMedida + "}";
    }
}

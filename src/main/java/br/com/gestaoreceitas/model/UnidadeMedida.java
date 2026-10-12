package br.com.gestaoreceitas.model;

import java.math.BigDecimal;

/**
 * Unidades de medida aceitas pelo sistema.
 *
 * Cada unidade conhece sua grandeza e o fator para a unidade base da grandeza
 * (grama para MASSA, mililitro para VOLUME, unidade para UNIDADE).
 * A conversão em si será feita na camada service.
 */
public enum UnidadeMedida {

    G("g", "Grama", Grandeza.MASSA, new BigDecimal("1")),
    KG("kg", "Quilograma", Grandeza.MASSA, new BigDecimal("1000")),
    ML("ml", "Mililitro", Grandeza.VOLUME, new BigDecimal("1")),
    L("L", "Litro", Grandeza.VOLUME, new BigDecimal("1000")),
    UN("un", "Unidade", Grandeza.UNIDADE, new BigDecimal("1"));

    private final String sigla;
    private final String descricao;
    private final Grandeza grandeza;
    private final BigDecimal fatorParaBase;

    UnidadeMedida(String sigla, String descricao, Grandeza grandeza, BigDecimal fatorParaBase) {
        this.sigla = sigla;
        this.descricao = descricao;
        this.grandeza = grandeza;
        this.fatorParaBase = fatorParaBase;
    }

    public String getSigla() {
        return sigla;
    }

    public String getDescricao() {
        return descricao;
    }

    public Grandeza getGrandeza() {
        return grandeza;
    }

    public BigDecimal getFatorParaBase() {
        return fatorParaBase;
    }

    /** Indica se é possível converter desta unidade para a outra. */
    public boolean isCompativelCom(UnidadeMedida outra) {
        return outra != null && this.grandeza == outra.grandeza;
    }
}

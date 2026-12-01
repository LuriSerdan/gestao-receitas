package br.com.gestaoreceitas.service;

import java.time.LocalDate;
import java.time.ZoneId;

/** Datas do sistema no fuso do Brasil (o servidor pode estar em outro fuso, ex.: UTC no Render). */
public final class Datas {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private Datas() {
    }

    public static LocalDate hoje() {
        return LocalDate.now(FUSO);
    }
}

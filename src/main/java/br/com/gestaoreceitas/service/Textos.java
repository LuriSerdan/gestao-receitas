package br.com.gestaoreceitas.service;

/** Utilitários de normalização de texto usados pelos serviços. */
final class Textos {

    private Textos() {
    }

    /** Remove espaços nas pontas e reduz espaços repetidos a um só ("  Bolo   de  milho " -> "Bolo de milho"). */
    static String normalizarNome(String nome) {
        return nome == null ? null : nome.trim().replaceAll("\\s+", " ");
    }

    /** Texto opcional: vazio vira null. */
    static String opcional(String texto) {
        if (texto == null) {
            return null;
        }
        String limpo = texto.trim();
        return limpo.isEmpty() ? null : limpo;
    }
}

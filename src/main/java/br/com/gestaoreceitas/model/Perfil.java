package br.com.gestaoreceitas.model;

/**
 * Perfis de acesso. O cadastro público cria apenas USUARIO;
 * ADMIN nunca é atribuído pelo cadastro público.
 */
public enum Perfil {
    USUARIO,
    ADMIN
}

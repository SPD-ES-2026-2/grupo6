package br.ufg.sate.desktop.service;

/** Falha de um caso de uso com mensagem própria para apresentação. */
public final class ServicoException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public enum Categoria {
        VALIDACAO,
        NAO_ENCONTRADO,
        DUPLICADO,
        REGRA_NEGOCIO,
        PERSISTENCIA
    }

    private final Categoria categoria;

    ServicoException(Categoria categoria, String mensagem) {
        this(categoria, mensagem, null);
    }

    ServicoException(Categoria categoria, String mensagem, Throwable causa) {
        super(mensagem, causa);
        this.categoria = categoria;
    }

    public Categoria getCategoria() {
        return categoria;
    }
}

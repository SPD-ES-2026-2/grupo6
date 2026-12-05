package br.ufg.sate.desktop.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import java.util.UUID;

/** Cliente identificado globalmente, com CPF textual normalizado. */
@DatabaseTable(tableName = "cliente")
public final class Cliente extends Entidade {
    @DatabaseField(canBeNull = false)
    private String nome;

    @DatabaseField(canBeNull = false, unique = true)
    private String cpf;

    @DatabaseField(canBeNull = false)
    private String telefone;

    @DatabaseField(canBeNull = false)
    private String email;

    Cliente() {
        // Usado pelo ORMLite durante a hidratação.
    }

    /** Cria um registro com uma nova identidade global. */
    public Cliente(String nome, String cpf, String telefone, String email) {
        this(UUID.randomUUID(), nome, cpf, telefone, email);
    }

    /** Cria um registro preservando um identificador fornecido pela origem. */
    public Cliente(UUID id, String nome, String cpf, String telefone, String email) {
        super(id);
        this.nome = textoObrigatorio(nome, "nome");
        this.cpf = normalizarCpf(cpf);
        this.telefone = textoObrigatorio(telefone, "telefone");
        this.email = textoObrigatorio(email, "email");
    }

    /** Retorna nome. */
    public String getNome() {
        return nome;
    }

    /** Retorna cpf. */
    public String getCpf() {
        return cpf;
    }

    /** Retorna telefone. */
    public String getTelefone() {
        return telefone;
    }

    /** Retorna email. */
    public String getEmail() {
        return email;
    }

    /** Aceita CPF com ou sem máscara e retorna os onze dígitos. */
    public static String normalizarCpf(String valor) {
        String cpf = textoObrigatorio(valor, "cpf");
        if (!cpf.matches("[0-9]{11}|[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2}")) {
            throw new IllegalArgumentException("CPF deve conter 11 dígitos, com ou sem máscara.");
        }
        return cpf.replace(".", "").replace("-", "");
    }
}

package br.ufg.sate.desktop.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;
import java.util.UUID;

/** Técnico que pode atender várias ordens de serviço. */
@DatabaseTable(tableName = "tecnico")
public final class Tecnico extends Entidade {
    @DatabaseField(canBeNull = false)
    private String nome;

    @DatabaseField(canBeNull = false)
    private String especialidade;

    @DatabaseField(canBeNull = false)
    private String telefone;

    @DatabaseField(canBeNull = false)
    private String email;

    Tecnico() {
        // Usado pelo ORMLite durante a hidratação.
    }

    /** Cria um registro com uma nova identidade global. */
    public Tecnico(String nome, String especialidade, String telefone, String email) {
        this(UUID.randomUUID(), nome, especialidade, telefone, email);
    }

    /** Cria um registro preservando um identificador fornecido pela origem. */
    public Tecnico(UUID id, String nome, String especialidade, String telefone, String email) {
        super(id);
        this.nome = textoObrigatorio(nome, "nome");
        this.especialidade = textoObrigatorio(especialidade, "especialidade");
        this.telefone = textoObrigatorio(telefone, "telefone");
        this.email = textoObrigatorio(email, "email");
    }

    /** Retorna nome. */
    public String getNome() {
        return nome;
    }

    /** Retorna especialidade. */
    public String getEspecialidade() {
        return especialidade;
    }

    /** Retorna telefone. */
    public String getTelefone() {
        return telefone;
    }

    /** Retorna email. */
    public String getEmail() {
        return email;
    }
}

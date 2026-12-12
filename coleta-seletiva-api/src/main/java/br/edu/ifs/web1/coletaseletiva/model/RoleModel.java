package br.edu.ifs.web1.coletaseletiva.model;

import br.edu.ifs.web1.coletaseletiva.services.contexto.TipoAtor;
import jakarta.persistence.*;

/** Perfil persistido: cada usuário tem exatamente uma role. */
@Entity
@Table(name = "role")
public class RoleModel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 20)
    private TipoAtor nome;

    public Long getId() { return id; }
    public TipoAtor getNome() { return nome; }
    public void setNome(TipoAtor nome) { this.nome = nome; }
}

package br.edu.ifs.web1.coletaseletiva.model;

import jakarta.persistence.*;

/** Credenciais ficam na conta; dados do morador/operador continuam nas tabelas próprias. */
@Entity
@Table(name = "usuario")
public class UsuarioModel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 160)
    private String email;
    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private RoleModel role;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "morador_id", unique = true)
    private MoradorModel morador;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operador_id", unique = true)
    private OperadorModel operador;
    @Column(nullable = false)
    private boolean ativo = true;

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSenhaHash() { return senhaHash; }
    public void setSenhaHash(String senhaHash) { this.senhaHash = senhaHash; }
    public RoleModel getRole() { return role; }
    public void setRole(RoleModel role) { this.role = role; }
    public MoradorModel getMorador() { return morador; }
    public void setMorador(MoradorModel morador) { this.morador = morador; }
    public OperadorModel getOperador() { return operador; }
    public void setOperador(OperadorModel operador) { this.operador = operador; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}

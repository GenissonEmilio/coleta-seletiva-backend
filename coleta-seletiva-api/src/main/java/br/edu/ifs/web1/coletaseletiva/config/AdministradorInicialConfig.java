package br.edu.ifs.web1.coletaseletiva.config;

import br.edu.ifs.web1.coletaseletiva.dto.auth.UsuarioRequest;
import br.edu.ifs.web1.coletaseletiva.repository.UsuarioRepository;
import br.edu.ifs.web1.coletaseletiva.services.auth.UsuarioService;
import br.edu.ifs.web1.coletaseletiva.services.contexto.TipoAtor;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Cria a primeira conta de forma optativa; nunca redefine senha nem promove conta existente. */
@Component
public class AdministradorInicialConfig implements ApplicationRunner {
    private final UsuarioRepository usuarios;
    private final UsuarioService contas;
    private final Validator validator;
    private final String email;
    private final String senha;

    public AdministradorInicialConfig(UsuarioRepository usuarios, UsuarioService contas, Validator validator,
            @Value("${APP_ADMIN_EMAIL:}") String email, @Value("${APP_ADMIN_PASSWORD:}") String senha) {
        this.usuarios = usuarios; this.contas = contas; this.validator = validator;
        this.email = email; this.senha = senha;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() && senha.isBlank()) return;
        if (email.isBlank() || senha.isBlank()) throw new IllegalStateException("Configure APP_ADMIN_EMAIL e APP_ADMIN_PASSWORD juntos.");
        var request = new UsuarioRequest(email, senha, TipoAtor.ADMINISTRADOR, null, null);
        if (!validator.validate(request).isEmpty()) throw new IllegalStateException("Credenciais iniciais inválidas.");
        UsuarioService.validarSenha(senha);
        var existente = usuarios.findByEmail(UsuarioService.normalizarEmail(email));
        if (existente.isPresent()) {
            if (existente.get().getRole().getNome() != TipoAtor.ADMINISTRADOR) {
                throw new IllegalStateException("APP_ADMIN_EMAIL já pertence a outra role.");
            }
            return;
        }
        contas.criar(request);
    }
}

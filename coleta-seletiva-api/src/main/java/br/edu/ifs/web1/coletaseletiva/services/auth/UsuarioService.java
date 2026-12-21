package br.edu.ifs.web1.coletaseletiva.services.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import br.edu.ifs.web1.coletaseletiva.dto.auth.*;
import br.edu.ifs.web1.coletaseletiva.exception.*;
import br.edu.ifs.web1.coletaseletiva.model.*;
import br.edu.ifs.web1.coletaseletiva.repository.*;
import br.edu.ifs.web1.coletaseletiva.services.contexto.TipoAtor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final RoleRepository roles;
    private final MoradorRepository moradores;
    private final OperadorRepository operadores;
    private final PasswordEncoder senhas;

    public UsuarioService(UsuarioRepository usuarios, RoleRepository roles, MoradorRepository moradores,
            OperadorRepository operadores, PasswordEncoder senhas) {
        this.usuarios = usuarios; this.roles = roles; this.moradores = moradores;
        this.operadores = operadores; this.senhas = senhas;
    }

    @Transactional
    public UsuarioResponse criar(UsuarioRequest request) {
        return UsuarioResponse.de(criarConta(request));
    }

    @Transactional
    public UsuarioModel cadastrarMorador(CadastroRequest request) {
        String email = normalizarEmail(request.email());
        verificarEmail(email);
        if (moradores.existsByEmail(email)) {
            throw new RegraNegocioException(CodigoErro.DUPLICIDADE,
                    "E-mail já cadastrado. Solicite ao administrador a criação da conta vinculada.");
        }
        validarSenha(request.senha());
        var morador = new MoradorModel();
        morador.setNome(request.nome().trim()); morador.setEmail(email); morador.setTelefone(request.telefone());
        moradores.save(morador);
        return criarConta(new UsuarioRequest(email, request.senha(), TipoAtor.MORADOR, morador.getId(), null));
    }

    private UsuarioModel criarConta(UsuarioRequest request) {
        String email = normalizarEmail(request.email());
        verificarEmail(email); validarSenha(request.senha());
        var usuario = new UsuarioModel();
        usuario.setEmail(email); usuario.setSenhaHash(senhas.encode(request.senha()));
        usuario.setRole(roles.findByNome(request.role()).orElseThrow(() ->
                new IllegalStateException("Migração de roles não foi executada.")));
        switch (request.role()) {
            case ADMINISTRADOR -> {
                if (request.moradorId() != null || request.operadorId() != null) throw vinculoInvalido();
            }
            case MORADOR -> {
                if (request.moradorId() == null || request.operadorId() != null) throw vinculoInvalido();
                var morador = moradores.findById(request.moradorId()).filter(MoradorModel::isAtivo)
                        .orElseThrow(UsuarioService::vinculoInvalido);
                if (usuarios.existsByMoradorId(morador.getId())) throw vinculoDuplicado();
                usuario.setMorador(morador);
            }
            case OPERADOR -> {
                if (request.operadorId() == null || request.moradorId() != null) throw vinculoInvalido();
                var operador = operadores.findById(request.operadorId()).filter(OperadorModel::isAtivo)
                        .orElseThrow(UsuarioService::vinculoInvalido);
                if (usuarios.existsByOperadorId(operador.getId())) throw vinculoDuplicado();
                usuario.setOperador(operador);
            }
        }
        return usuarios.saveAndFlush(usuario);
    }

    private void verificarEmail(String email) {
        if (usuarios.existsByEmail(email)) throw new RegraNegocioException(CodigoErro.DUPLICIDADE, "E-mail já cadastrado.");
    }

    public static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** BCrypt limita entradas a 72 bytes, incluindo caracteres UTF-8. */
    public static void validarSenha(String senha) {
        if (senha == null || senha.length() < 8 || senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RegraNegocioException(CodigoErro.ENTRADA_INVALIDA, "Senha deve ter pelo menos 8 caracteres e no máximo 72 bytes UTF-8.");
        }
    }

    private static RegraNegocioException vinculoInvalido() {
        return new RegraNegocioException(CodigoErro.ENTRADA_INVALIDA, "Informe somente o vínculo ativo correspondente à role da conta.");
    }
    private static RegraNegocioException vinculoDuplicado() {
        return new RegraNegocioException(CodigoErro.DUPLICIDADE, "Cadastro já vinculado a uma conta.");
    }
}

package br.edu.ifs.web1.coletaseletiva.services.auth;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import br.edu.ifs.web1.coletaseletiva.dto.auth.*;
import br.edu.ifs.web1.coletaseletiva.dto.contexto.ContextoResponse;
import br.edu.ifs.web1.coletaseletiva.exception.AcessoNegadoException;
import br.edu.ifs.web1.coletaseletiva.model.UsuarioModel;
import br.edu.ifs.web1.coletaseletiva.repository.UsuarioRepository;
import br.edu.ifs.web1.coletaseletiva.security.CredenciaisInvalidasException;
import br.edu.ifs.web1.coletaseletiva.services.contexto.ContextoService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AutenticacaoService {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder senhas;
    private final JwtEncoder tokens;
    private final Clock relogio;
    private final ContextoService contextos;
    private final UsuarioService cadastro;
    private final String hashAusente;

    public AutenticacaoService(UsuarioRepository usuarios, PasswordEncoder senhas, JwtEncoder tokens,
            Clock relogio, ContextoService contextos, UsuarioService cadastro) {
        this.usuarios = usuarios; this.senhas = senhas; this.tokens = tokens;
        this.relogio = relogio; this.contextos = contextos; this.cadastro = cadastro;
        this.hashAusente = senhas.encode(java.util.UUID.randomUUID().toString());
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        var usuario = usuarios.findByEmail(UsuarioService.normalizarEmail(request.email())).orElse(null);
        // Mesmo custo BCrypt para e-mail inexistente; erro não revela se a conta existe.
        String hash = usuario == null ? hashAusente : usuario.getSenhaHash();
        if (request.senha().getBytes(StandardCharsets.UTF_8).length > 72 || !senhas.matches(request.senha(), hash)
                || usuario == null || !usuario.isAtivo()) throw new CredenciaisInvalidasException();
        return emitir(usuario);
    }

    @Transactional
    public LoginResponse cadastrar(CadastroRequest request) {
        return emitir(cadastro.cadastrarMorador(request));
    }

    private LoginResponse emitir(UsuarioModel usuario) {
        br.edu.ifs.web1.coletaseletiva.services.contexto.ContextoAtor ator;
        try {
            ator = contextos.resolverUsuario(usuario.getId()).contexto();
        } catch (AcessoNegadoException ex) {
            throw new CredenciaisInvalidasException();
        }
        var agora = relogio.instant();
        var expiraEm = agora.plus(1, ChronoUnit.HOURS);
        var claims = JwtClaimsSet.builder().issuer("coleta-seletiva-api").subject(usuario.getId().toString())
                .issuedAt(agora).expiresAt(expiraEm).build();
        String token = tokens.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new LoginResponse(token, "Bearer", expiraEm,
                new ContextoResponse(ator.tipo(), ator.id(), ator.nome(), ator.pontoIds().stream().sorted().toList()));
    }
}

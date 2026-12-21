package br.edu.ifs.web1.coletaseletiva.services.contexto;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifs.web1.coletaseletiva.exception.AcessoNegadoException;
import br.edu.ifs.web1.coletaseletiva.model.OperadorModel;
import br.edu.ifs.web1.coletaseletiva.model.PontoModel;
import br.edu.ifs.web1.coletaseletiva.repository.UsuarioRepository;
import br.edu.ifs.web1.coletaseletiva.model.UsuarioModel;
import br.edu.ifs.web1.coletaseletiva.security.UsuarioAutenticado;
import org.springframework.security.core.context.SecurityContextHolder;

/** Contexto e permissões de negócio da conta autenticada, com vínculos conferidos no banco. */
@Service
public class ContextoService {

    private final UsuarioRepository usuarioRepository;

    public ContextoService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    /** Usa somente a identidade autenticada. Cabeçalhos enviados pelo cliente não selecionam ator. */
    @Transactional(readOnly = true)
    public ContextoAtor resolver() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw atorDesconhecido();
        }
        if (auth.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return usuario.contexto();
        }
        try {
            return resolverUsuario(Long.parseLong(auth.getName())).contexto();
        } catch (NumberFormatException ex) {
            throw atorDesconhecido();
        }
    }

    /** Chamado pelo resource server a cada requisição, sem confiar em role gravada no JWT. */
    @Transactional(readOnly = true)
    public UsuarioAutenticado resolverUsuario(Long usuarioId) {
        var usuario = usuarioRepository.findById(usuarioId).filter(UsuarioModel::isAtivo)
                .orElseThrow(ContextoService::atorDesconhecido);
        ContextoAtor ator = switch (usuario.getRole().getNome()) {
            case ADMINISTRADOR -> {
                if (usuario.getMorador() != null || usuario.getOperador() != null) throw atorDesconhecido();
                yield new ContextoAtor(TipoAtor.ADMINISTRADOR, null, "Administrador", Set.of());
            }
            case MORADOR -> {
                var morador = usuario.getMorador();
                if (morador == null || !morador.isAtivo() || usuario.getOperador() != null) throw atorDesconhecido();
                yield new ContextoAtor(TipoAtor.MORADOR, morador.getId(), morador.getNome(), Set.of());
            }
            case OPERADOR -> {
                var operador = usuario.getOperador();
                if (operador == null || !operador.isAtivo() || usuario.getMorador() != null) throw atorDesconhecido();
                yield contextoDoOperador(operador);
            }
        };
        return new UsuarioAutenticado(usuario.getId(), ator);
    }

    public void exigirAdministrador(ContextoAtor ator) {
        if (!ator.is(TipoAtor.ADMINISTRADOR)) {
            throw new AcessoNegadoException("Operação permitida apenas ao administrador.");
        }
    }

    /** Criar e corrigir solicitação é ação do morador (seção 3 do PDF). */
    public void exigirMorador(ContextoAtor ator) {
        if (!ator.is(TipoAtor.MORADOR)) {
            throw new AcessoNegadoException("Operação permitida apenas ao morador.");
        }
    }

    /** O administrador vê qualquer operador; o operador só vê a si mesmo. */
    public void exigirAdministradorOuProprioOperador(ContextoAtor ator, Long operadorId) {
        boolean proprio = ator.is(TipoAtor.OPERADOR) && ator.id().equals(operadorId);
        if (!ator.is(TipoAtor.ADMINISTRADOR) && !proprio) {
            throw new AcessoNegadoException("Operador só pode consultar os próprios dados.");
        }
    }

    public void exigirAdministradorOuProprioMorador(ContextoAtor ator, Long moradorId) {
        if (!ator.is(TipoAtor.ADMINISTRADOR)) {
            exigirMoradorDono(ator, moradorId);
        }
    }

    /** Para as ações do operador (API-12/API-13): só no ponto ao qual ele está vinculado (RF07). */
    public void exigirOperadorDoPonto(ContextoAtor ator, Long pontoId) {
        if (!ator.is(TipoAtor.OPERADOR) || !ator.pontoIds().contains(pontoId)) {
            throw new AcessoNegadoException("Operador não está vinculado a este ponto.");
        }
    }

    /** Para as consultas do morador (API-10/API-11): só os próprios registros. */
    public void exigirMoradorDono(ContextoAtor ator, Long moradorId) {
        if (!ator.is(TipoAtor.MORADOR) || !ator.id().equals(moradorId)) {
            throw new AcessoNegadoException("Morador só pode acessar os próprios registros.");
        }
    }

    private static ContextoAtor contextoDoOperador(OperadorModel operador) {
        Set<Long> pontoIds = operador.getPontos().stream().map(PontoModel::getId).collect(Collectors.toSet());
        return new ContextoAtor(TipoAtor.OPERADOR, operador.getId(), operador.getNome(), pontoIds);
    }

    private static AcessoNegadoException atorDesconhecido() {
        return new AcessoNegadoException("Conta ou vínculo indisponível para acesso.");
    }
}

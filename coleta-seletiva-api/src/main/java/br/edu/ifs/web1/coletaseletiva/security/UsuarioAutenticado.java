package br.edu.ifs.web1.coletaseletiva.security;

import java.security.Principal;
import br.edu.ifs.web1.coletaseletiva.services.contexto.ContextoAtor;

/** Identidade e contexto consultados no banco depois de validar a assinatura do JWT. */
public record UsuarioAutenticado(Long usuarioId, ContextoAtor contexto) implements Principal {
    @Override public String getName() { return usuarioId.toString(); }
}

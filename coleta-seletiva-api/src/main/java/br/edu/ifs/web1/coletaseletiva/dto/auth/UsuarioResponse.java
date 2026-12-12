package br.edu.ifs.web1.coletaseletiva.dto.auth;

import br.edu.ifs.web1.coletaseletiva.model.UsuarioModel;
import br.edu.ifs.web1.coletaseletiva.services.contexto.TipoAtor;

public record UsuarioResponse(Long id, String email, TipoAtor role, Long moradorId, Long operadorId, boolean ativo) {
    public static UsuarioResponse de(UsuarioModel u) {
        return new UsuarioResponse(u.getId(), u.getEmail(), u.getRole().getNome(),
                u.getMorador() == null ? null : u.getMorador().getId(),
                u.getOperador() == null ? null : u.getOperador().getId(), u.isAtivo());
    }
}

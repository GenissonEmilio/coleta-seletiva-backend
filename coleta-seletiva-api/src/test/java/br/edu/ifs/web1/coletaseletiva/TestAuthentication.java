package br.edu.ifs.web1.coletaseletiva;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Cria uma conta de teste vinculada ao ator já gravado nos fixtures. */
public final class TestAuthentication {
    private TestAuthentication() {}

    public static RequestPostProcessor autenticado(JdbcTemplate jdbc, String tipo, Long atorId) {
        String email = "teste." + tipo.toLowerCase() + "." + (atorId == null ? "admin" : atorId) + "@exemplo.test";
        Long moradorId = "MORADOR".equals(tipo) ? atorId : null;
        Long operadorId = "OPERADOR".equals(tipo) ? atorId : null;
        jdbc.update("""
                insert into usuario (email, senha_hash, role_id, morador_id, operador_id, ativo)
                values (?, 'hash-de-teste', (select id from role where nome = ?), ?, ?, true)
                on conflict (email) do update set senha_hash = excluded.senha_hash,
                    role_id = excluded.role_id, morador_id = excluded.morador_id,
                    operador_id = excluded.operador_id, ativo = true
                """, email, tipo, moradorId, operadorId);
        Long usuarioId = jdbc.queryForObject("select id from usuario where email = ?", Long.class, email);
        return SecurityMockMvcRequestPostProcessors.user(usuarioId.toString())
                .authorities(new SimpleGrantedAuthority("ROLE_" + tipo));
    }
}

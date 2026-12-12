package br.edu.ifs.web1.coletaseletiva.dto.auth;

import java.time.Instant;
import br.edu.ifs.web1.coletaseletiva.dto.contexto.ContextoResponse;

public record LoginResponse(String token, String tipo, Instant expiraEm, ContextoResponse contexto) { }

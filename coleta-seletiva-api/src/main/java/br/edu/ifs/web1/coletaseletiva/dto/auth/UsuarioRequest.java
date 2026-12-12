package br.edu.ifs.web1.coletaseletiva.dto.auth;

import br.edu.ifs.web1.coletaseletiva.services.contexto.TipoAtor;
import jakarta.validation.constraints.*;

public record UsuarioRequest(@NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Size(min = 8, max = 72) String senha,
        @NotNull TipoAtor role, @Positive Long moradorId, @Positive Long operadorId) { }

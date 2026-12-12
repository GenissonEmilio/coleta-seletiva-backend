package br.edu.ifs.web1.coletaseletiva.dto.auth;

import jakarta.validation.constraints.*;

public record LoginRequest(@NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Size(max = 72) String senha) { }

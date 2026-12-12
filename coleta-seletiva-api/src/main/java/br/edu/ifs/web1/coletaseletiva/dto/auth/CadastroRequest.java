package br.edu.ifs.web1.coletaseletiva.dto.auth;

import jakarta.validation.constraints.*;

/** Cadastro público só cria MORADOR, sem aceitar role ou vínculo fornecido pelo cliente. */
public record CadastroRequest(@NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Size(min = 8, max = 72) String senha,
        @Size(max = 20) String telefone) { }

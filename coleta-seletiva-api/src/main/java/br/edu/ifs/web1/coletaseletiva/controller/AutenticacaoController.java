package br.edu.ifs.web1.coletaseletiva.controller;

import br.edu.ifs.web1.coletaseletiva.dto.auth.*;
import br.edu.ifs.web1.coletaseletiva.services.auth.AutenticacaoService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@SecurityRequirements
@RequestMapping("/api/v1/auth")
public class AutenticacaoController {
    private final AutenticacaoService autenticacao;
    public AutenticacaoController(AutenticacaoService autenticacao) { this.autenticacao = autenticacao; }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) { return autenticacao.login(request); }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginResponse cadastrar(@Valid @RequestBody CadastroRequest request) { return autenticacao.cadastrar(request); }
}

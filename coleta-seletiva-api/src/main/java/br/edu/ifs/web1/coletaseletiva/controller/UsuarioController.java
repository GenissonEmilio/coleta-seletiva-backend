package br.edu.ifs.web1.coletaseletiva.controller;

import br.edu.ifs.web1.coletaseletiva.dto.auth.*;
import br.edu.ifs.web1.coletaseletiva.services.auth.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {
    private final UsuarioService usuarios;
    public UsuarioController(UsuarioService usuarios) { this.usuarios = usuarios; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse criar(@Valid @RequestBody UsuarioRequest request) { return usuarios.criar(request); }
}

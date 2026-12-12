package br.edu.ifs.web1.coletaseletiva.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.ifs.web1.coletaseletiva.dto.contexto.ContextoResponse;
import br.edu.ifs.web1.coletaseletiva.services.contexto.ContextoAtor;
import br.edu.ifs.web1.coletaseletiva.services.contexto.ContextoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/contexto")
@Tag(name = "Contexto", description = "Perfil e vínculos da conta autenticada")
public class ContextoController {

    private final ContextoService contextoService;

    public ContextoController(ContextoService contextoService) {
        this.contextoService = contextoService;
    }

    @GetMapping
    @Operation(summary = "Mostra o perfil e os pontos da conta autenticada")
    public ContextoResponse atual() {
        ContextoAtor ator = contextoService.resolver();
        return new ContextoResponse(ator.tipo(), ator.id(), ator.nome(), ator.pontoIds().stream().sorted().toList());
    }
}

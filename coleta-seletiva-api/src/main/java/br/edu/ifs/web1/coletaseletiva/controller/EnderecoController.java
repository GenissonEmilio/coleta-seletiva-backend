package br.edu.ifs.web1.coletaseletiva.controller;

import java.net.URI;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Pageable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.web.PageableDefault;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import br.edu.ifs.web1.coletaseletiva.exception.EntradaInvalidaException;
import br.edu.ifs.web1.coletaseletiva.dto.endereco.EnderecoRequest;
import br.edu.ifs.web1.coletaseletiva.dto.endereco.EnderecoResponse;
import br.edu.ifs.web1.coletaseletiva.services.endereco.EnderecoService;

import br.edu.ifs.web1.coletaseletiva.services.contexto.ContextoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/moradores/{moradorId}/enderecos")
@Tag(name = "Endereços", description = "Endereços de um morador; cada endereço pertence a um único morador")
public class EnderecoController {

    private final EnderecoService enderecoService;
    private final ContextoService contextoService;

    public EnderecoController(EnderecoService enderecoService, ContextoService contextoService) {
        this.enderecoService = enderecoService;
        this.contextoService = contextoService;
    }

    @PostMapping
    @Operation(summary = "Cadastra um endereço para o morador")
    public ResponseEntity<EnderecoResponse> cadastrar(@PathVariable Long moradorId,
            @Valid @RequestBody EnderecoRequest request) {
        contextoService.exigirAdministradorOuProprioMorador(contextoService.resolver(), moradorId);
        EnderecoResponse endereco = enderecoService.cadastrar(moradorId, request);
        URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(endereco.id()).toUri();
        return ResponseEntity.created(localizacao).body(endereco);
    }

    @GetMapping
    @Operation(summary = "Lista, em páginas, os endereços do morador")
    public Page<EnderecoResponse> listar(@PathVariable Long moradorId,
            // Valida valores brutos: o resolver Pageable normaliza números fora do intervalo.
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @PageableDefault(size = 20, sort = {"id"}) @ParameterObject Pageable pageable) {
        if (pageable.getSort().stream()
                .anyMatch(order -> !java.util.Set.of("id").contains(order.getProperty()))) {
            throw new EntradaInvalidaException("sort", "campo de ordenação não permitido");
        }
        if (pageable.getSort().getOrderFor("id") == null) {
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                    pageable.getSort().and(Sort.by("id")));
        }

        contextoService.exigirAdministradorOuProprioMorador(contextoService.resolver(), moradorId);
        return enderecoService.listar(moradorId, pageable);
    }

    @PutMapping("/{enderecoId}")
    @Operation(summary = "Atualiza um endereço do morador; endereço de outro morador responde 404")
    public EnderecoResponse atualizar(@PathVariable Long moradorId, @PathVariable Long enderecoId,
            @Valid @RequestBody EnderecoRequest request) {
        contextoService.exigirAdministradorOuProprioMorador(contextoService.resolver(), moradorId);
        return enderecoService.atualizar(moradorId, enderecoId, request);
    }
}

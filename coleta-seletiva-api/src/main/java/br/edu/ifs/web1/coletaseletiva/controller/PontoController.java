package br.edu.ifs.web1.coletaseletiva.controller;

import java.net.URI;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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
import org.springframework.data.web.SortDefault;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import br.edu.ifs.web1.coletaseletiva.exception.EntradaInvalidaException;
import br.edu.ifs.web1.coletaseletiva.dto.ponto.PontoRequest;
import br.edu.ifs.web1.coletaseletiva.dto.ponto.PontoResponse;
import br.edu.ifs.web1.coletaseletiva.dto.ponto.PontoSituacaoRequest;
import br.edu.ifs.web1.coletaseletiva.services.ponto.PontoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/pontos")
@Tag(name = "Pontos de coleta", description = "Cadastro administrativo de pontos de coleta, incluindo pontos inativos")
public class PontoController {

    private final PontoService pontoService;

    public PontoController(PontoService pontoService) {
        this.pontoService = pontoService;
    }

    @PostMapping
    @Operation(summary = "Cadastra um ponto de coleta ativo")
    public ResponseEntity<PontoResponse> cadastrar(@Valid @RequestBody PontoRequest request) {
        PontoResponse ponto = pontoService.cadastrar(request);
        URI localizacao = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(ponto.id()).toUri();
        return ResponseEntity.created(localizacao).body(ponto);
    }

    @GetMapping
    @Operation(summary = "Lista pontos de coleta por nome, com paginação e filtro opcional de situação")
    public Page<PontoResponse> listar(@RequestParam(required = false) Boolean ativo,
            // Valida valores brutos: o resolver Pageable normaliza números fora do intervalo.
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @PageableDefault(size = 20)
            @SortDefault.SortDefaults({@SortDefault(sort = "nome", caseSensitive = false),
                    @SortDefault(sort = "id")}) @ParameterObject Pageable pageable) {
        if (pageable.getSort().stream()
                .anyMatch(order -> !java.util.Set.of("nome", "id").contains(order.getProperty()))) {
            throw new EntradaInvalidaException("sort", "campo de ordenação não permitido");
        }
        if (pageable.getSort().getOrderFor("id") == null) {
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                    pageable.getSort().and(Sort.by("id")));
        }

        return pontoService.listar(ativo, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalha um ponto de coleta, inclusive se estiver inativo")
    public PontoResponse buscar(@PathVariable Long id) {
        return pontoService.buscar(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza os dados de um ponto de coleta sem alterar sua situação")
    public PontoResponse atualizar(@PathVariable Long id, @Valid @RequestBody PontoRequest request) {
        return pontoService.atualizar(id, request);
    }

    @PatchMapping("/{id}/situacao")
    @Operation(summary = "Inativa ou reativa um ponto de coleta, preservando seu cadastro",
            description = "A inativação retorna 409 quando houver solicitações abertas no ponto")
    public PontoResponse alterarSituacao(@PathVariable Long id, @Valid @RequestBody PontoSituacaoRequest request) {
        return pontoService.alterarSituacao(id, request);
    }
}

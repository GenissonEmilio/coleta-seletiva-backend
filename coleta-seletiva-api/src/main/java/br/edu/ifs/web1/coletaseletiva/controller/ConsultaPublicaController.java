package br.edu.ifs.web1.coletaseletiva.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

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
import br.edu.ifs.web1.coletaseletiva.dto.material.MaterialResponse;
import br.edu.ifs.web1.coletaseletiva.dto.publico.PontoPublicoDetalheResponse;
import br.edu.ifs.web1.coletaseletiva.dto.publico.PontoPublicoResponse;
import br.edu.ifs.web1.coletaseletiva.services.publico.ConsultaPublicaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@SecurityRequirements
@RequestMapping("/api/v1/publico")
@Tag(name = "Consulta pública", description = "Pontos e materiais ativos, sem dados de moradores ou operadores")
public class ConsultaPublicaController {

    private final ConsultaPublicaService consultaPublicaService;

    public ConsultaPublicaController(ConsultaPublicaService consultaPublicaService) {
        this.consultaPublicaService = consultaPublicaService;
    }

    @GetMapping("/pontos")
    @Operation(summary = "Busca pontos ativos por nome (contém), município, bairro e material aceito",
            description = "Filtros opcionais e combináveis, sem diferenciar maiúsculas. Ordem por nome e id")
    public Page<PontoPublicoResponse> buscarPontos(@RequestParam(required = false) String nome,
            @RequestParam(required = false) String municipio,
            @RequestParam(required = false) String bairro,
            @RequestParam(required = false) Long materialId,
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

        return consultaPublicaService.buscarPontos(nome, municipio, bairro, materialId,
                pageable);
    }

    @GetMapping("/pontos/{id}")
    @Operation(summary = "Detalha um ponto ativo com endereço, contato, horários e materiais aceitos",
            description = "Ponto inativo responde 404, como se não existisse")
    public PontoPublicoDetalheResponse detalharPonto(@PathVariable Long id) {
        return consultaPublicaService.detalharPonto(id);
    }

    @GetMapping("/materiais")
    @Operation(summary = "Lista os materiais ativos, por nome, com unidade e orientação de preparo")
    public Page<MaterialResponse> listarMateriais(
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

        return consultaPublicaService.listarMateriais(pageable);
    }
}

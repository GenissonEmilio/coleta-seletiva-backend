package br.edu.ifs.web1.coletaseletiva.services.indicador;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import br.edu.ifs.web1.coletaseletiva.dto.indicador.RecolhimentoPorMaterialResponse;
import br.edu.ifs.web1.coletaseletiva.dto.indicador.SolicitacoesPorSituacaoResponse;
import br.edu.ifs.web1.coletaseletiva.exception.EntradaInvalidaException;
import br.edu.ifs.web1.coletaseletiva.model.SituacaoSolicitacao;
import br.edu.ifs.web1.coletaseletiva.repository.SolicitacaoRepository;

@Service
public class IndicadorService {

    private final SolicitacaoRepository solicitacaoRepository;

    public IndicadorService(SolicitacaoRepository solicitacaoRepository) {
        this.solicitacaoRepository = solicitacaoRepository;
    }

    public List<SolicitacoesPorSituacaoResponse> contarSolicitacoes(OffsetDateTime inicio, OffsetDateTime fim) {
        validarPeriodo(inicio, fim);
        Map<SituacaoSolicitacao, Long> totais = new EnumMap<>(SituacaoSolicitacao.class);
        solicitacaoRepository.contarPorSituacao(inicio, fim)
                .forEach(linha -> totais.put(linha.situacao(), linha.total()));
        return Arrays.stream(SituacaoSolicitacao.values())
                .map(situacao -> new SolicitacoesPorSituacaoResponse(situacao, totais.getOrDefault(situacao, 0L)))
                .toList();
    }

    public Page<RecolhimentoPorMaterialResponse> somarRecolhimentos(
            OffsetDateTime inicio, OffsetDateTime fim, Pageable pagina) {
        validarPeriodo(inicio, fim);
        return solicitacaoRepository.somarRecolhimentos(inicio, fim, pagina);
    }

    private void validarPeriodo(OffsetDateTime inicio, OffsetDateTime fim) {
        if (inicio != null && fim != null && !inicio.isBefore(fim)) {
            throw new EntradaInvalidaException("fim", "deve ser posterior ao início");
        }
    }
}

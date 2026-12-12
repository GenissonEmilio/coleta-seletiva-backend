package br.edu.ifs.web1.coletaseletiva.services.contexto;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifs.web1.coletaseletiva.dto.contexto.ContextoResponse;
import br.edu.ifs.web1.coletaseletiva.dto.auth.UsuarioRequest;
import br.edu.ifs.web1.coletaseletiva.repository.UsuarioRepository;
import br.edu.ifs.web1.coletaseletiva.services.auth.UsuarioService;
import br.edu.ifs.web1.coletaseletiva.model.MoradorModel;
import br.edu.ifs.web1.coletaseletiva.model.OperadorModel;
import br.edu.ifs.web1.coletaseletiva.model.PontoModel;
import br.edu.ifs.web1.coletaseletiva.repository.MoradorRepository;
import br.edu.ifs.web1.coletaseletiva.repository.OperadorRepository;
import br.edu.ifs.web1.coletaseletiva.repository.PontoRepository;

/**
 * Só existe no perfil local "demo". Ao subir, cria atores e pontos fictícios (uma vez só)
 * e, quando DEMO_PASSWORD está configurada, cria suas contas sem redefinir credenciais existentes.
 */
@Service
@Profile("demo")
public class DadosDemoService implements ApplicationRunner {

    static final String EMAIL_ADMIN = "admin@demo.exemplo.org";
    static final String EMAIL_MORADORA = "maria@demo.exemplo.org";
    static final String EMAIL_OPERADORA_A = "ana@demo.exemplo.org";
    static final String EMAIL_OPERADOR_B = "bruno@demo.exemplo.org";

    private final MoradorRepository moradorRepository;
    private final OperadorRepository operadorRepository;
    private final PontoRepository pontoRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final String senhaDemo;

    public DadosDemoService(MoradorRepository moradorRepository, OperadorRepository operadorRepository,
            PontoRepository pontoRepository, UsuarioRepository usuarioRepository, UsuarioService usuarioService,
            @Value("${DEMO_PASSWORD:}") String senhaDemo) {
        this.moradorRepository = moradorRepository;
        this.operadorRepository = operadorRepository;
        this.pontoRepository = pontoRepository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.senhaDemo = senhaDemo;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        MoradorModel moradora = moradorRepository.findByEmail(EMAIL_MORADORA).orElseGet(() -> {
            var morador = new MoradorModel();
            morador.setNome("Maria Demonstração");
            morador.setEmail(EMAIL_MORADORA);
            return moradorRepository.save(morador);
        });
        var ana = operadorRepository.findByEmail(EMAIL_OPERADORA_A).orElseGet(() -> criarOperador(
                "Ana Operadora (ponto A)", EMAIL_OPERADORA_A, criarPonto("Ecoponto Demo A", "Centro")));
        var bruno = operadorRepository.findByEmail(EMAIL_OPERADOR_B).orElseGet(() -> criarOperador(
                "Bruno Operador (ponto B)", EMAIL_OPERADOR_B, criarPonto("Ecoponto Demo B", "Norte")));
        // Somente o perfil demo aceita essa senha; contas existentes nunca têm sua senha redefinida.
        if (!senhaDemo.isBlank()) {
            UsuarioService.validarSenha(senhaDemo);
            criarContaSeAusente(EMAIL_ADMIN, TipoAtor.ADMINISTRADOR, null, null);
            criarContaSeAusente(EMAIL_MORADORA, TipoAtor.MORADOR, moradora.getId(), null);
            criarContaSeAusente(EMAIL_OPERADORA_A, TipoAtor.OPERADOR, null, ana.getId());
            criarContaSeAusente(EMAIL_OPERADOR_B, TipoAtor.OPERADOR, null, bruno.getId());
        }
    }

    private void criarContaSeAusente(String email, TipoAtor role, Long moradorId, Long operadorId) {
        if (!usuarioRepository.existsByEmail(email)) {
            usuarioService.criar(new UsuarioRequest(email, senhaDemo, role, moradorId, operadorId));
        }
    }

    @Transactional(readOnly = true)
    public List<ContextoResponse> listarAtores() {
        List<ContextoResponse> atores = new ArrayList<>();
        atores.add(new ContextoResponse(TipoAtor.ADMINISTRADOR, null, "Administrador", List.of()));
        moradorRepository.findByEmail(EMAIL_MORADORA).ifPresent(morador -> atores.add(
                new ContextoResponse(TipoAtor.MORADOR, morador.getId(), morador.getNome(), List.of())));
        for (String email : List.of(EMAIL_OPERADORA_A, EMAIL_OPERADOR_B)) {
            operadorRepository.findByEmail(email).ifPresent(operador -> atores.add(new ContextoResponse(
                    TipoAtor.OPERADOR, operador.getId(), operador.getNome(),
                    operador.getPontos().stream().map(PontoModel::getId).sorted().toList())));
        }
        return atores;
    }

    private PontoModel criarPonto(String nome, String bairro) {
        var existente = pontoRepository.findAll().stream().filter(p -> p.getNome().equals(nome)).findFirst();
        if (existente.isPresent()) return existente.get();
        PontoModel ponto = new PontoModel();
        ponto.setNome(nome);
        ponto.setLogradouro("Rua Fictícia");
        ponto.setNumero("100");
        ponto.setBairro(bairro);
        ponto.setMunicipio("Cidade Demonstração");
        ponto.setUf("SE");
        ponto.setCep("49000000");
        ponto.setContato("contato@demo.exemplo.org");
        ponto.setHorarios("Seg a sex, 8h às 17h");
        ponto.setRecolhimentoDomiciliar(true);
        return pontoRepository.save(ponto);
    }

    private OperadorModel criarOperador(String nome, String email, PontoModel ponto) {
        OperadorModel operador = new OperadorModel();
        operador.setNome(nome);
        operador.setEmail(email);
        operador.getPontos().add(ponto);
        return operadorRepository.save(operador);
    }
}

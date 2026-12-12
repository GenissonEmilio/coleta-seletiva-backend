package br.edu.ifs.web1.coletaseletiva.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.Instant;
import br.edu.ifs.web1.coletaseletiva.dto.auth.UsuarioRequest;
import br.edu.ifs.web1.coletaseletiva.services.auth.UsuarioService;
import br.edu.ifs.web1.coletaseletiva.services.contexto.TipoAtor;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Exercita Bearer real, senha BCrypt, banco e permissões; não injeta uma identidade fictícia. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AutenticacaoIntegracaoTest {
    private static final String SENHA = "Senha de teste 123!";
    private static final String ORIGEM_EXPO_WEB = "http://localhost:8081";
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;
    @Autowired UsuarioService usuarios;
    @Autowired PasswordEncoder senhas;
    @Autowired JwtEncoder encoder;

    @Test
    void rotaPublicaAbertaEHeadersNaoAutenticam() throws Exception {
        mvc.perform(get("/api/v1/publico/materiais")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/contexto").header("X-Ator-Tipo", "ADMINISTRADOR").header("X-Ator-Id", 1))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
    }

    @Test
    void preflightDoExpoWebPermiteCabecalhosDaRequisicaoSemCookie() throws Exception {
        for (String origem : new String[]{ORIGEM_EXPO_WEB, "http://127.0.0.1:8081"}) {
            mvc.perform(options("/api/v1/contexto")
                            .header(HttpHeaders.ORIGIN, origem)
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type,accept"))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origem))
                    .andExpect(result -> assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS))
                            .isNotNull().matches("authorization,\\s*content-type,\\s*accept"))
                    .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
        }
    }

    @Test
    void rejeitaPreflightDeOrigemForaDaLista() throws Exception {
        mvc.perform(options("/api/v1/contexto")
                        .header(HttpHeaders.ORIGIN, "http://localhost:8082")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void origemPermitidaRecebeCorsMesmoQuandoFaltaAutenticacao() throws Exception {
        mvc.perform(get("/api/v1/contexto").header(HttpHeaders.ORIGIN, ORIGEM_EXPO_WEB))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGEM_EXPO_WEB))
                .andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
    }

    @Test
    void bearerFuncionaComOrigemPermitidaESemOrigem() throws Exception {
        String token = cadastrar("cors@teste.exemplo.org");
        mvc.perform(get("/api/v1/contexto").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header(HttpHeaders.ORIGIN, ORIGEM_EXPO_WEB))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGEM_EXPO_WEB))
                .andExpect(jsonPath("$.tipo").value("MORADOR"));
        mvc.perform(get("/api/v1/contexto").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void cadastroPublicoCriaSomenteMoradorELoginNaoExibeSenha() throws Exception {
        String token = cadastrar("MARIA@teste.exemplo.org");
        String hash = jdbc.queryForObject("select senha_hash from usuario where email = ?", String.class,
                "maria@teste.exemplo.org");
        assertThat(hash).isNotEqualTo(SENHA);
        assertThat(senhas.matches(SENHA, hash)).isTrue();
        mvc.perform(get("/api/v1/contexto").header("Authorization", "Bearer " + token)
                        .header("X-Ator-Tipo", "ADMINISTRADOR"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tipo").value("MORADOR"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"maria@teste.exemplo.org\",\"senha\":\"" + SENHA + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEm").exists()).andExpect(jsonPath("$.contexto.tipo").value("MORADOR"))
                .andExpect(jsonPath("$.senha").doesNotExist()).andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    @Test
    void emailDuplicadoNormalizadoNaoCriaOutroMorador() throws Exception {
        cadastrar("maria@teste.exemplo.org");
        Long antes = jdbc.queryForObject("select count(*) from morador", Long.class);
        mvc.perform(post("/api/v1/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
                        .content(cadastro("MARIA@teste.exemplo.org")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("DUPLICIDADE"));
        assertThat(jdbc.queryForObject("select count(*) from morador", Long.class)).isEqualTo(antes);
    }

    @Test
    void credenciaisErradasTokenAdulteradoEExpiradoRetornam401() throws Exception {
        String token = cadastrar("maria@teste.exemplo.org");
        for (String email : new String[]{"maria@teste.exemplo.org", "inexistente@teste.exemplo.org"}) {
            mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"" + email + "\",\"senha\":\"incorreta\"}"))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));
        }
        int assinatura = token.lastIndexOf('.') + 1;
        String adulterado = token.substring(0, assinatura) + (token.charAt(assinatura) == 'A' ? "B" : "A")
                + token.substring(assinatura + 1);
        mvc.perform(get("/api/v1/contexto").header("Authorization", "Bearer " + adulterado))
                .andExpect(status().isUnauthorized());
        Long id = jdbc.queryForObject("select id from usuario where email = ?", Long.class, "maria@teste.exemplo.org");
        var claims = JwtClaimsSet.builder().issuer("coleta-seletiva-api").subject(id.toString())
                .issuedAt(Instant.now().minusSeconds(120)).expiresAt(Instant.now().minusSeconds(60)).build();
        var expirado = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        mvc.perform(get("/api/v1/contexto").header("Authorization", "Bearer " + expirado.getTokenValue()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void contaOuVinculoInativoRevogaTokenJaEmitido() throws Exception {
        String token = cadastrar("maria@teste.exemplo.org");
        jdbc.update("update usuario set ativo = false where email = ?", "maria@teste.exemplo.org"); em.clear();
        mvc.perform(get("/api/v1/contexto").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        jdbc.update("update usuario set ativo = true where email = ?", "maria@teste.exemplo.org");
        jdbc.update("update morador set ativo = false where email = ?", "maria@teste.exemplo.org"); em.clear();
        mvc.perform(get("/api/v1/contexto").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roleDoBancoTemEfeitoNoTokenExistente() throws Exception {
        String token = cadastrar("maria@teste.exemplo.org");
        mvc.perform(get("/api/v1/indicadores/solicitacoes").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));
        Long moradorId = jdbc.queryForObject("select morador_id from usuario where email = ?", Long.class,
                "maria@teste.exemplo.org");
        jdbc.update("update usuario set role_id = (select id from role where nome = 'ADMINISTRADOR'), morador_id = null where email = ?",
                "maria@teste.exemplo.org"); em.clear();
        mvc.perform(get("/api/v1/contexto").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tipo").value("ADMINISTRADOR"));
        mvc.perform(get("/api/v1/indicadores/solicitacoes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        jdbc.update("update usuario set role_id = (select id from role where nome = 'MORADOR'), morador_id = ? where email = ?",
                moradorId, "maria@teste.exemplo.org"); em.clear();
        mvc.perform(get("/api/v1/indicadores/solicitacoes").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void somenteAdministradorCriaContasERoleExigeVinculoCorreto() throws Exception {
        String tokenMorador = cadastrar("maria@teste.exemplo.org");
        String corpo = "{\"email\":\"nova@teste.exemplo.org\",\"senha\":\"" + SENHA + "\",\"role\":\"ADMINISTRADOR\"}";
        mvc.perform(post("/api/v1/usuarios").header("Authorization", "Bearer " + tokenMorador)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isForbidden());
        usuarios.criar(new UsuarioRequest("admin@teste.exemplo.org", SENHA, TipoAtor.ADMINISTRADOR, null, null));
        String admin = login("admin@teste.exemplo.org");
        mvc.perform(post("/api/v1/usuarios").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("ADMINISTRADOR"))
                .andExpect(jsonPath("$.senha").doesNotExist()).andExpect(jsonPath("$.senhaHash").doesNotExist());
        mvc.perform(post("/api/v1/usuarios").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content(corpo.replace("nova@", "outra@").replace("ADMINISTRADOR", "OPERADOR")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("ENTRADA_INVALIDA"));
    }

    @Test
    void moradorAcessaSomenteSeuCadastroESeusEnderecos() throws Exception {
        String token = cadastrar("maria@teste.exemplo.org");
        cadastrar("joao@teste.exemplo.org");
        Long maria = jdbc.queryForObject("select id from morador where email = ?", Long.class,
                "maria@teste.exemplo.org");
        Long joao = jdbc.queryForObject("select id from morador where email = ?", Long.class,
                "joao@teste.exemplo.org");

        mvc.perform(get("/api/v1/moradores/" + maria).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/moradores/" + joao).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/moradores/" + maria + "/enderecos")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/moradores/" + joao + "/enderecos")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/materiais").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/publico/materiais").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private String cadastrar(String email) throws Exception {
        String resposta = mvc.perform(post("/api/v1/auth/cadastro").contentType(MediaType.APPLICATION_JSON)
                        .content(cadastro(email)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.contexto.tipo").value("MORADOR"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.token");
    }
    private static String cadastro(String email) {
        // role adicional é ignorada: o DTO público não permite escolher privilégios.
        return "{\"nome\":\"Maria Teste\",\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\",\"role\":\"ADMINISTRADOR\"}";
    }
    private String login(String email) throws Exception {
        String resposta = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.token");
    }
}

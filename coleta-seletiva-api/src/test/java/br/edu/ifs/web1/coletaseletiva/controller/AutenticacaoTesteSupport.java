package br.edu.ifs.web1.coletaseletiva.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import br.edu.ifs.web1.coletaseletiva.TestAuthentication;

/** Helpers para autenticar as requisições dos testes de integração com contas ligadas ao banco. */
abstract class AutenticacaoTesteSupport {
    @Autowired
    protected JdbcTemplate jdbc;

    protected ResultActions performAdmin(MockMvc mvc, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(servletRequest -> {
            String tipo = (String) servletRequest.getAttribute("test-auth-type");
            Long atorId = (Long) servletRequest.getAttribute("test-auth-actor");
            return TestAuthentication.autenticado(jdbc, tipo == null ? "ADMINISTRADOR" : tipo, atorId)
                    .postProcessRequest(servletRequest);
        }));
    }

    protected RequestPostProcessor auth(String tipo, Long atorId) {
        return request -> {
            request.setAttribute("test-auth-type", tipo);
            request.setAttribute("test-auth-actor", atorId);
            return request;
        };
    }
}

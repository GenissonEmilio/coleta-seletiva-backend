package br.edu.ifs.web1.coletaseletiva.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/** Metadados da documentação OpenAPI (Swagger UI em /swagger-ui.html, JSON em /v3/api-docs). */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI coletaSeletivaOpenApi() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .info(new Info()
                .title("API do Sistema de Coleta Seletiva")
                .version("v1")
                .description( "Login em /api/v1/auth/login e token Bearer nas rotas restritas. "
                        + "O perfil e os vínculos são consultados no banco. Erros seguem ErroResponse "
                        + "(codigo, mensagem, errosCampos). Listagens retornam Page do Spring, "
                        + "com number, size, totalElements, totalPages e content."));
    }
}

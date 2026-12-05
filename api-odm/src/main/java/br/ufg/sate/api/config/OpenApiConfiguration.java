package br.ufg.sate.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {

    @Bean
    OpenAPI sateOpenApi(@Value("${sate.version}") String version) {
        return new OpenAPI().info(new Info()
                .title("SATE — API REST")
                .version(version)
                .description("API RESTful do Sistema de Assistência Técnica de Equipamentos, "
                        + "utilizando persistência documental com Spring Data MongoDB.")
                .contact(new Contact().name("Projeto acadêmico de Persistência de Dados — Grupo 6")));
    }
}

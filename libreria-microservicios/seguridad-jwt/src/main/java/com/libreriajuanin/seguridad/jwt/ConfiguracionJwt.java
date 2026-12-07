package com.libreriajuanin.seguridad.jwt;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registra el validador común. Se importa explícitamente desde cada aplicación. */
@Configuration(proxyBeanMethods = false)
public class ConfiguracionJwt {

    @Bean
    public ValidadorSesiones validadorSesiones(
            @Value("${app.jwt.secret:${APP_JWT_SECRET:}}") String secretoCliente,
            @Value("${APP_ADMIN_SECRET:}") String secretoAdmin,
            @Value("${app.servicio.secret:${APP_SERVICE_SECRET:}}") String secretoServicio) {
        return new ValidadorSesiones(secretoCliente, secretoAdmin, secretoServicio);
    }
}

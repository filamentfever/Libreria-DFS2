package com.libreriajuanin.usuarios.config;

import com.libreriajuanin.seguridad.jwt.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Deja disponible el firmador/validador de JWT para las sesiones de cliente. */
@Configuration
public class JwtConfig {

    @Bean
    public JwtService jwtService(@Value("${app.jwt.secret:}") String secreto) {
        return new JwtService(secreto);
    }
}

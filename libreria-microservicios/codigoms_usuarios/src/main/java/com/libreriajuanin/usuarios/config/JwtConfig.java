package com.libreriajuanin.usuarios.config;

import com.libreriajuanin.seguridad.jwt.ConfiguracionJwt;
import com.libreriajuanin.seguridad.jwt.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** Deja disponible el firmador de cliente y registra el validador compartido. */
@Configuration
@Import(ConfiguracionJwt.class)
public class JwtConfig {

    @Bean
    public JwtService jwtService(@Value("${app.jwt.secret:}") String secreto) {
        return new JwtService(secreto);
    }
}

package com.libreriajuanin.gateway;

import com.libreriajuanin.seguridad.jwt.TokenServicio;
import com.libreriajuanin.seguridad.jwt.ValidadorSesiones;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * El Gateway es el único punto que puede emitir el token de servicio para el tráfico
 * del navegador. Los microservicios lo validan en su propio filtro.
 */
@Configuration(proxyBeanMethods = false)
public class ConfiguracionGateway {

    @Bean
    public TokenServicio tokenServicio(ValidadorSesiones sesiones,
            @Value("${app.servicio.duracion-segundos:60}") long duracionSegundos) {
        return new TokenServicio(sesiones, duracionSegundos);
    }
}

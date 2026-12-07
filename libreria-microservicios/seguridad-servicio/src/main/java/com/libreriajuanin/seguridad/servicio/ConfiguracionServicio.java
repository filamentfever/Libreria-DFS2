package com.libreriajuanin.seguridad.servicio;

import com.libreriajuanin.seguridad.jwt.ConfiguracionJwt;
import com.libreriajuanin.seguridad.jwt.TokenServicio;
import com.libreriajuanin.seguridad.jwt.ValidadorSesiones;
import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;

/**
 * Configuración común que convierte a cada microservicio en un recurso protegido:
 * registra el filtro que exige {@code X-Servicio-Token} y, si el servicio usa Feign,
 * el interceptor que lo añade a sus llamadas salientes.
 *
 * <p>Se activa automáticamente al añadir la dependencia {@code seguridad-servicio}.
 * Para desactivarla en un entorno controlado:
 * {@code app.servicio.exigir-token=false}.</p>
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@Import(ConfiguracionJwt.class)
public class ConfiguracionServicio {

    @Bean
    @ConditionalOnMissingBean
    public TokenServicio tokenServicio(ValidadorSesiones sesiones,
            @Value("${app.servicio.duracion-segundos:60}") long duracionSegundos) {
        return new TokenServicio(sesiones, duracionSegundos);
    }

    @Bean
    @ConditionalOnProperty(name = "app.servicio.exigir-token", havingValue = "true", matchIfMissing = true)
    public FilterRegistrationBean<FiltroServicio> filtroServicio(ValidadorSesiones sesiones) {
        FilterRegistrationBean<FiltroServicio> registro =
                new FilterRegistrationBean<>(new FiltroServicio(sesiones));
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE + 20);
        registro.addUrlPatterns("/*");
        return registro;
    }

    /**
     * El interceptor solo se registra si Feign está en el classpath. Se usa el nombre de la
     * clase para no obligar a los servicios que no llaman a otros a traer OpenFeign.
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "feign.RequestInterceptor")
    static class FeignConfig {

        @Bean
        @ConditionalOnMissingBean(name = "tokenServicioFeign")
        RequestInterceptor tokenServicioFeign(TokenServicio tokenServicio) {
            return template -> {
                if (tokenServicio.configurado()) {
                    template.header(TokenServicio.CABECERA, tokenServicio.emitir());
                }
            };
        }
    }
}

package com.libreriajuanin.admin.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration(proxyBeanMethods = false)
public class AutorizacionFeign {
    @Bean
    RequestInterceptor compartirSesionAdmin() {
        return template -> {
            if ((template.path().equals("/api/productos/admin") || template.path().equals("/api/pedidos"))
                    && RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
                String autorizacion = atributos.getRequest().getHeader("Authorization");
                if (autorizacion != null) template.header("Authorization", autorizacion);
            }
        };
    }
}

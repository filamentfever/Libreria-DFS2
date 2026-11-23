package com.libreriajuanin.usuarios.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Registra el interceptor que valida el JWT de las sesiones de cliente. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final JwtUsuarioInterceptor jwtUsuarioInterceptor;

    public WebConfig(JwtUsuarioInterceptor jwtUsuarioInterceptor) {
        this.jwtUsuarioInterceptor = jwtUsuarioInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtUsuarioInterceptor);
    }
}

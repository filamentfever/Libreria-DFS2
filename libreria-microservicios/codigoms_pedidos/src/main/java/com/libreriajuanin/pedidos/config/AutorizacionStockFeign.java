package com.libreriajuanin.pedidos.config;

import com.libreriajuanin.seguridad.ControlAcceso;
import com.libreriajuanin.seguridad.RequiereAcceso;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AutorizacionStockFeign {
    @Bean
    RequestInterceptor autorizarDescuentoStock(ControlAcceso acceso) {
        return template -> {
            if (acceso.configurado() && (template.path().endsWith("/descontar-stock")
                    || template.path().endsWith("/reponer-stock"))) {
                template.header("Authorization", "Bearer " + acceso.emitir(RequiereAcceso.Tipo.STOCK_INTERNO, 60));
            }
        };
    }
}

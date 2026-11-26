package com.libreriajuanin.gateway;

import com.libreriajuanin.seguridad.jwt.ConfiguracionJwt;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

/** Punto de entrada: el front llama a http://localhost:8080/api/... y el Gateway reparte según la ruta. */
@Import(ConfiguracionJwt.class)
@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}

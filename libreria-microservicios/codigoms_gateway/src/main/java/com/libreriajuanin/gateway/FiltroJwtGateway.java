package com.libreriajuanin.gateway;

import com.libreriajuanin.seguridad.jwt.JwtInvalidoException;
import com.libreriajuanin.seguridad.jwt.SesionAutenticada;
import com.libreriajuanin.seguridad.jwt.TokenServicio;
import com.libreriajuanin.seguridad.jwt.ValidadorSesiones;
import java.nio.charset.StandardCharsets;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Filtro JWT único para todo el tráfico que entra por el Gateway.
 * Es WebFlux (no un HandlerInterceptor servlet). Valida una sola vez con el mismo
 * {@link ValidadorSesiones} que usan los microservicios y reenvía la identidad verificada
 * como cabeceras {@code X-Usuario-Id} / {@code X-Roles}.
 */
@Component
public class FiltroJwtGateway implements GlobalFilter, Ordered {

    private static final int ORDEN = -100;

    private final ValidadorSesiones validador;
    private final PoliticasSeguridad politicas;
    private final TokenServicio tokenServicio;

    public FiltroJwtGateway(ValidadorSesiones validador, PoliticasSeguridad politicas,
                            TokenServicio tokenServicio) {
        this.validador = validador;
        this.politicas = politicas;
        this.tokenServicio = tokenServicio;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // El cliente nunca debe poder inyectar estas cabeceras, ni siquiera en rutas públicas.
        exchange = limpiarIdentidad(exchange);

        String metodo = exchange.getRequest().getMethod().name();
        if ("OPTIONS".equals(metodo)) return chain.filter(exchange);

        String ruta = exchange.getRequest().getPath().value();
        PoliticasSeguridad.Requisito requisito = politicas.requisito(ruta, metodo);
        if (requisito.esPublico()) return chain.filter(conTokenServicio(exchange));

        final SesionAutenticada sesion;
        try {
            sesion = validador.validar(exchange.getRequest().getHeaders().getFirst("Authorization"),
                    requisito.audiencia());
        } catch (JwtInvalidoException ex) {
            return responder(exchange, HttpStatus.UNAUTHORIZED, ex.getMessage());
        }
        if (!sesion.tieneRol(requisito.rol())) {
            return responder(exchange, HttpStatus.FORBIDDEN, "No tienes permiso para esta operación.");
        }

        var request = exchange.getRequest().mutate()
                .header("X-Usuario-Id", sesion.sujeto())
                .header("X-Roles", String.join(",", sesion.roles()))
                .build();
        return chain.filter(conTokenServicio(exchange.mutate().request(request).build()));
    }

    /** Añade el token de servicio que exige el filtro de cada microservicio. */
    private ServerWebExchange conTokenServicio(ServerWebExchange exchange) {
        if (!tokenServicio.configurado()) return exchange;
        var request = exchange.getRequest().mutate()
                .header(TokenServicio.CABECERA, tokenServicio.emitir())
                .build();
        return exchange.mutate().request(request).build();
    }

    private ServerWebExchange limpiarIdentidad(ServerWebExchange exchange) {
        var request = exchange.getRequest().mutate()
                .headers(cabeceras -> {
                    cabeceras.remove("X-Usuario-Id");
                    cabeceras.remove("X-Roles");
                    cabeceras.remove(TokenServicio.CABECERA);
                })
                .build();
        return exchange.mutate().request(request).build();
    }

    private Mono<Void> responder(ServerWebExchange exchange, HttpStatus estado, String mensaje) {
        var response = exchange.getResponse();
        response.setStatusCode(estado);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String cuerpo = "{\"mensaje\":\"" + mensaje.replace("\"", "'") + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(cuerpo.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return ORDEN;
    }
}

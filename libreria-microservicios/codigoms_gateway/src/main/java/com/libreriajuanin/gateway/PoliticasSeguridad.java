package com.libreriajuanin.gateway;

import com.libreriajuanin.seguridad.jwt.ValidadorSesiones;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Política de acceso centralizada. Antes este mapa vivía en el front
 * ({@code sesionAdmin.ts}) y en anotaciones repartidas por los microservicios.
 * La primera regla que coincide gana; lo que no coincide es público, igual que hoy.
 */
@Component
public class PoliticasSeguridad {

    public record Regla(Pattern ruta, Set<String> metodos, String audiencia, String rol) {}

    /** audiencia == null significa público. */
    public record Requisito(String audiencia, String rol) {
        public boolean esPublico() {
            return audiencia == null;
        }
    }

    private final List<Regla> reglas;

    public PoliticasSeguridad() {
        this.reglas = List.of(
                new Regla(Pattern.compile("^/api/admin/acceso$"), Set.of("POST"), null, null),
                new Regla(Pattern.compile("^/api/admin(/.*)?$"), Set.of(),
                        ValidadorSesiones.AUD_ADMIN, "ADMIN"),
                // Lo llama pedidos por Feign con un token de servicio de 60 s.
                new Regla(Pattern.compile("^/api/productos/[^/]+/descontar-stock$"), Set.of("POST"),
                        ValidadorSesiones.AUD_SERVICIO, "STOCK_INTERNO"),
                new Regla(Pattern.compile("^/api/productos/(admin|criticos)$"), Set.of("GET"),
                        ValidadorSesiones.AUD_ADMIN, "ADMIN"),
                new Regla(Pattern.compile("^/api/productos(/.*)?$"),
                        Set.of("POST", "PUT", "PATCH", "DELETE"), ValidadorSesiones.AUD_ADMIN, "ADMIN"),
                new Regla(Pattern.compile("^/api/pedidos$"), Set.of("GET"),
                        ValidadorSesiones.AUD_ADMIN, "ADMIN"),
                new Regla(Pattern.compile("^/api/pedidos/[^/]+/estado$"), Set.of("PATCH"),
                        ValidadorSesiones.AUD_ADMIN, "ADMIN"),
                new Regla(Pattern.compile("^/api/usuarios/\\d+(?:/direcciones(?:/\\d+)?(?:/predeterminada)?)?/?$"),
                        Set.of("POST", "PUT", "PATCH", "DELETE"), ValidadorSesiones.AUD_CLIENTE, "USUARIO")
        );
    }

    public Requisito requisito(String ruta, String metodo) {
        for (Regla regla : reglas) {
            if (!regla.ruta().matcher(ruta).matches()) continue;
            if (!regla.metodos().isEmpty() && !regla.metodos().contains(metodo)) continue;
            return new Requisito(regla.audiencia(), regla.rol());
        }
        return new Requisito(null, null);
    }
}

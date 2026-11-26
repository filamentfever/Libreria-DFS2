package com.libreriajuanin.seguridad.jwt;

import java.util.List;

/**
 * Identidad ya verificada por {@link ValidadorSesiones}. Es el resultado común
 * tanto del filtro del Gateway (WebFlux) como de los filtros de los microservicios (Servlet).
 *
 * @param sujeto    identificador del dueño del token (id de usuario o "admin")
 * @param rol       rol principal del token (USUARIO, ADMIN, STOCK_INTERNO)
 * @param roles     todos los roles declarados en el token
 * @param audiencia CLIENTE, ADMIN o SERVICIO
 * @param expiraEn  segundos UNIX en que vence
 */
public record SesionAutenticada(String sujeto, String rol, List<String> roles, String audiencia, long expiraEn) {

    public SesionAutenticada {
        roles = roles == null || roles.isEmpty() ? List.of(rol) : List.copyOf(roles);
    }

    /** Un token ADMIN puede realizar acciones de cliente; USUARIO no puede hacer las de admin. */
    public boolean tieneRol(String requerido) {
        if (requerido == null || requerido.isBlank() || "PUBLICO".equals(requerido)) return true;
        return roles.contains(requerido) || rol.equals(requerido) || roles.contains(JwtService.ROL_ADMIN);
    }
}

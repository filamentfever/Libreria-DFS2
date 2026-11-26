package com.libreriajuanin.seguridad.jwt;

import java.util.List;

/**
 * Datos ya verificados de un JWT.
 *
 * @param sujeto    identificador del dueño del token (id del usuario o "admin")
 * @param rol       rol principal (ADMIN, STOCK_INTERNO, USUARIO)
 * @param emitidoEn segundos UNIX en que se emitió
 * @param expiraEn  segundos UNIX en que vence
 * @param audiencia CLIENTE, ADMIN o SERVICIO (null en tokens emitidos antes de este cambio)
 * @param roles     todos los roles del token
 */
public record TokenJwt(String sujeto, String rol, long emitidoEn, long expiraEn,
                       String audiencia, List<String> roles) {

    /** Constructor compatible con los tokens y pruebas anteriores. */
    public TokenJwt(String sujeto, String rol, long emitidoEn, long expiraEn) {
        this(sujeto, rol, emitidoEn, expiraEn, null, List.of(rol));
    }
}

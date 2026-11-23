package com.libreriajuanin.seguridad.jwt;

/**
 * Datos ya verificados de un JWT.
 *
 * @param sujeto   identificador del dueño del token (id del usuario o "admin")
 * @param rol      rol asociado (ADMIN, STOCK_INTERNO, USUARIO)
 * @param emitidoEn segundos UNIX en que se emitió
 * @param expiraEn segundos UNIX en que vence
 */
public record TokenJwt(String sujeto, String rol, long emitidoEn, long expiraEn) {
}

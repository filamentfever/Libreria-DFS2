package com.libreriajuanin.seguridad.jwt;

/**
 * Resultado de emitir un JWT.
 *
 * @param token    token compacto listo para enviar como "Bearer &lt;token&gt;"
 * @param expiraEn segundos UNIX en que vence
 */
public record SesionJwt(String token, long expiraEn) {
}

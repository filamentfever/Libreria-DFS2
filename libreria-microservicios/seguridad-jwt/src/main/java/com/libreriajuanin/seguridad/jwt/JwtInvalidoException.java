package com.libreriajuanin.seguridad.jwt;

/** El token no tiene la firma correcta, está vencido o tiene un formato inválido. */
public class JwtInvalidoException extends RuntimeException {

    public JwtInvalidoException(String mensaje) {
        super(mensaje);
    }
}

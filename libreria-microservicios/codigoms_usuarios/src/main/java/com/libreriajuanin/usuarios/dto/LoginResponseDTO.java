package com.libreriajuanin.usuarios.dto;

/** Respuesta del login y del registro: los datos de la cuenta más su token JWT. */
public class LoginResponseDTO {

    private String token;
    private String tipo = "Bearer";
    private long expiraEn;
    private UsuarioResponseDTO usuario;

    public LoginResponseDTO() {
    }

    public LoginResponseDTO(String token, String tipo, long expiraEn, UsuarioResponseDTO usuario) {
        this.token = token;
        this.tipo = tipo;
        this.expiraEn = expiraEn;
        this.usuario = usuario;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public long getExpiraEn() {
        return expiraEn;
    }

    public void setExpiraEn(long expiraEn) {
        this.expiraEn = expiraEn;
    }

    public UsuarioResponseDTO getUsuario() {
        return usuario;
    }

    public void setUsuario(UsuarioResponseDTO usuario) {
        this.usuario = usuario;
    }
}

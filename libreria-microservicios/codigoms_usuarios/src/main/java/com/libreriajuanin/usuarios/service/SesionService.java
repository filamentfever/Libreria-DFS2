package com.libreriajuanin.usuarios.service;

import com.libreriajuanin.seguridad.jwt.JwtService;
import com.libreriajuanin.seguridad.jwt.SesionJwt;
import com.libreriajuanin.seguridad.jwt.TokenJwt;
import com.libreriajuanin.usuarios.dto.LoginResponseDTO;
import com.libreriajuanin.usuarios.dto.UsuarioResponseDTO;
import com.libreriajuanin.usuarios.exception.ReglaNegocioException;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Emite y valida el JWT de las sesiones de cliente. */
@Service
public class SesionService {

    private final JwtService jwt;
    private final long duracionSegundos;

    public SesionService(JwtService jwt,
                         @Value("${app.jwt.duracion-segundos:28800}") long duracionSegundos) {
        this.jwt = jwt;
        this.duracionSegundos = duracionSegundos;
    }

    public LoginResponseDTO crearSesion(UsuarioResponseDTO usuario) {
        if (!jwt.configurado()) {
            throw new ReglaNegocioException(
                    "El inicio de sesión requiere configurar APP_JWT_SECRET (mínimo 32 caracteres).");
        }
        SesionJwt sesion = jwt.emitir(
                String.valueOf(usuario.getId()),
                JwtService.ROL_USUARIO,
                duracionSegundos,
                Map.of(
                        "username", usuario.getUsername(),
                        "email", usuario.getEmail()));
        return new LoginResponseDTO(sesion.token(), "Bearer", sesion.expiraEn(), usuario);
    }

    /** Lanza {@link com.libreriajuanin.seguridad.jwt.JwtInvalidoException} si el token no sirve. */
    public TokenJwt validar(String token) {
        return jwt.validar(token);
    }
}

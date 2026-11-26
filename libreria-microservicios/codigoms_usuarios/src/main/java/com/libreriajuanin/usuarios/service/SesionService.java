package com.libreriajuanin.usuarios.service;

import com.libreriajuanin.seguridad.jwt.JwtService;
import com.libreriajuanin.seguridad.jwt.SesionAutenticada;
import com.libreriajuanin.seguridad.jwt.SesionJwt;
import com.libreriajuanin.seguridad.jwt.ValidadorSesiones;
import com.libreriajuanin.usuarios.dto.LoginResponseDTO;
import com.libreriajuanin.usuarios.dto.UsuarioResponseDTO;
import com.libreriajuanin.usuarios.exception.ReglaNegocioException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Emite y valida las sesiones de cliente con el validador común del proyecto. */
@Service
public class SesionService {

    private final ValidadorSesiones sesiones;
    private final long duracionSegundos;

    public SesionService(ValidadorSesiones sesiones,
                         @Value("${app.jwt.duracion-segundos:28800}") long duracionSegundos) {
        this.sesiones = sesiones;
        this.duracionSegundos = duracionSegundos;
    }

    public LoginResponseDTO crearSesion(UsuarioResponseDTO usuario) {
        if (!sesiones.configurado()) {
            throw new ReglaNegocioException(
                    "El inicio de sesión requiere configurar APP_JWT_SECRET (mínimo 32 caracteres).");
        }
        SesionJwt sesion = sesiones.emitir(
                String.valueOf(usuario.getId()),
                JwtService.ROL_USUARIO,
                duracionSegundos,
                ValidadorSesiones.AUD_CLIENTE,
                List.of(JwtService.ROL_USUARIO),
                Map.of("username", usuario.getUsername(), "email", usuario.getEmail()));
        return new LoginResponseDTO(sesion.token(), "Bearer", sesion.expiraEn(), usuario);
    }

    /** Lanza {@link com.libreriajuanin.seguridad.jwt.JwtInvalidoException} si el token no sirve. */
    public SesionAutenticada validar(String authorization) {
        return sesiones.validar(authorization, ValidadorSesiones.AUD_CLIENTE);
    }
}

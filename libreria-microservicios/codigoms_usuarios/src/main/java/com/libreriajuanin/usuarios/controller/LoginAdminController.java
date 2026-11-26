package com.libreriajuanin.usuarios.controller;

import com.libreriajuanin.seguridad.jwt.ValidadorSesiones;
import com.libreriajuanin.usuarios.dto.LoginRequestDTO;
import com.libreriajuanin.usuarios.service.UsuarioService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/acceso")
public class LoginAdminController {
    private static final long DURACION = 1800;
    private static final int LIMITE = 10;
    private final UsuarioService usuarios;
    private final ValidadorSesiones sesiones;
    private long ventana;
    private int fallos;

    public LoginAdminController(UsuarioService usuarios, ValidadorSesiones sesiones) {
        this.usuarios = usuarios;
        this.sesiones = sesiones;
    }

    @PostMapping
    public synchronized ResponseEntity<?> ingresar(@RequestBody LoginRequestDTO datos) {
        if (!sesiones.adminConfigurado()) {
            return error(503, "Configura APP_ADMIN_SECRET para habilitar el acceso.");
        }
        long ahora = Instant.now().getEpochSecond();
        if (ahora >= ventana + 60) {
            ventana = ahora;
            fallos = 0;
        }
        if (fallos >= LIMITE) return error(429, "Demasiados intentos. Espera un minuto.");
        var identidad = usuarios.autenticarAdmin(datos);
        if (identidad.isEmpty()) {
            fallos++;
            return error(401, "Correo o contraseña incorrectos.");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of(
                "token", sesiones.emitirToken(identidad.get().id().toString(), "ADMIN", DURACION,
                        ValidadorSesiones.AUD_ADMIN, List.of("ADMIN"), Map.of()),
                "usuario", identidad.get(),
                "venceEn", ahora + DURACION));
    }

    private ResponseEntity<Map<String, String>> error(int estado, String mensaje) {
        return ResponseEntity.status(estado).cacheControl(CacheControl.noStore()).body(Map.of("mensaje", mensaje));
    }
}

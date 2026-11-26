package com.libreriajuanin.admin.controller;

import com.libreriajuanin.seguridad.ControlAcceso;
import com.libreriajuanin.seguridad.RequiereAcceso;
import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/acceso")
public class AccesoAdminController {
    private static final long DURACION = 1800;
    private static final int LIMITE = 10;
    private final ControlAcceso acceso;
    private final String email;
    private final String password;
    private long ventana;
    private int fallos;

    public AccesoAdminController(ControlAcceso acceso,
            @Value("${APP_ADMIN_EMAIL:admin@gmail.com}") String email,
            @Value("${APP_ADMIN_PASSWORD:}") String password) {
        this.acceso = acceso;
        this.email = email;
        this.password = password;
    }

    @PostMapping
    public synchronized ResponseEntity<?> ingresar(@RequestBody Credenciales datos) {
        if (!acceso.configurado() || password.isBlank()) {
            return error(503, "Configura APP_ADMIN_SECRET y APP_ADMIN_PASSWORD para habilitar el acceso.");
        }
        long ahora = Instant.now().getEpochSecond();
        if (ahora >= ventana + 60) {
            ventana = ahora;
            fallos = 0;
        }
        if (fallos >= LIMITE) return error(429, "Demasiados intentos. Espera un minuto.");
        if (!(email.equalsIgnoreCase(datos.email()) & ControlAcceso.iguales(password, datos.password()))) {
            fallos++;
            return error(401, "Correo o contraseña incorrectos.");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of(
                "token", acceso.emitir(RequiereAcceso.Tipo.ADMIN, DURACION),
                "venceEn", ahora + DURACION));
    }

    @GetMapping
    @RequiereAcceso
    public ResponseEntity<Void> verificar() {
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }


    private ResponseEntity<Map<String, String>> error(int estado, String mensaje) {
        return ResponseEntity.status(estado).cacheControl(CacheControl.noStore()).body(Map.of("mensaje", mensaje));
    }

    public record Credenciales(String email, String password) {}
}

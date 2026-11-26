package com.libreriajuanin.admin.controller;

import com.libreriajuanin.admin.client.UsuariosClient;
import com.libreriajuanin.seguridad.RequiereAcceso;
import feign.FeignException;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/acceso")
public class AccesoAdminController {
    private final UsuariosClient usuarios;

    public AccesoAdminController(UsuariosClient usuarios) {
        this.usuarios = usuarios;
    }

    @PostMapping
    public ResponseEntity<?> ingresar(@RequestBody Credenciales datos) {
        try {
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(usuarios.loginAdmin(datos));
        } catch (FeignException.Unauthorized ex) {
            return error(401, "Correo o contraseña incorrectos.");
        } catch (FeignException.TooManyRequests ex) {
            return error(429, "Demasiados intentos. Espera un minuto.");
        } catch (FeignException ex) {
            return error(503, "El servicio de acceso administrativo no está disponible.");
        }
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

package com.libreriajuanin.seguridad.servicio;

import com.libreriajuanin.seguridad.jwt.JwtInvalidoException;
import com.libreriajuanin.seguridad.jwt.SesionAutenticada;
import com.libreriajuanin.seguridad.jwt.TokenServicio;
import com.libreriajuanin.seguridad.jwt.ValidadorSesiones;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Exige que toda petición que llegue a un microservicio traiga un token de servicio válido.
 *
 * <p>El token lo emiten el Gateway (para el tráfico del navegador) y los interceptores
 * Feign (para las llamadas entre microservicios). Así, aunque alguien conozca el puerto
 * interno de un servicio, no puede invocarlo saltándose el Gateway.</p>
 *
 * <p>Se dejan libres las rutas de infraestructura (actuator, Swagger) y los preflight
 * CORS ({@code OPTIONS}).</p>
 */
public class FiltroServicio extends OncePerRequestFilter {

    private final ValidadorSesiones validador;

    public FiltroServicio(ValidadorSesiones validador) {
        this.validador = validador;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String ruta = request.getRequestURI();
        return ruta.equals("/error")
                || ruta.startsWith("/actuator")
                || ruta.startsWith("/swagger-ui")
                || ruta.startsWith("/v3/api-docs")
                || ruta.startsWith("/swagger-resources")
                || ruta.startsWith("/webjars");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (!validador.servicioConfigurado()) {
            rechazar(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "El servicio no tiene configurado APP_SERVICE_SECRET.");
            return;
        }

        String cabecera = request.getHeader(TokenServicio.CABECERA);
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            rechazar(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Falta el token de servicio. Accede a través del API Gateway.");
            return;
        }

        try {
            SesionAutenticada sesion = validador.validar(cabecera, ValidadorSesiones.AUD_SERVICIO);
            if (!sesion.tieneRol(TokenServicio.ROL_SERVICIO)) {
                rechazar(response, HttpServletResponse.SC_FORBIDDEN,
                        "El token no corresponde a un microservicio.");
                return;
            }
            request.setAttribute("servicioAutenticado", sesion);
            chain.doFilter(request, response);
        } catch (JwtInvalidoException ex) {
            rechazar(response, HttpServletResponse.SC_UNAUTHORIZED, ex.getMessage());
        }
    }

    private void rechazar(HttpServletResponse response, int estado, String mensaje) throws IOException {
        response.setStatus(estado);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"mensaje\":\"" + mensaje.replace("\"", "'") + "\"}");
    }
}

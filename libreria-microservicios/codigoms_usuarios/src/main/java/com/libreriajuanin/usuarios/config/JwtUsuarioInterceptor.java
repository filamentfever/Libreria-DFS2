package com.libreriajuanin.usuarios.config;

import com.libreriajuanin.seguridad.jwt.JwtInvalidoException;
import com.libreriajuanin.seguridad.jwt.JwtService;
import com.libreriajuanin.seguridad.jwt.TokenJwt;
import com.libreriajuanin.usuarios.service.SesionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Exige un JWT válido para modificar una cuenta o sus direcciones.
 *
 * <p>Las consultas (GET) y las rutas de registro/login/recuperación siguen siendo públicas,
 * porque también las usan los demás microservicios y el flujo de invitado de la tienda.</p>
 */
@Component
public class JwtUsuarioInterceptor implements HandlerInterceptor {

    public static final String ATRIBUTO_TOKEN = "tokenUsuario";

    private static final Set<String> METODOS_QUE_ESCRIBEN = Set.of("POST", "PUT", "PATCH", "DELETE");
    private static final Pattern RUTA_CUENTA =
            Pattern.compile("^/api/usuarios/(\\d+)(?:/direcciones(?:/\\d+)?(?:/predeterminada)?)?/?$");

    private final SesionService sesionService;

    public JwtUsuarioInterceptor(SesionService sesionService) {
        this.sesionService = sesionService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equals(request.getMethod())) return true;

        Matcher ruta = RUTA_CUENTA.matcher(request.getRequestURI());
        if (!ruta.matches() || !METODOS_QUE_ESCRIBEN.contains(request.getMethod())) return true;

        String cabecera = request.getHeader("Authorization");
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            return rechazar(response, "Inicia sesión para modificar tu cuenta.");
        }

        try {
            TokenJwt token = sesionService.validar(cabecera.substring(7));
            if (!JwtService.ROL_ADMIN.equals(token.rol())
                    && !ruta.group(1).equals(token.sujeto())) {
                return rechazar(response, "No puedes modificar la cuenta de otro usuario.");
            }
            request.setAttribute(ATRIBUTO_TOKEN, token);
            return true;
        } catch (JwtInvalidoException ex) {
            return rechazar(response, ex.getMessage());
        }
    }

    private boolean rechazar(HttpServletResponse response, String mensaje) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"mensaje\":\"" + mensaje.replace("\"", "'") + "\"}");
        return false;
    }
}

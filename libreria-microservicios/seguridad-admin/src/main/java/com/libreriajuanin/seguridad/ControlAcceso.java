package com.libreriajuanin.seguridad;

import com.libreriajuanin.seguridad.jwt.ConfiguracionJwt;
import com.libreriajuanin.seguridad.jwt.JwtInvalidoException;
import com.libreriajuanin.seguridad.jwt.SesionAutenticada;
import com.libreriajuanin.seguridad.jwt.ValidadorSesiones;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Protege los endpoints marcados con {@link RequiereAcceso} usando el validador común de
 * {@code seguridad-jwt}. Antes este módulo tenía su propio {@code JwtService} con otro secreto;
 * ahora solo adapta la anotación al {@link ValidadorSesiones} compartido con el Gateway.
 */
@Configuration(proxyBeanMethods = false)
@Import(ConfiguracionJwt.class)
public class ControlAcceso implements WebMvcConfigurer {
    private final ValidadorSesiones validador;

    public ControlAcceso(ValidadorSesiones validador) {
        this.validador = validador;
    }

    /** Sigue exigiendo APP_ADMIN_SECRET para habilitar el panel, como antes. */
    public boolean configurado() {
        return validador.adminConfigurado();
    }

    public String emitir(RequiereAcceso.Tipo tipo, long segundos) {
        if (!configurado()) throw new IllegalStateException("Falta configurar APP_ADMIN_SECRET");
        String audiencia = tipo == RequiereAcceso.Tipo.STOCK_INTERNO
                ? ValidadorSesiones.AUD_SERVICIO
                : ValidadorSesiones.AUD_ADMIN;
        return validador.emitirToken("admin", tipo.name(), segundos, audiencia,
                List.of(tipo.name()), Map.of());
    }

    private boolean valido(String cabecera, RequiereAcceso.Tipo tipo) {
        if (!configurado() || cabecera == null || !cabecera.startsWith("Bearer ")) return false;
        String audiencia = tipo == RequiereAcceso.Tipo.STOCK_INTERNO
                ? ValidadorSesiones.AUD_SERVICIO
                : ValidadorSesiones.AUD_ADMIN;
        try {
            SesionAutenticada sesion = validador.validar(cabecera, audiencia);
            return sesion.tieneRol(tipo.name());
        } catch (JwtInvalidoException ex) {
            return false;
        }
    }

    public static boolean iguales(String esperado, String recibido) {
        return recibido != null && MessageDigest.isEqual(
                esperado.getBytes(StandardCharsets.UTF_8), recibido.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                    throws java.io.IOException {
                if (!(handler instanceof HandlerMethod method) || "OPTIONS".equals(request.getMethod())) return true;
                RequiereAcceso acceso = method.getMethodAnnotation(RequiereAcceso.class);
                if (acceso == null) acceso = method.getBeanType().getAnnotation(RequiereAcceso.class);
                if (acceso == null || valido(request.getHeader("Authorization"), acceso.value())) return true;
                response.setStatus(configurado() ? 401 : 503);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write(configurado()
                        ? "{\"mensaje\":\"Se requiere una sesión administrativa válida.\"}"
                        : "{\"mensaje\":\"El acceso protegido requiere configurar APP_ADMIN_SECRET.\"}");
                return false;
            }
        });
    }
}

package com.libreriajuanin.seguridad;

import com.libreriajuanin.seguridad.jwt.JwtInvalidoException;
import com.libreriajuanin.seguridad.jwt.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Protege los endpoints marcados con {@link RequiereAcceso} usando JWT (HS256).
 *
 * <p>El token se envía en {@code Authorization: Bearer &lt;jwt&gt;} y su claim {@code rol}
 * debe coincidir con el tipo indicado en la anotación.</p>
 */
@Configuration(proxyBeanMethods = false)
public class ControlAcceso implements WebMvcConfigurer {
    private final JwtService jwt;

    public ControlAcceso(@Value("${APP_ADMIN_SECRET:}") String secreto) {
        this.jwt = new JwtService(secreto);
    }

    public boolean configurado() {
        return jwt.configurado();
    }

    public String emitir(RequiereAcceso.Tipo tipo, long segundos) {
        if (!configurado()) throw new IllegalStateException("Falta configurar APP_ADMIN_SECRET");
        return jwt.emitir("admin", tipo.name(), segundos).token();
    }

    private boolean valido(String cabecera, RequiereAcceso.Tipo tipo) {
        if (!configurado() || cabecera == null || !cabecera.startsWith("Bearer ")) return false;
        try {
            return tipo.name().equals(jwt.validar(cabecera.substring(7)).rol());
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

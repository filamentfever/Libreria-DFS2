package com.libreriajuanin.seguridad.jwt;

import java.util.List;
import java.util.Map;

/**
 * Emite los tokens de servicio (comunicación máquina a máquina) que viajan en la
 * cabecera {@link #CABECERA}. Los usa el Gateway al reenviar una petición y cada
 * microservicio al llamar a otro por OpenFeign.
 *
 * <p>El token lleva la audiencia {@code SERVICIO} y los roles {@code SERVICIO} y
 * {@code STOCK_INTERNO}, para que también pueda invocar los endpoints internos de stock.
 * Su duración es corta (60 s por defecto): si se filtra, deja de servir casi de inmediato.</p>
 */
public final class TokenServicio {

    /** Cabecera propia para no pisar el {@code Authorization} del usuario. */
    public static final String CABECERA = "X-Servicio-Token";

    /** Rol que identifica a un microservicio emisor. */
    public static final String ROL_SERVICIO = "SERVICIO";

    private static final long DURACION_POR_DEFECTO = 60;

    private final ValidadorSesiones sesiones;
    private final long duracionSegundos;

    public TokenServicio(ValidadorSesiones sesiones) {
        this(sesiones, DURACION_POR_DEFECTO);
    }

    public TokenServicio(ValidadorSesiones sesiones, long duracionSegundos) {
        this.sesiones = sesiones;
        this.duracionSegundos = duracionSegundos > 0 ? duracionSegundos : DURACION_POR_DEFECTO;
    }

    public boolean configurado() {
        return sesiones.servicioConfigurado();
    }

    /** Devuelve el valor completo listo para la cabecera: {@code Bearer <jwt>}. */
    public String emitir() {
        if (!configurado()) {
            throw new IllegalStateException(
                    "Falta configurar APP_SERVICE_SECRET (mínimo 32 caracteres) para el token de servicio.");
        }
        return "Bearer " + sesiones.emitirToken(
                "servicio",
                ROL_SERVICIO,
                duracionSegundos,
                ValidadorSesiones.AUD_SERVICIO,
                List.of(ROL_SERVICIO, JwtService.ROL_STOCK_INTERNO),
                Map.of());
    }
}

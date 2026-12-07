package com.libreriajuanin.seguridad.jwt;

import java.util.List;
import java.util.Map;

/**
 * Único punto de emisión y validación de JWT de la aplicación.
 *
 * <p>Mantiene las claves de cliente ({@code APP_JWT_SECRET}), administrativa
 * ({@code APP_ADMIN_SECRET}) y de servicio ({@code APP_SERVICE_SECRET}) desde
 * <strong>un mismo componente</strong>, compartido por el Gateway y por todos los
 * microservicios. La diferencia viaja en el claim {@code aud}, de modo que
 * un token de cliente nunca puede abrir un endpoint administrativo o de servicio aunque pase
 * por el mismo filtro.</p>
 */
public final class ValidadorSesiones {

    public static final String AUD_CLIENTE = "CLIENTE";
    public static final String AUD_ADMIN = "ADMIN";
    public static final String AUD_SERVICIO = "SERVICIO";

    private final JwtService claveCliente;
    private final JwtService claveAdmin;
    private final JwtService claveServicio;

    /** Constructor historico: el token de servicio reutiliza la clave administrativa. */
    public ValidadorSesiones(String secretoCliente, String secretoAdmin) {
        this(secretoCliente, secretoAdmin, null);
    }

    /**
     * @param secretoCliente  clave de las sesiones de cliente (APP_JWT_SECRET)
     * @param secretoAdmin    clave de las sesiones administrativas (APP_ADMIN_SECRET)
     * @param secretoServicio clave exclusiva de los tokens entre microservicios
     *                        (APP_SERVICE_SECRET). Si se omite, se usa la administrativa
     *                        para no romper instalaciones antiguas.
     */
    public ValidadorSesiones(String secretoCliente, String secretoAdmin, String secretoServicio) {
        this.claveCliente = new JwtService(secretoCliente);
        this.claveAdmin = new JwtService(secretoAdmin);
        String servicio = secretoServicio == null || secretoServicio.isBlank()
                ? secretoAdmin
                : secretoServicio;
        this.claveServicio = new JwtService(servicio);
    }

    public boolean configurado() {
        return claveCliente.configurado();
    }

    public boolean adminConfigurado() {
        return claveAdmin.configurado();
    }

    /** Indica si existe una clave valida para emitir/validar tokens de servicio. */
    public boolean servicioConfigurado() {
        return claveServicio.configurado();
    }

    /** Emite con la clave que corresponde a la audiencia. */
    public SesionJwt emitir(String sujeto, String rol, long segundos, String audiencia,
                            List<String> roles, Map<String, String> datos) {
        JwtService emisor = emisorDe(audiencia);
        if (!emisor.configurado()) {
            throw new IllegalStateException("Falta configurar el secreto JWT para la audiencia " + audiencia);
        }
        return emisor.emitir(sujeto, rol, segundos, audiencia, roles, datos);
    }

    public String emitirToken(String sujeto, String rol, long segundos, String audiencia,
                              List<String> roles, Map<String, String> datos) {
        return emitir(sujeto, rol, segundos, audiencia, roles, datos).token();
    }

    /**
     * Valida firma, emisor, vencimiento y la audiencia esperada.
     * Se prueban ambas claves: así el Gateway y cualquier microservicio aceptan los dos tipos
     * de token con el mismo código. Un token de ADMIN puede usar rutas de CLIENTE (pero no al revés).
     */
    public SesionAutenticada validar(String authorization, String audienciaEsperada) {
        SesionAutenticada sesion = validar(authorization);
        if (!permite(audienciaEsperada, sesion.audiencia())) {
            throw new JwtInvalidoException("Este token no es válido para " + audienciaEsperada + ".");
        }
        return sesion;
    }

    /** Valida cualquiera de las claves sin imponer audiencia (lo usa el microservicio de usuarios). */
    public SesionAutenticada validar(String authorization) {
        String token = extraerBearer(authorization);
        JwtInvalidoException ultimoError = null;
        for (JwtService emisor : new JwtService[] {claveCliente, claveAdmin, claveServicio}) {
            if (!emisor.configurado()) continue;
            try {
                TokenJwt datos = emisor.validar(token);
                // La audiencia debe coincidir con la clave que firmo el token: asi nadie
                // puede firmar un token de cliente con APP_JWT_SECRET y presentarlo como ADMIN.
                String audiencia = audienciaDe(datos, emisor);
                return new SesionAutenticada(datos.sujeto(), datos.rol(), datos.roles(), audiencia, datos.expiraEn());
            } catch (JwtInvalidoException ex) {
                ultimoError = ex;
            }
        }
        throw ultimoError != null ? ultimoError : new JwtInvalidoException("El servidor no tiene configurado el secreto JWT.");
    }

    private JwtService emisorDe(String audiencia) {
        if (AUD_CLIENTE.equals(audiencia)) return claveCliente;
        if (AUD_SERVICIO.equals(audiencia)) return claveServicio;
        return claveAdmin;
    }

    private static boolean permite(String esperada, String actual) {
        if (esperada == null || esperada.isBlank()) return true;
        if (esperada.equals(actual)) return true;
        return AUD_CLIENTE.equals(esperada) && AUD_ADMIN.equals(actual);
    }

    /**
     * Comprueba que el claim {@code aud} sea coherente con la clave que verificó la firma.
     * Los tokens antiguos no tenían {@code aud}; se infiere del rol para no invalidar sesiones.
     */
    private String audienciaDe(TokenJwt datos, JwtService emisor) {
        String declarada = datos.audiencia();
        if (emisor == claveCliente) {
            if (declarada != null && !declarada.isBlank() && !AUD_CLIENTE.equals(declarada)) {
                throw new JwtInvalidoException("La audiencia del token no coincide con su firma.");
            }
            return AUD_CLIENTE;
        }
        if (emisor == claveServicio) {
            if (declarada != null && !declarada.isBlank() && !AUD_SERVICIO.equals(declarada)) {
                throw new JwtInvalidoException("La audiencia del token no coincide con su firma.");
            }
            return AUD_SERVICIO;
        }
        // Clave administrativa: conserva la compatibilidad con tokens antiguos de servicio.
        if (declarada != null && !declarada.isBlank()) {
            if (!AUD_ADMIN.equals(declarada) && !AUD_SERVICIO.equals(declarada)) {
                throw new JwtInvalidoException("La audiencia del token no es valida.");
            }
            return declarada;
        }
        return JwtService.ROL_STOCK_INTERNO.equals(datos.rol()) ? AUD_SERVICIO : AUD_ADMIN;
    }

    private static String extraerBearer(String cabecera) {
        if (cabecera == null || !cabecera.startsWith("Bearer ")) {
            throw new JwtInvalidoException("Falta el token Bearer.");
        }
        String token = cabecera.substring(7).trim();
        if (token.isEmpty()) throw new JwtInvalidoException("Falta el token Bearer.");
        return token;
    }
}

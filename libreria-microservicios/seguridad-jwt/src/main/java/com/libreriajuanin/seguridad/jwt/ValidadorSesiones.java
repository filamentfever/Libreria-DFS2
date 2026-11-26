package com.libreriajuanin.seguridad.jwt;

import java.util.List;
import java.util.Map;

/**
 * Único punto de emisión y validación de JWT de la aplicación.
 *
 * <p>Mantiene las dos claves que ya existían ({@code APP_JWT_SECRET} para las sesiones de
 * cliente y {@code APP_ADMIN_SECRET} para las administrativas) pero las usa desde
 * <strong>un mismo componente</strong>, compartido por el Gateway y por todos los
 * microservicios. La diferencia cliente/admin viaja en el claim {@code aud}, de modo que
 * un token de cliente nunca puede abrir un endpoint administrativo aunque pase por el
 * mismo filtro.</p>
 */
public final class ValidadorSesiones {

    public static final String AUD_CLIENTE = "CLIENTE";
    public static final String AUD_ADMIN = "ADMIN";
    public static final String AUD_SERVICIO = "SERVICIO";

    private final JwtService claveCliente;
    private final JwtService claveAdmin;

    public ValidadorSesiones(String secretoCliente, String secretoAdmin) {
        this.claveCliente = new JwtService(secretoCliente);
        this.claveAdmin = new JwtService(secretoAdmin);
    }

    public boolean configurado() {
        return claveCliente.configurado();
    }

    public boolean adminConfigurado() {
        return claveAdmin.configurado();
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

    /** Valida cualquiera de las dos claves sin imponer audiencia (lo usa el microservicio de usuarios). */
    public SesionAutenticada validar(String authorization) {
        String token = extraerBearer(authorization);
        JwtInvalidoException ultimoError = null;
        for (JwtService emisor : new JwtService[] {claveCliente, claveAdmin}) {
            if (!emisor.configurado()) continue;
            try {
                TokenJwt datos = emisor.validar(token);
                // La audiencia debe coincidir con la clave que firmó el token: así nadie
                // puede firmar un token de cliente con APP_JWT_SECRET y presentarlo como ADMIN.
                String audiencia = audienciaDe(datos, emisor == claveCliente);
                return new SesionAutenticada(datos.sujeto(), datos.rol(), datos.roles(), audiencia, datos.expiraEn());
            } catch (JwtInvalidoException ex) {
                ultimoError = ex;
            }
        }
        throw ultimoError != null ? ultimoError : new JwtInvalidoException("El servidor no tiene configurado el secreto JWT.");
    }

    private JwtService emisorDe(String audiencia) {
        return AUD_CLIENTE.equals(audiencia) ? claveCliente : claveAdmin;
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
    private static String audienciaDe(TokenJwt datos, boolean firmadoConClaveCliente) {
        String declarada = datos.audiencia();
        if (firmadoConClaveCliente) {
            if (declarada != null && !declarada.isBlank() && !AUD_CLIENTE.equals(declarada)) {
                throw new JwtInvalidoException("La audiencia del token no coincide con su firma.");
            }
            return AUD_CLIENTE;
        }
        if (declarada != null && !declarada.isBlank()) {
            if (!AUD_ADMIN.equals(declarada) && !AUD_SERVICIO.equals(declarada)) {
                throw new JwtInvalidoException("La audiencia del token no es válida.");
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

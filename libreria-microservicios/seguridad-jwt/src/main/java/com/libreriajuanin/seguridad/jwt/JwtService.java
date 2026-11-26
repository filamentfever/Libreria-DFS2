package com.libreriajuanin.seguridad.jwt;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Emisor y validador de JSON Web Tokens con el algoritmo HS256 (HMAC-SHA256).
 *
 * <p>Genera tokens con el formato compacto estándar
 * {@code cabecera.payload.firma}, por lo que se pueden inspeccionar en jwt.io o validar
 * con cualquier librería JWT usando el mismo secreto.</p>
 *
 * <p>Se implementó solo con la biblioteca estándar de Java para que el proyecto compile sin
 * dependencias adicionales. El secreto debe tener al menos 32 caracteres (256 bits).</p>
 */
public final class JwtService {

    public static final String ROL_ADMIN = "ADMIN";
    public static final String ROL_STOCK_INTERNO = "STOCK_INTERNO";
    public static final String ROL_USUARIO = "USUARIO";

    private static final String EMISOR = "libreria-juanin";
    private static final String ALGORITMO = "HS256";
    private static final String TIPO = "JWT";
    private static final String CABECERA = "{\"alg\":\"" + ALGORITMO + "\",\"typ\":\"" + TIPO + "\"}";
    private static final long SEGUNDOS_MINIMOS = 1;
    private static final int LONGITUD_MAXIMA = 4096;
    private static final Set<String> RESERVADOS = Set.of("iss", "sub", "rol", "iat", "exp", "jti");

    private final byte[] clave;

    public JwtService(String secreto) {
        String valor = secreto == null ? "" : secreto.trim();
        this.clave = valor.getBytes(StandardCharsets.UTF_8);
    }

    /** Un secreto de menos de 32 caracteres no es seguro para firmar con HS256. */
    public boolean configurado() {
        return clave.length >= 32;
    }

    /** Emite un token sin datos adicionales. */
    public SesionJwt emitir(String sujeto, String rol, long segundos) {
        return emitir(sujeto, rol, segundos, Map.of());
    }

    /**
     * Emite un token firmado.
     *
     * @param sujeto   identificador del dueño (id del usuario o "admin")
     * @param rol      rol que se podrá leer al validar el token
     * @param segundos duración del token
     * @param datos    datos extra de texto que quedarán en el payload
     */
    public SesionJwt emitir(String sujeto, String rol, long segundos, Map<String, String> datos) {
        if (!configurado()) {
            throw new IllegalStateException("Falta configurar un secreto JWT de al menos 32 caracteres");
        }
        if (sujeto == null || sujeto.isBlank() || rol == null || rol.isBlank()) {
            throw new IllegalArgumentException("El sujeto y el rol del token son obligatorios");
        }

        long ahora = Instant.now().getEpochSecond();
        long expira = ahora + Math.max(SEGUNDOS_MINIMOS, segundos);

        StringBuilder payload = new StringBuilder("{");
        agregarTexto(payload, "iss", EMISOR, true);
        agregarTexto(payload, "sub", sujeto, false);
        agregarTexto(payload, "rol", rol, false);
        agregarNumero(payload, "iat", ahora, false);
        agregarNumero(payload, "exp", expira, false);
        agregarTexto(payload, "jti", UUID.randomUUID().toString(), false);
        if (datos != null) {
            for (Map.Entry<String, String> dato : new LinkedHashMap<>(datos).entrySet()) {
                if (dato.getKey() == null || RESERVADOS.contains(dato.getKey()) || dato.getValue() == null) continue;
                agregarTexto(payload, dato.getKey(), dato.getValue(), false);
            }
        }
        payload.append('}');

        String contenido = codificar(CABECERA) + "." + codificar(payload.toString());
        return new SesionJwt(contenido + "." + codificar(firmar(contenido)), expira);
    }

    /**
     * Emite un token con audiencia y roles explícitos. Es el método que usa
     * {@link ValidadorSesiones}; el método anterior queda para los tokens de cliente clásicos.
     */
    public SesionJwt emitir(String sujeto, String rol, long segundos, String audiencia,
                            List<String> roles, Map<String, String> datos) {
        if (audiencia == null || audiencia.isBlank()) {
            throw new IllegalArgumentException("La audiencia del token es obligatoria");
        }
        Map<String, String> extra = new LinkedHashMap<>();
        if (datos != null) extra.putAll(datos);
        extra.put("aud", audiencia);
        String listaRoles = roles == null || roles.isEmpty()
                ? rol
                : String.join(",", roles.stream().filter(r -> r != null && !r.isBlank()).toList());
        extra.put("roles", listaRoles.isEmpty() ? rol : listaRoles);
        return emitir(sujeto, rol, segundos, extra);
    }

    /**
     * Verifica firma, emisor y vencimiento.
     *
     * @throws JwtInvalidoException si el token no es válido
     */
    public TokenJwt validar(String token) {
        if (!configurado()) {
            throw new JwtInvalidoException("El servidor no tiene configurado el secreto JWT.");
        }
        if (token == null || token.isBlank()) {
            throw new JwtInvalidoException("Falta el token.");
        }
        if (token.length() > LONGITUD_MAXIMA) {
            throw new JwtInvalidoException("El token es demasiado largo.");
        }

        String[] partes = token.split("\\.", -1);
        if (partes.length != 3) {
            throw new JwtInvalidoException("El token no tiene el formato JWT esperado.");
        }

        String contenido = partes[0] + "." + partes[1];
        byte[] firmaRecibida;
        try {
            firmaRecibida = Base64.getUrlDecoder().decode(partes[2]);
        } catch (IllegalArgumentException ex) {
            throw new JwtInvalidoException("La firma del token no es válida.");
        }
        if (!MessageDigest.isEqual(firmar(contenido), firmaRecibida)) {
            throw new JwtInvalidoException("La firma del token no es válida.");
        }

        String cabecera;
        String payload;
        try {
            cabecera = new String(Base64.getUrlDecoder().decode(partes[0]), StandardCharsets.UTF_8);
            payload = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new JwtInvalidoException("El contenido del token no es válido.");
        }

        if (!ALGORITMO.equals(leerTexto(cabecera, "alg")) || !TIPO.equals(leerTexto(cabecera, "typ"))) {
            throw new JwtInvalidoException("El algoritmo del token no está permitido.");
        }
        if (!EMISOR.equals(leerTexto(payload, "iss"))) {
            throw new JwtInvalidoException("El token no fue emitido por esta aplicación.");
        }

        Long emitido = leerNumero(payload, "iat");
        Long expira = leerNumero(payload, "exp");
        if (expira == null) {
            throw new JwtInvalidoException("El token no indica cuándo vence.");
        }
        if (expira <= Instant.now().getEpochSecond()) {
            throw new JwtInvalidoException("La sesión expiró. Vuelve a iniciar sesión.");
        }

        String sujeto = leerTexto(payload, "sub");
        String rol = leerTexto(payload, "rol");
        if (sujeto == null || sujeto.isBlank() || rol == null || rol.isBlank()) {
            throw new JwtInvalidoException("El token no tiene sujeto o rol.");
        }
        String audiencia = leerTexto(payload, "aud");
        String textoRoles = leerTexto(payload, "roles");
        List<String> roles = textoRoles == null || textoRoles.isBlank()
                ? List.of(rol)
                : Arrays.stream(textoRoles.split(",")).map(String::trim).filter(r -> !r.isEmpty()).toList();
        return new TokenJwt(sujeto, rol, emitido == null ? 0 : emitido, expira, audiencia, roles);
    }

    // --------------------------------------------------------------- interno

    private String codificar(String valor) {
        return codificar(valor.getBytes(StandardCharsets.UTF_8));
    }

    private static String codificar(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private byte[] firmar(String contenido) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(clave, "HmacSHA256"));
            return mac.doFinal(contenido.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se pudo firmar el token JWT", ex);
        }
    }

    private static void agregarTexto(StringBuilder json, String clave, String valor, boolean primero) {
        separar(json, primero);
        json.append('"').append(clave).append("\":\"").append(escapar(valor)).append('"');
    }

    private static void agregarNumero(StringBuilder json, String clave, long valor, boolean primero) {
        separar(json, primero);
        json.append('"').append(clave).append("\":").append(valor);
    }

    private static void separar(StringBuilder json, boolean primero) {
        if (!primero) json.append(',');
    }

    private static String escapar(String valor) {
        StringBuilder salida = new StringBuilder(valor.length() + 8);
        for (int i = 0; i < valor.length(); i++) {
            char c = valor.charAt(i);
            switch (c) {
                case '"' -> salida.append("\\\"");
                case '\\' -> salida.append("\\\\");
                case '\n' -> salida.append("\\n");
                case '\r' -> salida.append("\\r");
                case '\t' -> salida.append("\\t");
                default -> {
                    if (c < 0x20) {
                        salida.append(String.format("\\u%04x", (int) c));
                    } else {
                        salida.append(c);
                    }
                }
            }
        }
        return salida.toString();
    }

    private static String leerTexto(String json, String clave) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(clave) + "\"\\s*:\\s*\"([^\"]*)\"")
                .matcher(json);
        return matcher.find() ? desescapar(matcher.group(1)) : null;
    }

    private static Long leerNumero(String json, String clave) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(clave) + "\"\\s*:\\s*(-?\\d+)")
                .matcher(json);
        return matcher.find() ? Long.valueOf(matcher.group(1)) : null;
    }

    private static String desescapar(String valor) {
        StringBuilder salida = new StringBuilder(valor.length());
        for (int i = 0; i < valor.length(); i++) {
            char c = valor.charAt(i);
            if (c != '\\' || i + 1 >= valor.length()) {
                salida.append(c);
                continue;
            }
            char siguiente = valor.charAt(++i);
            switch (siguiente) {
                case 'n' -> salida.append('\n');
                case 'r' -> salida.append('\r');
                case 't' -> salida.append('\t');
                case 'u' -> {
                    if (i + 4 < valor.length()) {
                        salida.append((char) Integer.parseInt(valor.substring(i + 1, i + 5), 16));
                        i += 4;
                    }
                }
                default -> salida.append(siguiente);
            }
        }
        return salida.toString();
    }
}

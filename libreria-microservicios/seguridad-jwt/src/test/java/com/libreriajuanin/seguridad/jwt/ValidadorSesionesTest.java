package com.libreriajuanin.seguridad.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ValidadorSesionesTest {

    private static final String CLIENTE = "libreria-juanin-secreto-cliente-con-mas-de-32-caracteres";
    private static final String ADMIN = "libreria-juanin-secreto-admin-con-mas-de-32-caracteres";
    private static final String SERVICIO = "libreria-juanin-secreto-servicio-con-mas-de-32-caracteres";

    private final ValidadorSesiones validador = new ValidadorSesiones(CLIENTE, ADMIN);
    private final ValidadorSesiones validadorConServicio = new ValidadorSesiones(CLIENTE, ADMIN, SERVICIO);

    @Test
    void clienteYAdmin_usanElMismoValidadorPeroNoSeMezclan() {
        String tokenCliente = validador.emitirToken("42", JwtService.ROL_USUARIO, 600,
                ValidadorSesiones.AUD_CLIENTE, List.of(JwtService.ROL_USUARIO), Map.of());
        String tokenAdmin = validador.emitirToken("admin", JwtService.ROL_ADMIN, 600,
                ValidadorSesiones.AUD_ADMIN, List.of(JwtService.ROL_ADMIN), Map.of());

        assertThat(validador.validar("Bearer " + tokenCliente, ValidadorSesiones.AUD_CLIENTE).sujeto())
                .isEqualTo("42");
        assertThat(validador.validar("Bearer " + tokenAdmin, ValidadorSesiones.AUD_ADMIN).tieneRol("ADMIN"))
                .isTrue();

        assertThatThrownBy(() -> validador.validar("Bearer " + tokenCliente, ValidadorSesiones.AUD_ADMIN))
                .isInstanceOf(JwtInvalidoException.class);
    }

    @Test
    void tokenAdmin_puedeUsarRutasDeCliente() {
        String tokenAdmin = validador.emitir("admin", JwtService.ROL_ADMIN, 600,
                ValidadorSesiones.AUD_ADMIN, List.of(JwtService.ROL_ADMIN), Map.of()).token();

        assertThat(validador.validar("Bearer " + tokenAdmin, ValidadorSesiones.AUD_CLIENTE).sujeto())
                .isEqualTo("admin");
    }

    @Test
    void tokenFirmadoConClaveCliente_noPuedeDeclararAudienciaAdmin() {
        String falsoAdmin = new JwtService(CLIENTE).emitir("7", JwtService.ROL_ADMIN, 600,
                Map.of("aud", ValidadorSesiones.AUD_ADMIN, "roles", "ADMIN")).token();

        assertThatThrownBy(() -> validador.validar("Bearer " + falsoAdmin, ValidadorSesiones.AUD_ADMIN))
                .isInstanceOf(JwtInvalidoException.class);
    }

    @Test
    void tokenAntiguoSinAud_seInfiereDelRol() {
        JwtService emisor = new JwtService(CLIENTE);
        String antiguo = emisor.emitir("7", JwtService.ROL_USUARIO, 600).token();

        SesionAutenticada sesion = validador.validar("Bearer " + antiguo, ValidadorSesiones.AUD_CLIENTE);

        assertThat(sesion.audiencia()).isEqualTo(ValidadorSesiones.AUD_CLIENTE);
        assertThat(sesion.tieneRol(JwtService.ROL_USUARIO)).isTrue();
    }

    @Test
    void tokenDeServicio_usaSuPropiaClaveYAudiencia() {
        String token = validadorConServicio.emitirToken("servicio", TokenServicio.ROL_SERVICIO, 600,
                ValidadorSesiones.AUD_SERVICIO,
                List.of(TokenServicio.ROL_SERVICIO, JwtService.ROL_STOCK_INTERNO), Map.of());

        SesionAutenticada sesion = validadorConServicio.validar("Bearer " + token,
                ValidadorSesiones.AUD_SERVICIO);

        assertThat(sesion.audiencia()).isEqualTo(ValidadorSesiones.AUD_SERVICIO);
        assertThat(sesion.tieneRol(TokenServicio.ROL_SERVICIO)).isTrue();
        assertThat(sesion.tieneRol(JwtService.ROL_STOCK_INTERNO)).isTrue();
        assertThat(sesion.tieneRol(JwtService.ROL_ADMIN)).isFalse();
    }

    @Test
    void tokenDeServicio_noAbreRutasDeClienteNiDeAdmin() {
        String token = validadorConServicio.emitirToken("servicio", TokenServicio.ROL_SERVICIO, 600,
                ValidadorSesiones.AUD_SERVICIO, List.of(TokenServicio.ROL_SERVICIO), Map.of());

        assertThatThrownBy(() -> validadorConServicio.validar("Bearer " + token,
                ValidadorSesiones.AUD_ADMIN))
                .isInstanceOf(JwtInvalidoException.class);
        assertThatThrownBy(() -> validadorConServicio.validar("Bearer " + token,
                ValidadorSesiones.AUD_CLIENTE))
                .isInstanceOf(JwtInvalidoException.class);
    }

    @Test
    void tokenDeCliente_noSeAceptaComoTokenDeServicio() {
        String tokenCliente = validadorConServicio.emitirToken("42", JwtService.ROL_USUARIO, 600,
                ValidadorSesiones.AUD_CLIENTE, List.of(JwtService.ROL_USUARIO), Map.of());

        assertThatThrownBy(() -> validadorConServicio.validar("Bearer " + tokenCliente,
                ValidadorSesiones.AUD_SERVICIO))
                .isInstanceOf(JwtInvalidoException.class);
    }
}

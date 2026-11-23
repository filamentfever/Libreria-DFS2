package com.libreriajuanin.seguridad.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRETO =
            "libreria-juanin-secreto-jwt-de-desarrollo-cambiar-en-produccion";

    private final JwtService jwt = new JwtService(SECRETO);

    @Test
    void emitirYValidar_conservaSujetoRolYDatos() {
        SesionJwt sesion = jwt.emitir("42", JwtService.ROL_USUARIO, 600,
                Map.of("username", "ana", "email", "ana@mail.cl"));

        TokenJwt token = jwt.validar(sesion.token());

        assertThat(token.sujeto()).isEqualTo("42");
        assertThat(token.rol()).isEqualTo(JwtService.ROL_USUARIO);
        assertThat(token.expiraEn()).isEqualTo(sesion.expiraEn());
        assertThat(sesion.token().split("\\.")).hasSize(3);
    }

    @Test
    void validar_firmaAlterada_lanzaJwtInvalido() {
        String token = jwt.emitir("42", JwtService.ROL_USUARIO, 600).token();
        String alterado = token.substring(0, token.length() - 2) + "xx";

        assertThatThrownBy(() -> jwt.validar(alterado))
                .isInstanceOf(JwtInvalidoException.class)
                .hasMessageContaining("firma");
    }

    @Test
    void validar_otroSecreto_lanzaJwtInvalido() {
        String token = jwt.emitir("42", JwtService.ROL_USUARIO, 600).token();
        JwtService otro = new JwtService("otro-secreto-de-pruebas-con-mas-de-32-caracteres");

        assertThatThrownBy(() -> otro.validar(token))
                .isInstanceOf(JwtInvalidoException.class);
    }

    @Test
    void emitir_secretoCorto_lanzaIllegalState() {
        JwtService corto = new JwtService("corto");

        assertThat(corto.configurado()).isFalse();
        assertThatThrownBy(() -> corto.emitir("1", JwtService.ROL_USUARIO, 60))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void validar_textoQueNoEsJwt_lanzaJwtInvalido() {
        assertThatThrownBy(() -> jwt.validar("no-es-un-token"))
                .isInstanceOf(JwtInvalidoException.class);
    }
}

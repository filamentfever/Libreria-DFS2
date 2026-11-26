package com.libreriajuanin.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.libreriajuanin.seguridad.jwt.ValidadorSesiones;
import org.junit.jupiter.api.Test;

class PoliticasSeguridadTest {

    private final PoliticasSeguridad politicas = new PoliticasSeguridad();

    @Test
    void loginAdminEsPublicoPeroElRestoDelPanelNo() {
        assertThat(politicas.requisito("/api/admin/acceso", "POST").esPublico()).isTrue();
        assertThat(politicas.requisito("/api/admin/acceso", "GET").audiencia())
                .isEqualTo(ValidadorSesiones.AUD_ADMIN);
        assertThat(politicas.requisito("/api/admin/productos", "DELETE").rol()).isEqualTo("ADMIN");
    }

    @Test
    void stockInternoNoSeConfundeConAdministracion() {
        assertThat(politicas.requisito("/api/productos/12/descontar-stock", "POST").audiencia())
                .isEqualTo(ValidadorSesiones.AUD_SERVICIO);
        assertThat(politicas.requisito("/api/productos/12", "PATCH").audiencia())
                .isEqualTo(ValidadorSesiones.AUD_ADMIN);
    }

    @Test
    void catalogoPublicoYCuentaCliente() {
        assertThat(politicas.requisito("/api/productos", "GET").esPublico()).isTrue();
        assertThat(politicas.requisito("/api/usuarios/42/direcciones", "POST").audiencia())
                .isEqualTo(ValidadorSesiones.AUD_CLIENTE);
    }
}

package com.libreriajuanin.seguridad.servicio;

import static org.assertj.core.api.Assertions.assertThat;

import com.libreriajuanin.seguridad.jwt.JwtService;
import com.libreriajuanin.seguridad.jwt.TokenServicio;
import com.libreriajuanin.seguridad.jwt.ValidadorSesiones;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class FiltroServicioTest {

    private static final String CLIENTE = "libreria-juanin-secreto-cliente-con-mas-de-32-caracteres";
    private static final String ADMIN = "libreria-juanin-secreto-admin-con-mas-de-32-caracteres";
    private static final String SERVICIO = "libreria-juanin-secreto-servicio-con-mas-de-32-caracteres";

    private final ValidadorSesiones validador = new ValidadorSesiones(CLIENTE, ADMIN, SERVICIO);
    private final TokenServicio tokenServicio = new TokenServicio(validador, 60);
    private final FiltroServicio filtro = new FiltroServicio(validador);

    @Test
    void sinToken_devuelve401() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/productos");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filtro.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void conTokenDeServicio_pasa() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/productos");
        request.addHeader(TokenServicio.CABECERA, tokenServicio.emitir());
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filtro.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void conTokenDeCliente_devuelve401() throws Exception {
        String tokenCliente = validador.emitirToken("42", JwtService.ROL_USUARIO, 60,
                ValidadorSesiones.AUD_CLIENTE, List.of(JwtService.ROL_USUARIO), Map.of());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/productos");
        request.addHeader(TokenServicio.CABECERA, "Bearer " + tokenCliente);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filtro.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void preflightYActuator_noExigenToken() throws Exception {
        MockHttpServletRequest options = new MockHttpServletRequest("OPTIONS", "/api/productos");
        MockFilterChain chainOptions = new MockFilterChain();
        filtro.doFilter(options, new MockHttpServletResponse(), chainOptions);
        assertThat(chainOptions.getRequest()).isNotNull();

        MockHttpServletRequest actuator = new MockHttpServletRequest("GET", "/actuator/health");
        MockFilterChain chainActuator = new MockFilterChain();
        filtro.doFilter(actuator, new MockHttpServletResponse(), chainActuator);
        assertThat(chainActuator.getRequest()).isNotNull();
    }
}

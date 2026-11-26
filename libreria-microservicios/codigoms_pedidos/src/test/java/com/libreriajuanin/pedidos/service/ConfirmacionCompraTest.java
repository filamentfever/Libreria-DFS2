package com.libreriajuanin.pedidos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import com.libreriajuanin.pedidos.TestDataFactory;
import com.libreriajuanin.pedidos.client.CarritoClient;
import com.libreriajuanin.pedidos.client.CatalogoClient;
import com.libreriajuanin.pedidos.client.PagosClient;
import com.libreriajuanin.pedidos.dto.PagoTarjetaRequestDTO;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
    "eureka.client.enabled=false",
    "spring.datasource.url=jdbc:h2:mem:compras-test;MODE=MySQL",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ConfirmacionCompraTest {
    @Autowired ConfirmacionCompra confirmacion;
    @MockitoBean CarritoClient carrito;
    @MockitoBean CatalogoClient catalogo;
    @MockitoBean PagosClient pagos;

    @Test
    void repetirLaConfirmacionDevuelveElPedidoSinRepetirSusEfectos() {
        var dto = TestDataFactory.unCheckoutDomicilio();
        var clave = UUID.randomUUID().toString();
        when(carrito.obtenerCarrito(1L)).thenReturn(TestDataFactory.unCarritoDTO());
        when(catalogo.obtenerProducto(10L)).thenReturn(TestDataFactory.unProductoDTO(10));
        when(pagos.pagarConTarjeta(any(PagoTarjetaRequestDTO.class))).thenReturn(TestDataFactory.pagoAprobado());

        var primero = confirmacion.confirmar(dto, clave);
        var repetido = confirmacion.confirmar(dto, clave);

        assertThat(repetido.getNumero()).isEqualTo(primero.getNumero());
        verify(pagos, times(1)).pagarConTarjeta(any(PagoTarjetaRequestDTO.class));
        verify(catalogo, times(1)).descontarLote(Map.of(10L, 2), clave);
        verify(carrito, times(1)).vaciarCarrito(1L);
    }
}

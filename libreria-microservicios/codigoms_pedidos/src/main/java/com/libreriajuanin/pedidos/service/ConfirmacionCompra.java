package com.libreriajuanin.pedidos.service;

import com.libreriajuanin.pedidos.client.CarritoClient;
import com.libreriajuanin.pedidos.dto.CheckoutRequestDTO;
import com.libreriajuanin.pedidos.dto.PedidoResponseDTO;
import com.libreriajuanin.pedidos.exception.PagoRechazadoException;
import com.libreriajuanin.pedidos.exception.ReglaNegocioException;
import com.libreriajuanin.pedidos.model.IntentoCompra;
import com.libreriajuanin.pedidos.repository.IntentoCompraRepository;
import com.libreriajuanin.pedidos.repository.PedidoRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ConfirmacionCompra {
    private static final Logger LOG = LoggerFactory.getLogger(ConfirmacionCompra.class);
    private final IntentoCompraRepository intentos;
    private final PedidoRepository pedidos;
    private final PedidoService servicio;
    private final CarritoClient carrito;
    private final TransactionTemplate transaccion;

    public ConfirmacionCompra(IntentoCompraRepository intentos, PedidoRepository pedidos,
            PedidoService servicio, CarritoClient carrito, TransactionTemplate transaccion) {
        this.intentos = intentos;
        this.pedidos = pedidos;
        this.servicio = servicio;
        this.carrito = carrito;
        this.transaccion = transaccion;
    }

    public PedidoResponseDTO confirmar(CheckoutRequestDTO dto, String clave) {
        if (dto.getCarritoId() == null || dto.getCarritoId() < 1) {
            throw new ReglaNegocioException("Indica un carrito válido.");
        }
        String id = normalizar(clave);
        try {
            // INSERT explícito: dos solicitudes concurrentes no pueden adquirir la misma clave.
            intentos.saveAndFlush(new IntentoCompra(id, dto.getCarritoId()));
        } catch (DataIntegrityViolationException ex) {
            var anterior = intentos.findById(id);
            if (anterior.isEmpty()) throw ex;
            if (!dto.getCarritoId().equals(anterior.get().getCarritoId())) {
                throw conflicto("El identificador de compra pertenece a otro carrito.");
            }
            return transaccion.execute(tx -> pedidos.findByIntentoCompra(id).map(servicio::aDTO)
                    .orElseThrow(() -> conflicto("La compra sigue en proceso o requiere revisión. No la vuelvas a enviar con otro identificador. Referencia: " + id)));
        }

        PedidoResponseDTO pedido;
        try {
            pedido = servicio.crearPedido(dto, id);
        } catch (ReglaNegocioException | PagoRechazadoException | com.libreriajuanin.pedidos.exception.RecursoNoEncontradoException ex) {
            // Estas excepciones se originan en las validaciones previas o ante un rechazo explícito.
            transaccion.executeWithoutResult(tx -> intentos.eliminarPorId(id));
            throw ex;
        } catch (RuntimeException ex) {
            // Si el pedido alcanzó a guardarse, se devuelve (reintento tras un timeout de red).
            var yaCreado = transaccion.execute(tx -> pedidos.findByIntentoCompra(id).map(servicio::aDTO));
            if (yaCreado.isPresent()) {
                return yaCreado.get();
            }
            // No hay pedido: el intento no debe quedar bloqueado. El cobro es idempotente
            // por referencia, así que reintentar con la misma clave no duplica el pago.
            transaccion.executeWithoutResult(tx -> intentos.eliminarPorId(id));
            LOG.error("Compra revertida: intento {}, carrito {}, error {}",
                    id, dto.getCarritoId(), ex.getClass().getSimpleName(), ex);
            throw conflicto("No se pudo completar la compra y no se generó ningún pedido. "
                    + "Puedes intentarlo de nuevo. Referencia: " + id);
        }
        try {
            carrito.vaciarCarrito(dto.getCarritoId());
        } catch (RuntimeException ex) {
            LOG.warn("Pedido {} confirmado. No se pudo vaciar su carrito.", pedido.getNumero(), ex);
        }
        return pedido;
    }

    private String normalizar(String clave) {
        if (clave == null) return UUID.randomUUID().toString();
        try {
            String valor = UUID.fromString(clave).toString();
            if (!valor.equalsIgnoreCase(clave)) throw new IllegalArgumentException();
            return valor;
        } catch (IllegalArgumentException ex) {
            throw new ReglaNegocioException("El identificador de compra debe ser un UUID.");
        }
    }

    private ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }
}

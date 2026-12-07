import { render, screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { MemoryRouter } from "react-router"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { CheckoutModal } from "@/client/components/CheckoutModal"
import { ApiError } from "@/services/api"
import type { CheckoutPayload, Pedido } from "@/services/pedidosService"

const mocks = vi.hoisted(() => ({
  crear: vi.fn(),
  recargar: vi.fn(),
  onExito: vi.fn(),
  onCerrar: vi.fn(),
}))

vi.mock("@/services/pedidosService", () => ({
  pedidosService: { crear: mocks.crear },
}))

vi.mock("@/client/context/CarritoContext", () => ({
  useCarrito: () => ({
    carrito: {
      id: 7,
      usuario: "demo",
      fechaCreacion: "",
      items: [
        {
          id: 1,
          productoId: 10,
          nombreProducto: "Cuaderno Miku",
          precioUnitario: 5990,
          cantidad: 1,
          subtotal: 5990,
        },
      ],
      cantidadTotal: 1,
      total: 5990,
    },
    items: [
      {
        id: 1,
        productoId: 10,
        nombreProducto: "Cuaderno Miku",
        precioUnitario: 5990,
        cantidad: 1,
        subtotal: 5990,
      },
    ],
    total: 5990,
    recargar: mocks.recargar,
  }),
}))

vi.mock("@/hooks/useUsuarios", () => ({
  useUsuarios: () => ({ direcciones: [] }),
}))

vi.mock("@/hooks/usePagos", () => ({
  usePagos: () => ({
    cupon: null,
    validarCupon: vi.fn(),
    datosTransferencia: null,
    error: "",
  }),
}))

vi.mock("@/hooks/useEnvios", () => ({
  useCotizacionEnvio: () => ({ cotizacion: null, cargando: false, error: "" }),
}))

const pedido: Pedido = {
  id: 1,
  numero: "ORD-1001",
  usuario: "demo",
  fecha: "2026-12-05",
  estado: "NUEVO",
  estadoCliente: "Pendiente",
  entrega: "RETIRO",
  direccionDespacho: "Sucursal Centro",
  comuna: null,
  subtotal: 5990,
  descuento: 0,
  envio: 0,
  neto: 5034,
  iva: 956,
  total: 5990,
  cupon: null,
  medioPago: "TRANSFERENCIA",
  pagoConfirmado: true,
  codigoAutorizacion: "AUT-1",
  items: [
    {
      productoId: 10,
      nombreProducto: "Cuaderno Miku",
      precioUnitario: 5990,
      cantidad: 1,
      subtotal: 5990,
    },
  ],
}

function renderizar() {
  return render(
    <MemoryRouter>
      <CheckoutModal
        abierto
        onCerrar={mocks.onCerrar}
        onExito={mocks.onExito}
      />
    </MemoryRouter>
  )
}

async function comprarPorTransferencia() {
  const usuario = userEvent.setup()
  await usuario.click(screen.getByLabelText("Transferencia bancaria"))
  await usuario.click(screen.getByRole("button", { name: "Crear pedido" }))
}

beforeEach(() => {
  mocks.crear.mockReset()
  mocks.recargar.mockReset()
  mocks.recargar.mockResolvedValue(undefined)
  mocks.onExito.mockReset()
  mocks.onCerrar.mockReset()
  sessionStorage.clear()
  let secuencia = 0
  vi.stubGlobal("crypto", {
    randomUUID: () => {
      secuencia += 1
      return `00000000-0000-4000-8000-${String(secuencia).padStart(12, "0")}`
    },
  })
})

describe("CheckoutModal", () => {
  it("no confirma otro pedido cuando el backend responde 409", async () => {
    mocks.crear.mockRejectedValue(
      new ApiError(
        409,
        "La compra sigue en proceso o requiere revisión. No la vuelvas a enviar con otro identificador. Referencia: 00000000-0000-4000-8000-000000000001"
      )
    )
    renderizar()

    await comprarPorTransferencia()

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent("La compra sigue en proceso")
    })
    expect(mocks.onExito).not.toHaveBeenCalled()
    expect(screen.queryByText(/Pago simulado confirmado/i)).not.toBeInTheDocument()
    expect(screen.queryByText(/N.º de pedido/i)).not.toBeInTheDocument()
  })

  it("conserva el identificador del intento mientras el 409 siga pendiente", async () => {
    mocks.crear.mockRejectedValue(
      new ApiError(409, "La compra sigue en proceso o requiere revisión. Referencia: 00000000-0000-4000-8000-000000000001")
    )
    renderizar()

    await comprarPorTransferencia()
    await waitFor(() => expect(mocks.crear).toHaveBeenCalledTimes(1))

    await comprarPorTransferencia()
    await waitFor(() => expect(mocks.crear).toHaveBeenCalledTimes(2))

    const primero = mocks.crear.mock.calls[0][0] as CheckoutPayload
    const segundo = mocks.crear.mock.calls[1][0] as CheckoutPayload
    expect(segundo.intentoCompra).toBe(primero.intentoCompra)
    expect(sessionStorage.getItem("libreria.compra.7")).toBe(primero.intentoCompra)
  })

  it("mantiene la confirmación si el pedido se creó pero falla la recarga del carrito", async () => {
    mocks.crear.mockResolvedValue(pedido)
    mocks.recargar.mockRejectedValue(new Error("Carrito no disponible"))
    renderizar()

    await comprarPorTransferencia()

    await waitFor(() => {
      expect(screen.getByText(/Pedido recibido · transferencia pendiente|Pago simulado confirmado/i)).toBeInTheDocument()
    })
    expect(screen.getByText("ORD-1001")).toBeInTheDocument()
    expect(mocks.onExito).toHaveBeenCalledWith(pedido)
  })
})

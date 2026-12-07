import { render, screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { MemoryRouter } from "react-router"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ProductoCard } from "@/client/components/ProductoCard"
import type { Producto } from "@/services/catalogoService"

const carrito = vi.hoisted(() => ({
  agregar: vi.fn(),
  agregandoId: null as number | null,
  cargando: false,
  carrito: { id: 1, usuario: "demo", fechaCreacion: "", items: [], cantidadTotal: 0, total: 0 },
}))

vi.mock("@/client/context/CarritoContext", () => ({
  useCarrito: () => ({
    agregar: carrito.agregar,
    agregandoId: carrito.agregandoId,
    carrito: carrito.carrito,
    cargando: carrito.cargando,
  }),
}))

vi.mock("@/hooks/useFavoritos", () => ({
  useFavoritos: () => ({ esFavorito: () => false, alternar: vi.fn() }),
}))

const producto: Producto = {
  id: 10,
  slug: "cuaderno-miku",
  sku: "MIKU-001",
  nombre: "Cuaderno Miku",
  descripcion: "Cuaderno de prueba",
  precio: 5990,
  categoria: "Cuadernos",
  subcategoria: "Universitarios",
  marca: "Torre",
  colores: [],
  imagen: "/img/cuadernomiku.jpg",
  stock: 5,
  activo: true,
  nuevo: false,
  fechaIngreso: null,
}

function renderizar(productoAMostrar: Producto) {
  return render(
    <MemoryRouter>
      <ProductoCard producto={productoAMostrar} />
    </MemoryRouter>
  )
}

beforeEach(() => {
  carrito.agregar.mockReset()
  carrito.agregandoId = null
  carrito.cargando = false
})

describe("ProductoCard", () => {
  it("deshabilita la compra cuando el stock es cero", () => {
    renderizar({ ...producto, stock: 0 })

    expect(screen.getByRole("button", { name: "Agotado" })).toBeDisabled()
    expect(carrito.agregar).not.toHaveBeenCalled()
  })

  it("muestra un error si falla agregar al carrito", async () => {
    carrito.agregar.mockRejectedValue(new Error("No hay stock suficiente"))
    const usuario = userEvent.setup()
    renderizar(producto)

    await usuario.click(screen.getByRole("button", { name: "Agregar al carrito" }))

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent("No hay stock suficiente")
    })
    expect(screen.getByRole("button", { name: "Agregar al carrito" })).toBeEnabled()
  })
})

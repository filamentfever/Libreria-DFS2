import { describe, expect, it } from "vitest"
import { guardarSesionAdmin, leerSesionAdmin } from "@/services/sesionAdmin"
import { CLAVE_SESION, guardarSesion, leerSesion, type Sesion } from "@/services/sesionUsuario"

const cliente: Sesion = {
  nombre: "Ana",
  username: "ana",
  email: "ana@mail.cl",
  rut: "12.345.678-5",
  telefono: "+56912345678",
  password: "Demo1234!",
}

describe("sesión administrativa", () => {
  it("guarda el JWT admin dentro de la sesión única", () => {
    guardarSesion(cliente)
    guardarSesionAdmin({ token: "token-admin", venceEn: Math.floor(Date.now() / 1000) + 60 })

    expect(leerSesionAdmin()?.token).toBe("token-admin")
    // No existe una clave propia de admin: todo vive en CLAVE_SESION.
    expect(JSON.parse(localStorage.getItem(CLAVE_SESION) ?? "{}").token).toBe("token-admin")
  })

  it("un token admin vencido deja de ser válido", () => {
    guardarSesion(cliente)
    guardarSesionAdmin({ token: "token-admin", venceEn: Math.floor(Date.now() / 1000) - 1 })

    expect(leerSesionAdmin()).toBeNull()
  })

  it("cerrar la sesión admin conserva los datos de cliente", () => {
    guardarSesion(cliente)
    guardarSesionAdmin({ token: "token-admin", venceEn: Math.floor(Date.now() / 1000) + 60 })

    guardarSesionAdmin(null)

    expect(leerSesionAdmin()).toBeNull()
    expect(leerSesion()?.username).toBe("ana")
  })
})

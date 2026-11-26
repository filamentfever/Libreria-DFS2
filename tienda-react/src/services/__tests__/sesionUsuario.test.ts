import { describe, expect, it } from "vitest"
import {
  CLAVE_SESION,
  cerrarSesionAdministrativa,
  esAdmin,
  guardarSesion,
  guardarSesionAdministrativa,
  guardarTokenCliente,
  leerSesion,
  type Sesion,
} from "@/services/sesionUsuario"

const cliente: Sesion = {
  nombre: "Ana",
  username: "ana",
  email: "ana@mail.cl",
  rut: "12.345.678-5",
  telefono: "+56912345678",
  token: "token-cliente",
  roles: ["USUARIO"],
}

describe("sesión única de usuario", () => {
  it("guarda y lee la sesión completa", () => {
    guardarSesion(cliente)

    expect(leerSesion()).toEqual(cliente)
  })

  it("elimina la contraseña de una sesión antigua sin perder el login de cliente", () => {
    localStorage.setItem(CLAVE_SESION, JSON.stringify({ ...cliente, password: "anterior" }))
    expect(leerSesion()?.token).toBe(cliente.token)
    expect(JSON.parse(localStorage.getItem(CLAVE_SESION)!)).not.toHaveProperty("password")
  })

  it("descarta sesiones administrativas antiguas con identidad de cliente", () => {
    localStorage.setItem(CLAVE_SESION, JSON.stringify({ ...cliente, roles: ["ADMIN"], password: "anterior" }))
    expect(leerSesion()).toBeNull()
    expect(localStorage.getItem(CLAVE_SESION)).toBeNull()
  })

  it("ignora sesiones incompletas", () => {
    localStorage.setItem(
      CLAVE_SESION,
      JSON.stringify({ username: "ana", email: "ana@mail.cl" })
    )

    expect(leerSesion()).toBeNull()
  })

  it("renovar el token de cliente limpia roles admin huérfanos", () => {
    guardarSesion({ ...cliente, roles: ["ADMIN"], token: "admin-viejo" })

    guardarTokenCliente(cliente, "token-cliente-nuevo", 1234)

    const sesion = leerSesion()
    expect(sesion?.token).toBe("token-cliente-nuevo")
    expect(sesion?.venceEn).toBe(1234)
    expect(sesion?.roles).toEqual(["USUARIO"])
    expect(esAdmin(sesion)).toBe(false)
  })

  it("el login admin usa la identidad autenticada", () => {
    guardarSesion(cliente)

    guardarSesionAdministrativa({ usuario: { id: 4, username: "admin", nombre: "Administración", email: "admin@test.local" }, token: "token-admin", venceEn: 9999 })

    const sesion = leerSesion()
    expect(sesion?.username).toBe("admin")
    expect(sesion?.email).toBe("admin@test.local")
    expect(sesion?.token).toBe("token-admin")
    expect(sesion?.roles).toEqual(["ADMIN"])
    expect(esAdmin(sesion)).toBe(true)
  })

  it("cerrar la sesión admin elimina la sesión", () => {
    guardarSesion(cliente)
    guardarSesionAdministrativa({ usuario: { id: 4, username: "admin", nombre: "Administración", email: "admin@test.local" }, token: "token-admin", venceEn: 9999 })

    cerrarSesionAdministrativa()

    const sesion = leerSesion()
    expect(sesion).toBeNull()
  })
})

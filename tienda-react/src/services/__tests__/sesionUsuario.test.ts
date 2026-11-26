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
  password: "Demo1234!",
  token: "token-cliente",
  roles: ["USUARIO"],
}

describe("sesión única de usuario", () => {
  it("guarda y lee la sesión completa", () => {
    guardarSesion(cliente)

    expect(leerSesion()).toEqual(cliente)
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

    guardarTokenCliente(leerSesion()!, "token-cliente-nuevo", 1234)

    const sesion = leerSesion()
    expect(sesion?.token).toBe("token-cliente-nuevo")
    expect(sesion?.venceEn).toBe(1234)
    expect(sesion?.roles).toEqual(["USUARIO"])
    expect(esAdmin(sesion)).toBe(false)
  })

  it("el login admin conserva la identidad de cliente", () => {
    guardarSesion(cliente)

    guardarSesionAdministrativa({ token: "token-admin", venceEn: 9999 })

    const sesion = leerSesion()
    expect(sesion?.username).toBe("ana")
    expect(sesion?.email).toBe("ana@mail.cl")
    expect(sesion?.token).toBe("token-admin")
    expect(sesion?.roles).toEqual(["ADMIN"])
    expect(esAdmin(sesion)).toBe(true)
  })

  it("cerrar la sesión admin no borra la cuenta de cliente", () => {
    guardarSesion(cliente)
    guardarSesionAdministrativa({ token: "token-admin", venceEn: 9999 })

    cerrarSesionAdministrativa()

    const sesion = leerSesion()
    expect(sesion?.username).toBe("ana")
    expect(sesion?.token).toBeUndefined()
    expect(sesion?.roles).toEqual([])
  })
})

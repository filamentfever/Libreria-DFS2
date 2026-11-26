import { afterEach, describe, expect, it, vi } from "vitest"
import { API_URL, api, ApiError, mensajeDeError } from "@/services/api"
import { guardarSesionAdmin, leerSesionAdmin } from "@/services/sesionAdmin"
import { guardarSesion, leerSesion, type Sesion } from "@/services/sesionUsuario"

const cliente: Sesion = {
  nombre: "Ana",
  username: "ana",
  email: "ana@mail.cl",
  rut: "12.345.678-5",
  telefono: "+56912345678",
  token: "token-cliente",
  roles: ["USUARIO"],
}

function responder(cuerpo: unknown, status = 200): Response {
  return new Response(JSON.stringify(cuerpo), {
    status,
    headers: { "Content-Type": "application/json" },
  })
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe("cliente HTTP", () => {
  it("envía un único Authorization con el token de la sesión", async () => {
    guardarSesion(cliente)
    const fetchMock = vi.fn().mockResolvedValue(responder({ ok: true }))
    vi.stubGlobal("fetch", fetchMock)

    await expect(api.get("/api/productos")).resolves.toEqual({ ok: true })

    expect(fetchMock).toHaveBeenCalledOnce()
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    expect(url).toBe(`${API_URL}/api/productos`)
    const headers = init.headers as Record<string, string>
    expect(headers.Authorization).toBe("Bearer token-cliente")
    expect(Object.keys(headers).filter((k) => k.toLowerCase() === "authorization")).toHaveLength(1)
  })

  it("también usa el token admin en rutas de cliente", async () => {
    guardarSesion(cliente)
    guardarSesionAdmin({ usuario: { id: 4, username: "admin", nombre: "Administración", email: "admin@test.local" }, token: "token-admin", venceEn: Math.floor(Date.now() / 1000) + 60 })
    const fetchMock = vi.fn().mockResolvedValue(responder({ ok: true }))
    vi.stubGlobal("fetch", fetchMock)

    await api.get("/api/usuarios/42")

    const [, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    expect((init.headers as Record<string, string>).Authorization).toBe("Bearer token-admin")
  })

  it("un 401 con sesión admin limpia solo la sesión administrativa", async () => {
    guardarSesion(cliente)
    guardarSesionAdmin({ usuario: { id: 4, username: "admin", nombre: "Administración", email: "admin@test.local" }, token: "token-admin", venceEn: Math.floor(Date.now() / 1000) + 60 })
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(responder({ mensaje: "Sesión expirada" }, 401)))

    await expect(api.get("/api/admin/productos")).rejects.toMatchObject({
      status: 401,
      message: "Sesión expirada",
    })

    expect(leerSesionAdmin()).toBeNull()
    expect(leerSesion()).toBeNull()
  })

  it("mensajeDeError muestra los errores por campo", () => {
    const error = new ApiError(400, "Datos inválidos", {
      email: "Correo inválido",
      password: "Muy corta",
    })

    expect(mensajeDeError(error)).toBe("Correo inválido Muy corta")
  })
})

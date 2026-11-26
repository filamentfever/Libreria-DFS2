// ============================================================
// MSCI-USUARIOS · cuenta, sesión y direcciones de despacho
// API Gateway: /api/usuarios/**
// ============================================================

import { api, ApiError } from "@/services/api"
import {
  generarRut,
  guardarTokenCliente,
  leerSesion,
  type Sesion,
} from "@/services/sesionUsuario"

export {
  CLAVE_SESION,
  CLAVE_SESION_MANUAL,
  cerrarSesion,
  cerrarSesionManual,
  esSesionManual,
  guardarSesion,
  guardarSesionManual,
  leerSesion,
} from "@/services/sesionUsuario"
export type { Sesion } from "@/services/sesionUsuario"

export interface Direccion {
  id: number
  alias: string
  direccion: string
  comuna: string
  predeterminada: boolean
}

export interface Usuario {
  id: number
  username: string
  nombre: string
  rut: string
  email: string
  telefono: string | null
  debeCambiarPassword?: boolean
  direcciones?: Direccion[]
}

export interface RegistroPayload {
  nombre: string
  username: string
  rut: string
  email: string
  telefono: string
  password: string
  passwordConfirmacion: string
}

export interface ActualizarUsuarioPayload {
  nombre: string
  email: string
  telefono: string
}

export interface DireccionPayload {
  alias: string
  direccion: string
  comuna: string
  predeterminada: boolean
}

/** Respuesta del login/registro: la cuenta más el JWT de la sesión. */
export interface LoginResponse {
  token: string
  tipo: string
  expiraEn: number
  usuario: Usuario
}

const SESION_DEMO: Sesion = {
  nombre: "Cliente Demo",
  username: "demo",
  email: "demo@libreria.cl",
  rut: "11111111-1",
  telefono: "+56911111111",
  password: "Demo1234!",
}

function crearSesionUnica(): Sesion {
  const sufijo = `${Date.now().toString(36)}${Math.random().toString(36).slice(2, 6)}`
  return {
    nombre: "Cliente Invitado",
    username: `invitado_${sufijo}`,
    email: `invitado_${sufijo}@libreria.cl`,
    rut: generarRut(),
    telefono: "+56911111111",
    password: "Demo1234!",
  }
}

export const usuariosService = {
  registrar: (payload: RegistroPayload): Promise<LoginResponse> =>
    api.post<LoginResponse>("/api/usuarios/registro", payload),

  login: (email: string, password: string): Promise<LoginResponse> =>
    api.post<LoginResponse>("/api/usuarios/login", { email, password }),

  recuperar: (email: string): Promise<{ mensaje: string }> =>
    api.post<{ mensaje: string }>("/api/usuarios/recuperar", { email }),

  obtener: (id: number): Promise<Usuario> => api.get<Usuario>(`/api/usuarios/${id}`),

  buscarPorNombre: (nombre: string): Promise<Usuario> =>
    api.get<Usuario>(`/api/usuarios/nombre/${encodeURIComponent(nombre)}`),

  total: (): Promise<{ total: number }> => api.get<{ total: number }>("/api/usuarios/total"),

  actualizar: (id: number, payload: ActualizarUsuarioPayload): Promise<Usuario> =>
    api.put<Usuario>(`/api/usuarios/${id}`, payload),

  listarDirecciones: (id: number): Promise<Direccion[]> =>
    api.get<Direccion[]>(`/api/usuarios/${id}/direcciones`),

  agregarDireccion: (id: number, payload: DireccionPayload): Promise<Direccion[]> =>
    api.post<Direccion[]>(`/api/usuarios/${id}/direcciones`, payload),

  editarDireccion: (
    id: number,
    direccionId: number,
    payload: DireccionPayload
  ): Promise<Direccion[]> =>
    api.put<Direccion[]>(`/api/usuarios/${id}/direcciones/${direccionId}`, payload),

  marcarPredeterminada: (id: number, direccionId: number): Promise<Direccion[]> =>
    api.put<Direccion[]>(`/api/usuarios/${id}/direcciones/${direccionId}/predeterminada`),

  eliminarDireccion: (id: number, direccionId: number): Promise<Direccion[]> =>
    api.delete<Direccion[]>(`/api/usuarios/${id}/direcciones/${direccionId}`),
}

async function registrar(sesion: Sesion): Promise<LoginResponse> {
  return usuariosService.registrar({
    nombre: sesion.nombre,
    username: sesion.username,
    rut: sesion.rut,
    email: sesion.email,
    telefono: sesion.telefono,
    password: sesion.password,
    passwordConfirmacion: sesion.password,
  })
}

/**
 * Devuelve el usuario con el que opera el carrito y deja su JWT guardado.
 * 1. Si ya hay una sesión guardada, la reutiliza (y renueva el token si falta).
 * 2. Si no, intenta la cuenta demo; si el username ya existe la recupera.
 * 3. Si el correo/RUT de la demo está ocupado por otra cuenta, crea una cuenta única.
 */
export async function obtenerOCrearUsuario(): Promise<Usuario> {
  const guardada = leerSesion()
  const sesion = guardada ?? SESION_DEMO

  try {
    const usuario = await usuariosService.buscarPorNombre(sesion.username)
    if (guardada?.token) return usuario

    // Sesión antigua o demo: pide un token nuevo con las credenciales guardadas.
    try {
      const respuesta = await usuariosService.login(sesion.email, sesion.password)
      guardarTokenCliente(sesion, respuesta.token, respuesta.expiraEn)
      return respuesta.usuario
    } catch {
      return usuario
    }
  } catch (error) {
    if (!(error instanceof ApiError) || error.status !== 404) throw error
  }

  try {
    const respuesta = await registrar(sesion)
    guardarTokenCliente(sesion, respuesta.token, respuesta.expiraEn)
    return respuesta.usuario
  } catch (error) {
    if (!(error instanceof ApiError)) throw error

    try {
      const respuesta = await usuariosService.login(sesion.email, sesion.password)
      guardarTokenCliente(sesion, respuesta.token, respuesta.expiraEn)
      return respuesta.usuario
    } catch {
      const nueva = crearSesionUnica()
      const respuesta = await registrar(nueva)
      guardarTokenCliente(nueva, respuesta.token, respuesta.expiraEn)
      return respuesta.usuario
    }
  }
}

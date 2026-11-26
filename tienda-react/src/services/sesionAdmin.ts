// Compatibilidad con el panel: el JWT admin ya no vive en sessionStorage,
// sino en la sesión única de sesionUsuario.ts. Ambas sesiones comparten filtro en el backend.

import {
  type AccesoAdmin,
  cerrarSesionAdministrativa,
  esAdmin,
  guardarSesionAdministrativa,
  leerSesion,
} from "./sesionUsuario"

export const cambioSesionAdmin = "libreria:sesion-admin"

export type SesionAdmin = AccesoAdmin

export function leerSesionAdmin(): Pick<SesionAdmin, "token" | "venceEn"> | null {
  const sesion = leerSesion()
  if (!esAdmin(sesion) || !sesion?.token) return null
  const venceEn = sesion.venceEn ?? 0
  return venceEn * 1000 > Date.now() ? { token: sesion.token, venceEn } : null
}

export function guardarSesionAdmin(sesion: SesionAdmin | null): void {
  if (sesion) guardarSesionAdministrativa(sesion)
  else cerrarSesionAdministrativa()
  window.dispatchEvent(new Event(cambioSesionAdmin))
}

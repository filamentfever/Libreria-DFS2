const clave = "libreria.admin"
export const cambioSesionAdmin = "libreria:sesion-admin"

export interface SesionAdmin {
  token: string
  venceEn: number
}

export function leerSesionAdmin(): SesionAdmin | null {
  try {
    const sesion = JSON.parse(sessionStorage.getItem(clave) ?? "null") as SesionAdmin | null
    return sesion && typeof sesion.token === "string" && sesion.venceEn * 1000 > Date.now()
      ? sesion
      : null
  } catch {
    return null
  }
}

export function guardarSesionAdmin(sesion: SesionAdmin | null): void {
  if (sesion) sessionStorage.setItem(clave, JSON.stringify(sesion))
  else sessionStorage.removeItem(clave)
  window.dispatchEvent(new Event(cambioSesionAdmin))
}

export function rutaAdmin(ruta: string, metodo: string): boolean {
  const path = ruta.split("?")[0]
  return path.startsWith("/api/admin/") && (path !== "/api/admin/acceso" || metodo !== "POST")
    || path === "/api/productos/admin" || path === "/api/productos/criticos"
    || path.startsWith("/api/productos") && metodo !== "GET"
    || path === "/api/pedidos" && metodo === "GET"
    || /^\/api\/pedidos\/[^/]+\/estado$/.test(path) && metodo === "PATCH"
}

// Sesión del cliente y su JWT. Se guarda en localStorage para que el carrito,
// el perfil y las direcciones funcionen entre recargas.

export interface Sesion {
  nombre: string
  username: string
  email: string
  rut: string
  telefono: string
  password: string
  /** JWT emitido por codigoms_usuarios (se envía como Bearer). */
  token?: string
}

export const CLAVE_SESION = "libreria.sesion"
export const CLAVE_SESION_MANUAL = "libreria.sesion.manual"

/** Dígito verificador chileno (módulo 11). */
export function calcularDv(cuerpo: string): string {
  let suma = 0
  let multiplo = 2
  for (let i = cuerpo.length - 1; i >= 0; i--) {
    suma += Number(cuerpo[i]) * multiplo
    multiplo = multiplo === 7 ? 2 : multiplo + 1
  }
  const resto = 11 - (suma % 11)
  if (resto === 11) return "0"
  if (resto === 10) return "K"
  return String(resto)
}

export function generarRut(): string {
  let cuerpo = String(Math.floor(Math.random() * 9) + 1)
  for (let i = 0; i < 7; i++) {
    cuerpo += String(Math.floor(Math.random() * 10))
  }
  return `${cuerpo}-${calcularDv(cuerpo)}`
}

export function leerSesion(): Sesion | null {
  try {
    const texto = localStorage.getItem(CLAVE_SESION)
    if (!texto) return null
    const sesion = JSON.parse(texto) as Partial<Sesion>
    if (!sesion.username || !sesion.email || !sesion.password) return null
    return {
      nombre: sesion.nombre ?? "Cliente",
      username: sesion.username,
      email: sesion.email,
      rut: sesion.rut ?? generarRut(),
      telefono: sesion.telefono ?? "+56911111111",
      password: sesion.password,
      token: typeof sesion.token === "string" ? sesion.token : undefined,
    }
  } catch {
    return null
  }
}

export function guardarSesion(sesion: Sesion): void {
  localStorage.setItem(CLAVE_SESION, JSON.stringify(sesion))
}

/** Elimina la sesión local; en el siguiente uso se creará/recuperará la demo. */
export function cerrarSesion(): void {
  localStorage.removeItem(CLAVE_SESION)
}

/** Marca la sesión como iniciada manualmente desde el panel lateral. */
export function guardarSesionManual(sesion: Sesion): void {
  guardarSesion(sesion)
  localStorage.setItem(CLAVE_SESION_MANUAL, "1")
}

export function esSesionManual(): boolean {
  return localStorage.getItem(CLAVE_SESION_MANUAL) === "1"
}

/** Cierra la sesión manual y deja que la app recupere su sesión de invitado. */
export function cerrarSesionManual(): void {
  cerrarSesion()
  localStorage.removeItem(CLAVE_SESION_MANUAL)
}

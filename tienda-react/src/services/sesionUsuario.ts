// Sesión única del navegador: identidad de cliente + token JWT vigente.
// El token puede ser de cliente (APP_JWT_SECRET) o administrativo (APP_ADMIN_SECRET):
// ambos los valida el mismo filtro, por lo que se guarda en un solo lugar.

export interface Sesion {
  nombre: string
  username: string
  email: string
  rut: string
  telefono: string
  password: string
  /** JWT emitido por usuarios o por el panel admin (se envía como Bearer). */
  token?: string
  venceEn?: number
  roles?: string[]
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
      venceEn: typeof sesion.venceEn === "number" ? sesion.venceEn : undefined,
      roles: Array.isArray(sesion.roles) ? sesion.roles : [],
    }
  } catch {
    return null
  }
}

export function guardarSesion(sesion: Sesion): void {
  localStorage.setItem(CLAVE_SESION, JSON.stringify(sesion))
}

/**
 * Actualiza el JWT de cliente sin dejar roles administrativos huérfanos.
 * La sesión puede venir de un login admin, en cuyo caso conservamos la identidad
 * de cliente pero el token pasa a ser exclusivamente de cliente.
 */
export function guardarTokenCliente(sesion: Sesion, token: string, venceEn?: number): void {
  guardarSesion({
    ...sesion,
    token,
    venceEn: venceEn ?? sesion.venceEn,
    roles: ["USUARIO"],
  })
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

export function esAdmin(sesion: Sesion | null): boolean {
  return Boolean(sesion?.roles?.includes("ADMIN"))
}

/** Guarda el JWT administrativo en la sesión única, conservando la identidad de cliente. */
export function guardarSesionAdministrativa(admin: { token: string; venceEn: number }): void {
  const actual = leerSesion()
  const sufijo = `${Date.now().toString(36)}${Math.random().toString(36).slice(2, 6)}`
  guardarSesion({
    nombre: actual?.nombre ?? "Cliente Invitado",
    username: actual?.username ?? `admin_${sufijo}`,
    email: actual?.email ?? `admin_${sufijo}@libreria.cl`,
    rut: actual?.rut ?? generarRut(),
    telefono: actual?.telefono ?? "+56911111111",
    password: actual?.password ?? "Demo1234!",
    token: admin.token,
    venceEn: admin.venceEn,
    roles: ["ADMIN"],
  })
}

/** Quita solo el JWT administrativo; la cuenta de cliente sigue disponible. */
export function cerrarSesionAdministrativa(): void {
  const actual = leerSesion()
  if (!actual) return
  localStorage.setItem(CLAVE_SESION, JSON.stringify({
    ...actual,
    token: undefined,
    venceEn: undefined,
    roles: [],
  }))
}

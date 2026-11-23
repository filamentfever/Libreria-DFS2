import { useEffect, useState, type FormEvent } from "react"
import { Link, Outlet } from "react-router"
import { SiteFooter } from "@/client/components/SiteFooter"
import { SiteHeader } from "@/client/components/SiteHeader"
import { api, mensajeDeError } from "@/services/api"
import {
  cambioSesionAdmin, guardarSesionAdmin, leerSesionAdmin, type SesionAdmin,
} from "@/services/sesionAdmin"

export const AdminLayout = () => {
  const [sesion, setSesion] = useState(leerSesionAdmin)
  const [verificada, setVerificada] = useState<string | null>(null)
  const [correo, setCorreo] = useState("")
  const [password, setPassword] = useState("")
  const [error, setError] = useState("")
  const [ocupado, setOcupado] = useState(false)

  useEffect(() => {
    const actualizar = () => setSesion(leerSesionAdmin())
    window.addEventListener(cambioSesionAdmin, actualizar)
    return () => window.removeEventListener(cambioSesionAdmin, actualizar)
  }, [])

  useEffect(() => {
    if (!sesion) return
    let vigente = true
    const expirar = window.setTimeout(() => guardarSesionAdmin(null),
      Math.max(0, sesion.venceEn * 1000 - Date.now()))
    if (verificada !== sesion.token) {
      api.get<void>("/api/admin/acceso")
        .then(() => { if (vigente) setVerificada(sesion.token) })
        .catch((ex) => {
          if (!vigente) return
          guardarSesionAdmin(null)
          setError(mensajeDeError(ex))
        })
    }
    return () => { vigente = false; window.clearTimeout(expirar) }
  }, [sesion, verificada])

  const ingresar = async (evento: FormEvent) => {
    evento.preventDefault()
    if (ocupado) return
    setError("")
    setOcupado(true)
    try {
      const acceso = await api.post<SesionAdmin>("/api/admin/acceso", { email: correo.trim(), password })
      guardarSesionAdmin(acceso)
      setVerificada(acceso.token)
      setPassword("")
    } catch (ex) {
      setError(mensajeDeError(ex))
    } finally {
      setOcupado(false)
    }
  }

  return (
    <>
      <SiteHeader />
      <main>
        {sesion && verificada === sesion.token ? (
          <>
            <div className="container acceso-admin-acciones">
              <button type="button" className="btn btn-secondary" onClick={() => {
                setVerificada(null)
                guardarSesionAdmin(null)
              }}>Cerrar sesión administrativa</button>
            </div>
            <Outlet />
          </>
        ) : sesion ? (
          <p className="container acceso-admin-acciones" role="status">Comprobando sesión…</p>
        ) : (
          <section className="container acceso-admin">
            <form className="admin-card" onSubmit={ingresar}>
              <h1 className="section-title">Acceso administrativo</h1>
              {error && <p className="alerta alerta-error" role="alert">{error}</p>}
              <div className="form-field">
                <label htmlFor="correo-admin">Correo</label>
                <input id="correo-admin" type="email" autoComplete="username" required
                  value={correo} onChange={(e) => setCorreo(e.target.value)} />
              </div>
              <div className="form-field">
                <label htmlFor="clave-admin">Contraseña</label>
                <input id="clave-admin" type="password" autoComplete="current-password" required
                  value={password} onChange={(e) => setPassword(e.target.value)} />
              </div>
              <div className="acceso-admin-botones">
                <button type="submit" className="btn btn-primary" disabled={ocupado}>
                  {ocupado ? "Ingresando…" : "Ingresar"}
                </button>
                <Link to="/">Volver a la tienda</Link>
              </div>
            </form>
          </section>
        )}
      </main>
      <SiteFooter />
    </>
  )
}

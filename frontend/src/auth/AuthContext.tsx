import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api, configurarExpiracion, guardarToken, tokenGuardado } from '../api/cliente'
import type { RespuestaSesion, Rol, Usuario } from '../api/tipos'

interface Sesion {
  usuario: Usuario | null
  cargando: boolean
  ingresar: (email: string, password: string, recordarme: boolean) => Promise<Usuario>
  registrar: (datos: Record<string, unknown>) => Promise<Usuario>
  salir: (motivo?: string) => void
  actualizarUsuario: (u: Usuario) => void
  tieneRol: (...roles: Rol[]) => boolean
  mensajeSalida: string | null
  /** {@code true} si el usuario cerró la sesión a propósito (no por vencimiento): las páginas protegidas llevan al inicio. */
  salioVoluntariamente: boolean
}

const Contexto = createContext<Sesion | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [usuario, setUsuario] = useState<Usuario | null>(null)
  const [cargando, setCargando] = useState(true)
  const [mensajeSalida, setMensajeSalida] = useState<string | null>(null)
  const [salioVoluntariamente, setSalioVoluntariamente] = useState(false)

  const salir = useCallback((motivo?: string) => {
    // Historia #4, criterio 5: al cerrar sesión a mano se invalida el token también en el servidor
    const token = tokenGuardado()
    if (!motivo && token) {
      fetch('/api/auth/salir', { method: 'POST', headers: { Authorization: `Bearer ${token}` }, keepalive: true }).catch(() => {})
    }
    guardarToken(null)
    setUsuario(null)
    setMensajeSalida(motivo ?? null)
    setSalioVoluntariamente(!motivo)
  }, [])

  useEffect(() => {
    configurarExpiracion(() => salir('Tu sesión expiró. Ingresá nuevamente.'))
    if (!tokenGuardado()) {
      setCargando(false)
      return
    }
    api
      .get<Usuario>('/auth/yo')
      .then(setUsuario)
      .catch(() => guardarToken(null))
      .finally(() => setCargando(false))
  }, [salir])

  const iniciar = (r: RespuestaSesion) => {
    guardarToken(r.token)
    setUsuario(r.usuario)
    setMensajeSalida(null)
    setSalioVoluntariamente(false)
    return r.usuario
  }

  const valor = useMemo<Sesion>(
    () => ({
      usuario,
      cargando,
      mensajeSalida,
      salioVoluntariamente,
      ingresar: async (email, password, recordarme) =>
        iniciar(await api.post<RespuestaSesion>('/auth/login', { email, password, recordarme })),
      registrar: async (datos) => iniciar(await api.post<RespuestaSesion>('/auth/registro', datos)),
      salir,
      actualizarUsuario: setUsuario,
      tieneRol: (...roles) => !!usuario && roles.includes(usuario.rol),
    }),
    [usuario, cargando, mensajeSalida, salioVoluntariamente, salir],
  )

  return <Contexto.Provider value={valor}>{children}</Contexto.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const c = useContext(Contexto)
  if (!c) throw new Error('useAuth debe usarse dentro de AuthProvider')
  return c
}

/** Página inicial de cada rol (historia #3). */
// eslint-disable-next-line react-refresh/only-export-components
export function inicioDeRol(rol: Rol) {
  if (rol === 'ASESOR') return '/asesor/empresas'
  if (rol === 'ADMIN_SISTEMA') return '/admin/empresas'
  return '/app/panel'
}

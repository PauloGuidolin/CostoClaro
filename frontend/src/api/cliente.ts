import type { ErrorApi } from './tipos'

const CLAVE_TOKEN = 'costoclaro.token'

export const tokenGuardado = () => localStorage.getItem(CLAVE_TOKEN)
export const guardarToken = (t: string | null) =>
  t ? localStorage.setItem(CLAVE_TOKEN, t) : localStorage.removeItem(CLAVE_TOKEN)

/** Error lanzado por la API, con el mensaje y los errores por campo que devuelve el backend. */
export class ApiError extends Error {
  estado: number
  campos: Record<string, string>
  constructor(e: ErrorApi) {
    super(e.mensaje)
    this.estado = e.estado
    this.campos = e.campos ?? {}
  }
}

let alExpirarSesion: () => void = () => {}
export const configurarExpiracion = (fn: () => void) => {
  alExpirarSesion = fn
}

async function pedir<T>(metodo: string, url: string, cuerpo?: unknown): Promise<T> {
  const token = tokenGuardado()
  let res: Response
  try {
    res = await fetch(`/api${url}`, {
      method: metodo,
      headers: {
        ...(cuerpo !== undefined ? { 'Content-Type': 'application/json' } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: cuerpo !== undefined ? JSON.stringify(cuerpo) : undefined,
    })
  } catch {
    throw new ApiError({ estado: 0, mensaje: 'No se pudo conectar con el servidor. ¿Está iniciado el backend?' })
  }
  if (res.status === 401 && token) alExpirarSesion()
  if (res.status === 204) return undefined as T
  const datos = await res.json().catch(() => null)
  if (!res.ok) {
    throw new ApiError(datos ?? { estado: res.status, mensaje: 'Ocurrió un error inesperado' })
  }
  return datos as T
}

export const api = {
  get: <T>(url: string) => pedir<T>('GET', url),
  post: <T>(url: string, cuerpo?: unknown) => pedir<T>('POST', url, cuerpo ?? {}),
  put: <T>(url: string, cuerpo?: unknown) => pedir<T>('PUT', url, cuerpo ?? {}),
  patch: <T>(url: string, cuerpo?: unknown) => pedir<T>('PATCH', url, cuerpo ?? {}),
  delete: <T = void>(url: string) => pedir<T>('DELETE', url),
  descargar,
  subir,
  imagen,
}

/** Envía un archivo (multipart) con PUT, por ejemplo el logo de la empresa. */
async function subir<T>(url: string, campo: string, archivo: File): Promise<T> {
  const token = tokenGuardado()
  const datos = new FormData()
  datos.append(campo, archivo)
  let res: Response
  try {
    res = await fetch(`/api${url}`, { method: 'PUT', headers: token ? { Authorization: `Bearer ${token}` } : {}, body: datos })
  } catch {
    throw new ApiError({ estado: 0, mensaje: 'No se pudo conectar con el servidor. ¿Está iniciado el backend?' })
  }
  if (res.status === 401 && token) alExpirarSesion()
  const json = await res.json().catch(() => null)
  if (!res.ok) throw new ApiError(json ?? { estado: res.status, mensaje: 'No se pudo subir el archivo' })
  return json as T
}

/** Trae una imagen protegida y devuelve una URL local para usar en <img>, o null si no hay imagen (204). */
async function imagen(url: string): Promise<string | null> {
  const token = tokenGuardado()
  const res = await fetch(`/api${url}`, { headers: token ? { Authorization: `Bearer ${token}` } : {} })
  if (res.status === 204 || !res.ok) return null
  return URL.createObjectURL(await res.blob())
}

/** Descarga un archivo (por ejemplo, un Excel) que devuelve la API y lo guarda con el nombre indicado. */
async function descargar(url: string, archivo: string, cuerpo?: unknown): Promise<void> {
  const token = tokenGuardado()
  let res: Response
  try {
    res = await fetch(`/api${url}`, {
      method: cuerpo !== undefined ? 'POST' : 'GET',
      headers: {
        ...(cuerpo !== undefined ? { 'Content-Type': 'application/json' } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: cuerpo !== undefined ? JSON.stringify(cuerpo) : undefined,
    })
  } catch {
    throw new ApiError({ estado: 0, mensaje: 'No se pudo conectar con el servidor. ¿Está iniciado el backend?' })
  }
  if (res.status === 401 && token) alExpirarSesion()
  if (!res.ok) {
    const datos = await res.json().catch(() => null)
    throw new ApiError(datos ?? { estado: res.status, mensaje: 'No se pudo descargar el archivo' })
  }
  const enlace = document.createElement('a')
  enlace.href = URL.createObjectURL(await res.blob())
  enlace.download = archivo
  enlace.click()
  URL.revokeObjectURL(enlace.href)
}

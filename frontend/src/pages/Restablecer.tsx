import { Alert, Box, Button, CircularProgress, Link, Stack, TextField, Typography } from '@mui/material'
import { useEffect, useState, type FormEvent } from 'react'
import { Link as RouterLink, useNavigate, useSearchParams } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import PantallaAuth from '../components/PantallaAuth'

interface DatosEnlace { tipo: 'RECUPERACION' | 'INVITACION'; nombre: string; email: string }

const REQUISITOS = 'Mínimo 8 caracteres, con al menos una letra y un número.'
const cumple = (p: string) => p.length >= 8 && /[A-Za-z]/.test(p) && /\d/.test(p)

/**
 * Historia #3, criterio 7: crear una contraseña nueva desde el enlace del email. La misma página sirve para la
 * invitación de un usuario o asesor nuevo (historias #7 y #33).
 */
export default function Restablecer() {
  const [params] = useSearchParams()
  const token = params.get('token') ?? ''
  const navegar = useNavigate()
  const [datos, setDatos] = useState<DatosEnlace | null>(null)
  const [invalido, setInvalido] = useState<string | null>(null)
  const [password, setPassword] = useState('')
  const [confirmacion, setConfirmacion] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  useEffect(() => {
    if (!token) { setInvalido('El enlace no es válido.'); return }
    api.post<DatosEnlace>('/auth/enlace', { token }).then(setDatos).catch((e: ApiError) => setInvalido(e.message))
  }, [token])

  const enviar = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    if (!cumple(password)) { setError(REQUISITOS); return }
    if (password !== confirmacion) { setError('Las contraseñas no coinciden'); return }
    setEnviando(true)
    try {
      const r = await api.post<{ mensaje: string }>('/auth/restablecer', { token, password })
      navegar('/ingresar', { replace: true, state: { aviso: r.mensaje } })
    } catch (err) {
      setError(err instanceof ApiError ? (err.campos.password ?? err.message) : 'No se pudo guardar la contraseña')
    } finally {
      setEnviando(false)
    }
  }

  if (invalido) {
    return (
      <PantallaAuth>
        <Typography variant="h5" align="center" sx={{ mb: 2 }}>Enlace no válido</Typography>
        <Stack spacing={2}>
          <Alert severity="warning">{invalido}</Alert>
          <Button component={RouterLink} to="/recuperar" variant="contained">Pedir un enlace nuevo</Button>
          <Typography variant="body2" align="center"><Link component={RouterLink} to="/ingresar">Volver a ingresar</Link></Typography>
        </Stack>
      </PantallaAuth>
    )
  }
  if (!datos) return <PantallaAuth><Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}><CircularProgress /></Box></PantallaAuth>

  const invitacion = datos.tipo === 'INVITACION'
  const repetidaMal = confirmacion !== '' && confirmacion !== password
  return (
    <PantallaAuth>
      <Typography variant="h5" align="center" sx={{ mb: 1 }}>{invitacion ? 'Creá tu contraseña' : 'Contraseña nueva'}</Typography>
      <Typography variant="body2" color="text.secondary" align="center" sx={{ mb: 2 }}>
        {invitacion ? `¡Hola, ${datos.nombre}! Elegí la contraseña para ingresar con ${datos.email}.` : `Elegí una contraseña nueva para ${datos.email}.`}
      </Typography>
      <Box component="form" onSubmit={enviar}>
        <Stack spacing={2}>
          <TextField label="Contraseña nueva" type="password" value={password} onChange={(e) => setPassword(e.target.value)}
            required autoFocus autoComplete="new-password" helperText={REQUISITOS}
            error={password !== '' && !cumple(password)} />
          <TextField label="Repetí la contraseña" type="password" value={confirmacion} onChange={(e) => setConfirmacion(e.target.value)}
            required autoComplete="new-password" error={repetidaMal} helperText={repetidaMal ? 'Las contraseñas no coinciden' : ' '} />
          {error && <Alert severity="error">{error}</Alert>}
          <Button type="submit" variant="contained" size="large" disabled={enviando}>
            {enviando ? 'Guardando…' : 'Guardar contraseña'}
          </Button>
        </Stack>
      </Box>
    </PantallaAuth>
  )
}

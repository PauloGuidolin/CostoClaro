import { Alert, Box, Button, Link, Stack, TextField, Typography } from '@mui/material'
import { useState, type FormEvent } from 'react'
import { Link as RouterLink } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import PantallaAuth from '../components/PantallaAuth'

/** Historia #3, criterio 6: pedir un enlace para crear una contraseña nueva. */
export default function Recuperar() {
  const [email, setEmail] = useState('')
  const [mensaje, setMensaje] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  const enviar = async (e: FormEvent) => {
    e.preventDefault()
    setError(null); setEnviando(true)
    try {
      const r = await api.post<{ mensaje: string }>('/auth/recuperar', { email })
      setMensaje(r.mensaje)
    } catch (err) {
      setError(err instanceof ApiError ? (err.campos.email ?? err.message) : 'No se pudo enviar el pedido')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <PantallaAuth>
      <Typography variant="h5" align="center" sx={{ mb: 1 }}>¿Olvidaste tu contraseña?</Typography>
      {mensaje ? (
        <Stack spacing={2}>
          <Alert severity="success">{mensaje}</Alert>
          <Typography variant="body2" color="text.secondary">
            Revisá también la carpeta de correo no deseado. Si no te llega, podés volver a pedirlo en un minuto.
          </Typography>
          <Button component={RouterLink} to="/ingresar" variant="contained">Volver a ingresar</Button>
        </Stack>
      ) : (
        <Box component="form" onSubmit={enviar}>
          <Stack spacing={2}>
            <Typography variant="body2" color="text.secondary" align="center">
              Escribí el email con el que ingresás y te mandamos un enlace para crear una contraseña nueva.
            </Typography>
            <TextField label="Email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} required autoFocus />
            {error && <Alert severity="error">{error}</Alert>}
            <Button type="submit" variant="contained" size="large" disabled={enviando}>
              {enviando ? 'Enviando…' : 'Enviar enlace'}
            </Button>
            <Typography variant="body2" align="center">
              <Link component={RouterLink} to="/ingresar">Volver a ingresar</Link>
            </Typography>
          </Stack>
        </Box>
      )}
    </PantallaAuth>
  )
}

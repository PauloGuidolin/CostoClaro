import { Alert, Box, Button, Checkbox, FormControlLabel, Link, Stack, TextField, Typography } from '@mui/material'
import { useState, type FormEvent } from 'react'
import { Link as RouterLink, useLocation, useNavigate } from 'react-router-dom'
import { ApiError } from '../api/cliente'
import { inicioDeRol, useAuth } from '../auth/AuthContext'
import PantallaAuth from '../components/PantallaAuth'

/** Historia #3: inicio de sesión. */
export default function Ingresar() {
  const { ingresar, mensajeSalida } = useAuth()
  const navegar = useNavigate()
  const ubicacion = useLocation()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [recordarme, setRecordarme] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)
  // Aviso que deja la página de contraseña nueva al volver al inicio de sesión
  const aviso = (ubicacion.state as { aviso?: string } | null)?.aviso

  const enviar = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    setEnviando(true)
    try {
      const u = await ingresar(email, password, recordarme)
      const desde = (ubicacion.state as { desde?: string } | null)?.desde
      // Solo se vuelve a la página anterior si pertenece al área del rol que ingresó
      // (ej.: si otro usuario cerró sesión en /app/envases y entra el admin del sistema, va a su inicio).
      const inicio = inicioDeRol(u.rol)
      const area = inicio.split('/')[1] // "app", "asesor" o "admin"
      const permitida = desde && (desde.startsWith(`/${area}/`) || desde === '/perfil')
      navegar(permitida ? desde : inicio, { replace: true })
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'No se pudo iniciar sesión')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <PantallaAuth>
      <Typography variant="h5" align="center" sx={{ mb: 2 }}>Ingresá a tu cuenta</Typography>
      {aviso && !error && <Alert severity="success" sx={{ mb: 2 }}>{aviso}</Alert>}
      {mensajeSalida && !aviso && !error && <Alert severity="info" sx={{ mb: 2 }}>{mensajeSalida}</Alert>}
      <Box component="form" onSubmit={enviar}>
        <Stack spacing={2}>
          <TextField label="Email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} required autoFocus />
          <TextField label="Contraseña" type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
          <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <FormControlLabel control={<Checkbox checked={recordarme} onChange={(e) => setRecordarme(e.target.checked)} size="small" />} label="Recordarme" />
            <Link component={RouterLink} to="/recuperar" variant="body2">¿Olvidaste tu contraseña?</Link>
          </Box>
          {error && <Alert severity="error">{error}</Alert>}
          <Button type="submit" variant="contained" size="large" disabled={enviando}>
            {enviando ? 'Ingresando…' : 'Ingresar'}
          </Button>
          <Typography variant="body2" align="center" color="text.secondary">
            ¿Tu empresa no está registrada? <Link component={RouterLink} to="/registro">Registrala acá</Link>
          </Typography>
        </Stack>
      </Box>
    </PantallaAuth>
  )
}

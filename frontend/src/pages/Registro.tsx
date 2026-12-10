import { Alert, Box, Button, Checkbox, Divider, FormControlLabel, Link, MenuItem, TextField, Typography } from '@mui/material'
import { useEffect, useState, type FormEvent } from 'react'
import { Link as RouterLink, useNavigate } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import { useAuth } from '../auth/AuthContext'
import PantallaAuth from '../components/PantallaAuth'

const VACIO = { razonSocial: '', cuit: '', rubro: '', localidad: '', nombre: '', telefono: '', email: '', password: '' }
type Campo = keyof typeof VACIO

/** Mismo algoritmo que el backend (ValidadorCuit), para avisar antes de enviar. */
function cuitValido(cuit: string) {
  const c = cuit.replace(/\D/g, '')
  if (c.length !== 11) return false
  const pesos = [5, 4, 3, 2, 7, 6, 5, 4, 3, 2]
  const suma = pesos.reduce((s, p, i) => s + p * Number(c[i]), 0)
  const r = 11 - (suma % 11)
  const dv = r === 11 ? 0 : r
  return dv !== 10 && dv === Number(c[10])
}

/** Historia #2: registro de empresa. */
export default function Registro() {
  const { registrar } = useAuth()
  const navegar = useNavigate()
  const [datos, setDatos] = useState(VACIO)
  const [terminos, setTerminos] = useState(false)
  const [rubros, setRubros] = useState<string[]>([])
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [error, setError] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  useEffect(() => {
    api.get<string[]>('/rubros').then(setRubros).catch(() => setRubros([]))
  }, [])

  const cambiar = (c: Campo) => (e: React.ChangeEvent<HTMLInputElement>) => {
    setDatos({ ...datos, [c]: e.target.value })
    setErrores({ ...errores, [c]: '' })
  }

  const validar = () => {
    const e: Record<string, string> = {}
    ;(['razonSocial', 'cuit', 'rubro', 'localidad', 'nombre', 'email', 'password'] as Campo[]).forEach((c) => {
      if (!datos[c].trim()) e[c] = 'Este campo es obligatorio'
    })
    if (datos.cuit && !cuitValido(datos.cuit)) e.cuit = 'El CUIT ingresado no es válido'
    if (datos.password && !/^(?=.*[A-Za-z])(?=.*\d).{8,}$/.test(datos.password))
      e.password = 'Mínimo 8 caracteres, con al menos una letra y un número'
    if (!terminos) e.aceptaTerminos = 'Tenés que aceptar los términos y condiciones'
    setErrores(e)
    return Object.keys(e).length === 0
  }

  const enviar = async (ev: FormEvent) => {
    ev.preventDefault()
    setError(null)
    if (!validar()) return
    setEnviando(true)
    try {
      await registrar({ ...datos, aceptaTerminos: terminos })
      navegar('/app/empresa?bienvenida=1', { replace: true })
    } catch (err) {
      if (err instanceof ApiError) {
        setErrores(err.campos)
        setError(err.message)
      } else setError('No se pudo completar el registro')
    } finally {
      setEnviando(false)
    }
  }

  const campo = (c: Campo, etiqueta: string, extra: object = {}) => (
    <TextField label={etiqueta} value={datos[c]} onChange={cambiar(c)} error={!!errores[c]} helperText={errores[c] || ' '} {...extra} />
  )

  return (
    <PantallaAuth ancho={600}>
      <Typography variant="h5" align="center">Registrá tu empresa</Typography>
      <Typography align="center" color="text.secondary" sx={{ mb: 2 }}>Empezá a calcular tus costos en minutos</Typography>
      <Box component="form" onSubmit={enviar} noValidate>
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, columnGap: 2 }}>
          {campo('razonSocial', 'Razón social *')}
          {campo('cuit', 'CUIT *', { placeholder: '30-12345678-9' })}
          {campo('rubro', 'Rubro *', {
            select: true,
            children: rubros.map((r) => <MenuItem key={r} value={r}>{r}</MenuItem>),
          })}
          {campo('localidad', 'Localidad *', { placeholder: 'Luján de Cuyo, Mendoza' })}
        </Box>
        <Divider sx={{ my: 1 }}><Typography variant="body2" color="text.secondary">Datos del administrador</Typography></Divider>
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, columnGap: 2, mt: 1 }}>
          {campo('nombre', 'Nombre y apellido *')}
          {campo('telefono', 'Teléfono')}
          {campo('email', 'Email *', { type: 'email' })}
          {campo('password', 'Contraseña *', { type: 'password' })}
        </Box>
        <FormControlLabel control={<Checkbox checked={terminos} onChange={(e) => setTerminos(e.target.checked)} size="small" />} label="Acepto los términos y condiciones de uso" />
        {errores.aceptaTerminos && <Typography variant="caption" color="error" sx={{ display: "block" }}>{errores.aceptaTerminos}</Typography>}
        {error && <Alert severity="error" sx={{ mt: 1 }}>{error}</Alert>}
        <Button type="submit" variant="contained" size="large" fullWidth sx={{ mt: 2 }} disabled={enviando}>
          {enviando ? 'Creando cuenta…' : 'Crear cuenta'}
        </Button>
        <Typography variant="body2" align="center" color="text.secondary" sx={{ mt: 2 }}>
          ¿Ya tenés cuenta? <Link component={RouterLink} to="/ingresar">Ingresá</Link>
        </Typography>
      </Box>
    </PantallaAuth>
  )
}

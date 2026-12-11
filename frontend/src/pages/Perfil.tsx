import { Alert, Avatar, Box, Button, Card, FormControlLabel, Snackbar, Switch, TextField, Typography } from '@mui/material'
import { useState } from 'react'
import { api, ApiError, guardarToken } from '../api/cliente'
import type { Usuario } from '../api/tipos'
import { useAuth } from '../auth/AuthContext'
import Titulo from '../components/Titulo'

/** Historia #5: mi perfil. */
export default function Perfil() {
  const { usuario, actualizarUsuario } = useAuth()
  const [datos, setDatos] = useState({ nombre: usuario?.nombre ?? '', email: usuario?.email ?? '', telefono: usuario?.telefono ?? '' })
  const [pass, setPass] = useState({ actual: '', nueva: '', repetir: '' })
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  if (!usuario) return null

  const guardarDatos = async () => {
    setErrores({}); setError(null)
    try { actualizarUsuario(await api.put<Usuario>('/perfil', datos)); setAviso('Datos actualizados') }
    catch (e) { if (e instanceof ApiError) { setErrores(e.campos); setError(e.message) } }
  }

  const cambiarPassword = async () => {
    setErrores({}); setError(null)
    if (pass.nueva !== pass.repetir) { setErrores({ repetir: 'Las contraseñas no coinciden' }); return }
    try {
      // Criterio 5: el servidor cierra las demás sesiones y devuelve un token nuevo para esta
      const r = await api.put<{ token: string }>('/perfil/password', { actual: pass.actual, nueva: pass.nueva })
      guardarToken(r.token)
      setPass({ actual: '', nueva: '', repetir: '' }); setAviso('Contraseña actualizada. Se cerraron tus sesiones en otros dispositivos.')
    }
    catch (e) { if (e instanceof ApiError) { setErrores(e.campos); setError(e.message) } }
  }

  const cambiarResumen = async (activo: boolean) => {
    setError(null)
    try {
      actualizarUsuario(await api.put<Usuario>('/perfil/resumen-alertas', { activo }))
      setAviso(activo ? 'Vas a recibir el resumen de alertas todas las mañanas' : 'Resumen de alertas desactivado')
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
  }

  return (
    <>
      <Titulo titulo="Mi perfil" />
      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, alignItems: 'start' }}>
        <Card sx={{ p: 2.5 }}>
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, mb: 2 }}>
            <Avatar sx={{ width: 56, height: 56, bgcolor: 'primary.light' }}>{usuario.nombre.slice(0, 1)}</Avatar>
            <Box>
              <Typography variant="h6">{usuario.nombre}</Typography>
              <Typography color="text.secondary">{usuario.rolDescripcion}</Typography>
            </Box>
          </Box>
          <TextField label="Nombre y apellido" value={datos.nombre} onChange={(e) => setDatos({ ...datos, nombre: e.target.value })} error={!!errores.nombre} helperText={errores.nombre || ' '} />
          <TextField label="Email" value={datos.email} onChange={(e) => setDatos({ ...datos, email: e.target.value })} error={!!errores.email} helperText={errores.email || ' '} />
          <TextField label="Teléfono" value={datos.telefono} onChange={(e) => setDatos({ ...datos, telefono: e.target.value })} helperText=" " />
          <TextField label="Rol" value={usuario.rolDescripcion} disabled helperText="Solo el administrador de la empresa puede cambiarlo" />
          <Box sx={{ display: 'flex', justifyContent: 'flex-end', gap: 1, mt: 1 }}>
            {/* Criterio 7: descarta los cambios no guardados */}
            <Button onClick={() => { setDatos({ nombre: usuario.nombre, email: usuario.email, telefono: usuario.telefono ?? '' }); setErrores({}); setError(null) }}>Cancelar</Button>
            <Button variant="contained" onClick={guardarDatos}>Guardar cambios</Button>
          </Box>
        </Card>
        <Card sx={{ p: 2.5 }}>
          <Typography variant="h6" sx={{ mb: 2 }}>Cambiar contraseña</Typography>
          <TextField label="Contraseña actual" type="password" value={pass.actual} onChange={(e) => setPass({ ...pass, actual: e.target.value })} error={!!errores.actual} helperText={errores.actual || ' '} />
          <TextField label="Nueva contraseña" type="password" value={pass.nueva} onChange={(e) => setPass({ ...pass, nueva: e.target.value })} error={!!errores.nueva} helperText={errores.nueva || 'Mínimo 8 caracteres, con letras y números'} />
          <TextField label="Repetir nueva contraseña" type="password" value={pass.repetir} onChange={(e) => setPass({ ...pass, repetir: e.target.value })} error={!!errores.repetir} helperText={errores.repetir || ' '} />
          <Box sx={{ display: 'flex', justifyContent: 'flex-end', gap: 1, mt: 1 }}>
            <Button onClick={() => { setPass({ actual: '', nueva: '', repetir: '' }); setErrores({}); setError(null) }}>Cancelar</Button>
            <Button variant="contained" onClick={cambiarPassword}>Cambiar contraseña</Button>
          </Box>
        </Card>
        {usuario.rol === 'ADMIN_EMPRESA' && (
          <Card sx={{ p: 2.5 }}>
            <Typography variant="h6" sx={{ mb: 1 }}>Avisos por email</Typography>
            <FormControlLabel
              control={<Switch checked={usuario.resumenAlertas} onChange={(e) => cambiarResumen(e.target.checked)} />}
              label="Recibir un resumen diario con las alertas nuevas"
            />
            <Typography variant="body2" color="text.secondary">
              Todas las mañanas te mandamos a {usuario.email} las alertas de margen, de precios desactualizados y de
              asesoramiento del último día. Si no hay alertas nuevas, no te llega nada.
            </Typography>
          </Card>
        )}
      </Box>
      <Snackbar open={!!aviso} autoHideDuration={3000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

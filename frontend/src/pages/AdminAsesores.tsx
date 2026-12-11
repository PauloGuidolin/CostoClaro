import {
  Alert, Button, Card, Chip, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, IconButton, Snackbar,
  Table, TableBody, TableCell, TableHead, TableRow, TextField, Tooltip,
} from '@mui/material'
import EditIcon from '@mui/icons-material/EditOutlined'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { Asesor } from '../api/tipos'
import Titulo from '../components/Titulo'

interface Formulario { id?: number; nombre: string; email: string; organismo: string; especialidad: string; passwordInicial: string }

/** Historia #33, criterios 4 y 5: asesores técnicos del INTI. */
export default function AdminAsesores() {
  const [lista, setLista] = useState<Asesor[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [form, setForm] = useState<Formulario | null>(null)
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [errorForm, setErrorForm] = useState<string | null>(null)
  const [confirmar, setConfirmar] = useState<Asesor | null>(null)

  const cargar = () => api.get<Asesor[]>('/admin/asesores').then(setLista).catch((e: ApiError) => setError(e.message))
  useEffect(() => { cargar() }, [])

  const abrir = (a?: Asesor) => {
    setErrores({}); setErrorForm(null)
    setForm(a
      ? { id: a.id, nombre: a.nombre, email: a.email, organismo: a.organismo ?? '', especialidad: a.especialidad ?? '', passwordInicial: '' }
      : { nombre: '', email: '', organismo: 'INTI Mendoza', especialidad: '', passwordInicial: '' })
  }

  const guardar = async () => {
    if (!form) return
    const faltan: Record<string, string> = {}
    if (!form.nombre.trim()) faltan.nombre = 'Este campo es obligatorio'
    if (!form.email.trim()) faltan.email = 'Este campo es obligatorio'
    if (!form.organismo.trim()) faltan.organismo = 'Este campo es obligatorio'
    if (Object.keys(faltan).length) { setErrores(faltan); return }
    setErrores({}); setErrorForm(null)
    const cuerpo = { ...form, passwordInicial: form.passwordInicial || null }
    try {
      if (form.id) await api.put(`/admin/asesores/${form.id}`, cuerpo)
      else await api.post('/admin/asesores', cuerpo)
      setAviso(form.id ? 'Asesor actualizado'
        : form.passwordInicial ? 'Asesor creado: ya puede ingresar con su email y la contraseña inicial'
          : `Asesor creado: le enviamos un email a ${form.email} para que cree su contraseña`)
      setForm(null); cargar()
    } catch (err) {
      if (err instanceof ApiError) { setErrores(err.campos); setErrorForm(err.message) }
    }
  }

  const cambiarEstado = async () => {
    if (!confirmar) return
    try {
      await api.post(`/admin/asesores/${confirmar.id}/${confirmar.activo ? 'baja' : 'reactivar'}`)
      setAviso(confirmar.activo ? `${confirmar.nombre} fue dado de baja` : `${confirmar.nombre} fue reactivado`)
      cargar()
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
    setConfirmar(null)
  }

  return (
    <>
      <Titulo titulo="Asesores técnicos" subtitulo="Profesionales del INTI que acompañan a las empresas"
        acciones={<Button variant="contained" onClick={() => abrir()}>+ Nuevo asesor</Button>} />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Card>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Nombre</TableCell><TableCell>Email</TableCell><TableCell>Organismo</TableCell>
              <TableCell>Especialidad</TableCell><TableCell>Estado</TableCell><TableCell align="center">Acciones</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {lista.map((a) => (
              <TableRow key={a.id} hover>
                <TableCell sx={{ fontWeight: 600 }}>{a.nombre}</TableCell>
                <TableCell>{a.email}</TableCell>
                <TableCell>{a.organismo ?? '—'}</TableCell>
                <TableCell>{a.especialidad ?? '—'}</TableCell>
                <TableCell>
                  <Chip size="small" variant="outlined" label={a.activo ? 'Activo' : 'Dado de baja'} color={a.activo ? 'success' : 'default'} />
                </TableCell>
                <TableCell align="center" sx={{ whiteSpace: 'nowrap' }}>
                  <Tooltip title="Editar"><IconButton size="small" onClick={() => abrir(a)}><EditIcon fontSize="small" /></IconButton></Tooltip>
                  <Button size="small" color={a.activo ? 'error' : 'primary'} onClick={() => setConfirmar(a)}>
                    {a.activo ? 'Dar de baja' : 'Reactivar'}
                  </Button>
                </TableCell>
              </TableRow>
            ))}
            {!lista.length && (
              <TableRow><TableCell colSpan={6} align="center" sx={{ py: 4, color: 'text.secondary' }}>Todavía no hay asesores.</TableCell></TableRow>
            )}
          </TableBody>
        </Table>
      </Card>

      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="sm">
        <DialogTitle>{form?.id ? 'Editar asesor' : 'Nuevo asesor'}</DialogTitle>
        {form && (
          <DialogContent sx={{ pt: '8px !important' }}>
            <TextField label="Nombre y apellido *" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })}
              error={!!errores.nombre} helperText={errores.nombre || ' '} />
            <TextField label="Email *" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })}
              error={!!errores.email} helperText={errores.email || ' '} />
            <TextField label="Organismo *" value={form.organismo} onChange={(e) => setForm({ ...form, organismo: e.target.value })}
              error={!!errores.organismo} helperText={errores.organismo || ' '} />
            <TextField label="Especialidad" placeholder="Ej.: Bromatología, Tecnología de alimentos"
              value={form.especialidad} onChange={(e) => setForm({ ...form, especialidad: e.target.value })}
              error={!!errores.especialidad} helperText={errores.especialidad || ' '} />
            <TextField label={form.id ? 'Nueva contraseña (opcional)' : 'Contraseña inicial (opcional)'} type="password"
              value={form.passwordInicial} onChange={(e) => setForm({ ...form, passwordInicial: e.target.value })}
              error={!!errores.passwordInicial}
              helperText={errores.passwordInicial || (form.id ? 'Dejala vacía para no cambiarla' : 'Si la dejás vacía, le enviamos un email para que cree su propia contraseña.')} />
            {errorForm && <Alert severity="error" sx={{ mt: 1 }}>{errorForm}</Alert>}
          </DialogContent>
        )}
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={guardar}>Guardar</Button>
        </DialogActions>
      </Dialog>

      <Dialog open={!!confirmar} onClose={() => setConfirmar(null)}>
        <DialogTitle>{confirmar?.activo ? `¿Dar de baja a ${confirmar?.nombre}?` : `¿Reactivar a ${confirmar?.nombre}?`}</DialogTitle>
        <DialogContent>
          <DialogContentText>
            {confirmar?.activo
              ? 'No va a poder ingresar al sistema y su sesión abierta se cierra en el momento. Podés reactivarlo más adelante.'
              : 'Va a poder volver a ingresar con su email y contraseña.'}
          </DialogContentText>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setConfirmar(null)}>Cancelar</Button>
          <Button variant="contained" color={confirmar?.activo ? 'error' : 'primary'} onClick={cambiarEstado}>
            {confirmar?.activo ? 'Dar de baja' : 'Reactivar'}
          </Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={4000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

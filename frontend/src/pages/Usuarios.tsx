import {
  Alert, Box, Button, Card, Chip, Dialog, DialogActions, DialogContent, DialogTitle, IconButton, MenuItem,
  Snackbar, Table, TableBody, TableCell, TableHead, TableRow, TextField, Tooltip,
} from '@mui/material'
import EditIcon from '@mui/icons-material/EditOutlined'
import BlockIcon from '@mui/icons-material/BlockOutlined'
import RestoreIcon from '@mui/icons-material/SettingsBackupRestoreOutlined'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import { ROLES_EMPRESA, type Rol, type Usuario } from '../api/tipos'
import Titulo from '../components/Titulo'

interface Formulario { id?: number; nombre: string; email: string; rol: Rol; telefono: string; passwordInicial: string }
const NUEVO: Formulario = { nombre: '', email: '', rol: 'ENCARGADO_PRODUCCION', telefono: '', passwordInicial: '' }

/** Historia #7: gestión de usuarios de la empresa. */
export default function Usuarios() {
  const [lista, setLista] = useState<Usuario[]>([])
  const [form, setForm] = useState<Formulario | null>(null)
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  // Criterio 1: buscador por nombre o email y filtros por rol y estado
  const [buscar, setBuscar] = useState('')
  const [filtroRol, setFiltroRol] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('')

  const cargar = () => api.get<Usuario[]>('/usuarios').then(setLista).catch((e: ApiError) => setError(e.message))
  useEffect(() => { cargar() }, [])

  const guardar = async () => {
    if (!form) return
    setErrores({}); setError(null)
    try {
      if (form.id) await api.put(`/usuarios/${form.id}`, form)
      else {
        await api.post('/usuarios', { ...form, passwordInicial: form.passwordInicial || null })
        setAviso(form.passwordInicial
          ? `Usuario creado. Ya puede ingresar con ${form.email} y la contraseña inicial.`
          : `Usuario creado. Le enviamos un email a ${form.email} para que cree su contraseña.`)
      }
      setForm(null); cargar()
    } catch (e) {
      if (e instanceof ApiError) { setErrores(e.campos); setError(e.message) }
    }
  }

  const cambiarEstado = async (u: Usuario) => {
    setError(null)
    try { await api.patch(`/usuarios/${u.id}/estado`, { activo: !u.activo }); cargar() }
    catch (e) { if (e instanceof ApiError) setError(e.message) }
  }

  const campo = (c: keyof Formulario, etiqueta: string, extra: object = {}) =>
    form && (
      <TextField label={etiqueta} value={form[c] ?? ''} onChange={(e) => setForm({ ...form, [c]: e.target.value })}
        error={!!errores[c]} helperText={errores[c] || ' '} {...extra} />
    )

  const texto = buscar.trim().toLowerCase()
  const filtrados = lista.filter((u) =>
    (!texto || u.nombre.toLowerCase().includes(texto) || u.email.toLowerCase().includes(texto))
    && (!filtroRol || u.rol === filtroRol)
    && (!filtroEstado || (filtroEstado === 'activo') === u.activo))

  return (
    <>
      <Titulo titulo="Usuarios" subtitulo="Personas de tu empresa con acceso al sistema"
        acciones={<Button variant="contained" onClick={() => { setErrores({}); setError(null); setForm(NUEVO) }}>+ Nuevo usuario</Button>} />
      {error && !form && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      <Box sx={{ display: 'grid', gap: 1.5, gridTemplateColumns: { xs: '1fr', sm: '2fr 1fr 1fr' }, mb: 2 }}>
        <TextField size="small" label="Buscar por nombre o email" value={buscar} onChange={(e) => setBuscar(e.target.value)} sx={{ m: 0 }} />
        <TextField size="small" select label="Rol" value={filtroRol} onChange={(e) => setFiltroRol(e.target.value)} sx={{ m: 0 }}>
          <MenuItem value="">Todos los roles</MenuItem>
          {ROLES_EMPRESA.map((r) => <MenuItem key={r.valor} value={r.valor}>{r.nombre}</MenuItem>)}
        </TextField>
        <TextField size="small" select label="Estado" value={filtroEstado} onChange={(e) => setFiltroEstado(e.target.value)} sx={{ m: 0 }}>
          <MenuItem value="">Todos</MenuItem>
          <MenuItem value="activo">Activos</MenuItem>
          <MenuItem value="inactivo">Inactivos</MenuItem>
        </TextField>
      </Box>
      <Card>
        <Table size="small">
          <TableHead>
            <TableRow><TableCell>Nombre</TableCell><TableCell>Email</TableCell><TableCell>Rol</TableCell><TableCell>Estado</TableCell><TableCell align="center">Acciones</TableCell></TableRow>
          </TableHead>
          <TableBody>
            {filtrados.length === 0 && (
              <TableRow><TableCell colSpan={5} sx={{ textAlign: 'center', color: 'text.secondary', py: 3 }}>No hay usuarios que coincidan con la búsqueda.</TableCell></TableRow>
            )}
            {filtrados.map((u) => (
              <TableRow key={u.id} hover>
                <TableCell sx={{ fontWeight: 600 }}>{u.nombre}</TableCell>
                <TableCell>{u.email}</TableCell>
                <TableCell>{u.rolDescripcion}</TableCell>
                <TableCell><Chip size="small" label={u.activo ? 'Activo' : 'Inactivo'} color={u.activo ? 'success' : 'default'} variant="outlined" /></TableCell>
                <TableCell align="center">
                  <Tooltip title="Editar">
                    <IconButton size="small" onClick={() => { setErrores({}); setError(null); setForm({ id: u.id, nombre: u.nombre, email: u.email, rol: u.rol, telefono: u.telefono ?? '', passwordInicial: '' }) }}>
                      <EditIcon fontSize="small" />
                    </IconButton>
                  </Tooltip>
                  <Tooltip title={u.activo ? 'Dar de baja' : 'Reactivar'}>
                    <IconButton size="small" onClick={() => cambiarEstado(u)}>
                      {u.activo ? <BlockIcon fontSize="small" /> : <RestoreIcon fontSize="small" />}
                    </IconButton>
                  </Tooltip>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </Card>

      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="sm">
        <DialogTitle>{form?.id ? 'Editar usuario' : 'Nuevo usuario'}</DialogTitle>
        <DialogContent sx={{ pt: '8px !important' }}>
          {campo('nombre', 'Nombre y apellido *')}
          {campo('email', 'Email *', { type: 'email' })}
          {campo('rol', 'Rol *', { select: true, children: ROLES_EMPRESA.map((r) => <MenuItem key={r.valor} value={r.valor}>{r.nombre}</MenuItem>) })}
          {campo('telefono', 'Teléfono')}
          {!form?.id && campo('passwordInicial', 'Contraseña inicial (opcional)', {
            type: 'password',
            helperText: errores.passwordInicial || 'Si la dejás vacía, le enviamos un email para que cree su propia contraseña.',
          })}
          {error && <Alert severity="error">{error}</Alert>}
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={guardar}>{form?.id ? 'Guardar' : 'Crear usuario'}</Button>
        </DialogActions>
      </Dialog>
      <Snackbar open={!!aviso} autoHideDuration={5000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

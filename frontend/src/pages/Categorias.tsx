import {
  Alert, Button, Card, Chip, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, FormControlLabel,
  IconButton, Snackbar, Switch, Table, TableBody, TableCell, TableHead, TableRow, TextField, Tooltip,
} from '@mui/material'
import EditIcon from '@mui/icons-material/EditOutlined'
import DeleteIcon from '@mui/icons-material/DeleteOutlined'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { Categoria } from '../api/tipos'
import { useAuth } from '../auth/AuthContext'
import Titulo from '../components/Titulo'

interface Formulario { id?: number; nombre: string; descripcion: string; activa: boolean }

/** Historia #15: categorías de productos. */
export default function Categorias() {
  const { usuario } = useAuth()
  const puedeEditar = usuario?.rol === 'ADMIN_EMPRESA' || usuario?.rol === 'ENCARGADO_PRODUCCION'

  const [lista, setLista] = useState<Categoria[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [form, setForm] = useState<Formulario | null>(null)
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [errorForm, setErrorForm] = useState<string | null>(null)
  const [eliminar, setEliminar] = useState<Categoria | null>(null)

  const cargar = () => api.get<Categoria[]>('/categorias').then(setLista).catch((e: ApiError) => setError(e.message))
  useEffect(() => { cargar() }, [])

  const abrir = (c?: Categoria) => {
    setErrores({}); setErrorForm(null)
    setForm(c ? { id: c.id, nombre: c.nombre, descripcion: c.descripcion ?? '', activa: c.activa } : { nombre: '', descripcion: '', activa: true })
  }

  const guardar = async () => {
    if (!form) return
    if (!form.nombre.trim()) { setErrores({ nombre: 'Este campo es obligatorio' }); return }
    setErrores({}); setErrorForm(null)
    try {
      if (form.id) await api.put(`/categorias/${form.id}`, form)
      else await api.post('/categorias', form)
      setAviso(form.id ? 'Categoría actualizada' : 'Categoría creada')
      setForm(null); cargar()
    } catch (err) {
      if (err instanceof ApiError) {
        setErrores(err.estado === 409 ? { nombre: err.message } : err.campos)
        setErrorForm(err.message)
      }
    }
  }

  const confirmarEliminar = async () => {
    if (!eliminar) return
    try { await api.delete(`/categorias/${eliminar.id}`); setAviso('Categoría eliminada'); cargar() }
    catch (e) { if (e instanceof ApiError) setError(e.message) }
    setEliminar(null)
  }

  return (
    <>
      <Titulo titulo="Categorías" subtitulo="Agrupá tus productos"
        acciones={puedeEditar && <Button variant="contained" onClick={() => abrir()}>+ Nueva categoría</Button>} />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Card>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Categoría</TableCell><TableCell>Descripción</TableCell>
              <TableCell align="right">Productos</TableCell><TableCell>Estado</TableCell>
              {puedeEditar && <TableCell align="center">Acciones</TableCell>}
            </TableRow>
          </TableHead>
          <TableBody>
            {lista.map((c) => (
              <TableRow key={c.id} hover>
                <TableCell sx={{ fontWeight: 600 }}>{c.nombre}</TableCell>
                <TableCell>{c.descripcion ?? '—'}</TableCell>
                <TableCell align="right">{c.productos}</TableCell>
                <TableCell>
                  <Chip size="small" variant="outlined" label={c.activa ? 'Activa' : 'Inactiva'} color={c.activa ? 'success' : 'default'} />
                </TableCell>
                {puedeEditar && (
                  <TableCell align="center">
                    <Tooltip title="Editar"><IconButton size="small" onClick={() => abrir(c)}><EditIcon fontSize="small" /></IconButton></Tooltip>
                    <Tooltip title={c.productos > 0 ? 'Tiene productos: desactivala en lugar de eliminarla' : 'Eliminar'}>
                      <span>
                        <IconButton size="small" disabled={c.productos > 0} onClick={() => setEliminar(c)}><DeleteIcon fontSize="small" /></IconButton>
                      </span>
                    </Tooltip>
                  </TableCell>
                )}
              </TableRow>
            ))}
            {!lista.length && (
              <TableRow><TableCell colSpan={5} align="center" sx={{ py: 4, color: 'text.secondary' }}>Todavía no hay categorías.</TableCell></TableRow>
            )}
          </TableBody>
        </Table>
      </Card>

      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="xs">
        <DialogTitle>{form?.id ? 'Editar categoría' : 'Nueva categoría'}</DialogTitle>
        {form && (
          <DialogContent sx={{ pt: '8px !important' }}>
            <TextField label="Nombre *" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })}
              error={!!errores.nombre} helperText={errores.nombre || ' '} />
            <TextField label="Descripción" value={form.descripcion} onChange={(e) => setForm({ ...form, descripcion: e.target.value })}
              multiline minRows={2} error={!!errores.descripcion} helperText={errores.descripcion || ' '} />
            <FormControlLabel control={<Switch checked={form.activa} onChange={(e) => setForm({ ...form, activa: e.target.checked })} />}
              label={form.activa ? 'Activa' : 'Inactiva (no aparece al crear productos nuevos)'} />
            {errorForm && <Alert severity="error" sx={{ mt: 1 }}>{errorForm}</Alert>}
          </DialogContent>
        )}
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={guardar}>Guardar</Button>
        </DialogActions>
      </Dialog>

      <Dialog open={!!eliminar} onClose={() => setEliminar(null)}>
        <DialogTitle>¿Eliminar la categoría "{eliminar?.nombre}"?</DialogTitle>
        <DialogContent><DialogContentText>Esta acción no se puede deshacer.</DialogContentText></DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setEliminar(null)}>Cancelar</Button>
          <Button color="error" variant="contained" onClick={confirmarEliminar}>Eliminar</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={3000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

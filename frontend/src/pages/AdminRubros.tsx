import {
  Alert, Button, Card, Chip, Dialog, DialogActions, DialogContent, DialogTitle, IconButton, Snackbar,
  Table, TableBody, TableCell, TableHead, TableRow, TextField, Tooltip,
} from '@mui/material'
import EditIcon from '@mui/icons-material/EditOutlined'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { RubroAdmin } from '../api/tipos'
import Titulo from '../components/Titulo'

/** Historia #33, criterio 6: rubros que se ofrecen al registrar una empresa. */
export default function AdminRubros() {
  const [lista, setLista] = useState<RubroAdmin[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [form, setForm] = useState<{ id?: number; nombre: string } | null>(null)
  const [errorNombre, setErrorNombre] = useState<string | null>(null)

  const cargar = () => api.get<RubroAdmin[]>('/admin/rubros').then(setLista).catch((e: ApiError) => setError(e.message))
  useEffect(() => { cargar() }, [])

  const guardar = async () => {
    if (!form) return
    if (!form.nombre.trim()) { setErrorNombre('Este campo es obligatorio'); return }
    try {
      if (form.id) await api.put(`/admin/rubros/${form.id}`, form)
      else await api.post('/admin/rubros', form)
      setAviso(form.id ? 'Rubro actualizado (también en las empresas que lo usan)' : 'Rubro creado')
      setForm(null); cargar()
    } catch (e) {
      if (e instanceof ApiError) setErrorNombre(e.campos.nombre ?? e.message)
    }
  }

  const cambiarEstado = async (r: RubroAdmin) => {
    try {
      await api.post(`/admin/rubros/${r.id}/${r.activo ? 'baja' : 'reactivar'}`)
      setAviso(r.activo ? `"${r.nombre}" ya no se ofrece en el registro` : `"${r.nombre}" vuelve a ofrecerse en el registro`)
      cargar()
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
  }

  return (
    <>
      <Titulo titulo="Rubros" subtitulo="Opciones que ve una empresa al registrarse"
        acciones={<Button variant="contained" onClick={() => { setErrorNombre(null); setForm({ nombre: '' }) }}>+ Nuevo rubro</Button>} />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Card>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Rubro</TableCell><TableCell align="right">Empresas</TableCell>
              <TableCell>Estado</TableCell><TableCell align="center">Acciones</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {lista.map((r) => (
              <TableRow key={r.id} hover>
                <TableCell sx={{ fontWeight: 600 }}>{r.nombre}</TableCell>
                <TableCell align="right">{r.empresas}</TableCell>
                <TableCell>
                  <Chip size="small" variant="outlined" label={r.activo ? 'Disponible' : 'Dado de baja'} color={r.activo ? 'success' : 'default'} />
                </TableCell>
                <TableCell align="center" sx={{ whiteSpace: 'nowrap' }}>
                  <Tooltip title="Editar">
                    <IconButton size="small" onClick={() => { setErrorNombre(null); setForm({ id: r.id, nombre: r.nombre }) }}>
                      <EditIcon fontSize="small" />
                    </IconButton>
                  </Tooltip>
                  <Tooltip title={r.activo && r.empresas > 0 ? 'Las empresas que ya lo tienen lo conservan' : ''}>
                    <Button size="small" color={r.activo ? 'error' : 'primary'} onClick={() => cambiarEstado(r)}>
                      {r.activo ? 'Dar de baja' : 'Reactivar'}
                    </Button>
                  </Tooltip>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </Card>

      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="xs">
        <DialogTitle>{form?.id ? 'Editar rubro' : 'Nuevo rubro'}</DialogTitle>
        {form && (
          <DialogContent sx={{ pt: '8px !important' }}>
            <TextField label="Nombre *" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })}
              error={!!errorNombre}
              helperText={errorNombre || (form.id ? 'Las empresas con este rubro pasan a tener el nombre nuevo' : ' ')} />
          </DialogContent>
        )}
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={guardar}>Guardar</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={3500} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

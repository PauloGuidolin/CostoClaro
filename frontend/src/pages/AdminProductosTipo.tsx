import {
  Alert, Button, Card, Chip, Dialog, DialogActions, DialogContent, DialogTitle, IconButton, MenuItem, Snackbar,
  Table, TableBody, TableCell, TableHead, TableRow, TextField, Tooltip,
} from '@mui/material'
import EditIcon from '@mui/icons-material/EditOutlined'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { ProductoTipo, RubroAdmin } from '../api/tipos'
import Titulo from '../components/Titulo'

/**
 * Historias #30 y #31: tipos de producto comunes al sector. Las empresas los eligen en la ficha técnica y con ellos se
 * comparan las mermas entre empresas sin identificarlas.
 */
export default function AdminProductosTipo() {
  const [lista, setLista] = useState<ProductoTipo[]>([])
  const [rubros, setRubros] = useState<RubroAdmin[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [form, setForm] = useState<{ id?: number; nombre: string; rubro: string } | null>(null)
  const [errorNombre, setErrorNombre] = useState<string | null>(null)

  const cargar = () => api.get<ProductoTipo[]>('/admin/productos-tipo').then(setLista).catch((e: ApiError) => setError(e.message))
  useEffect(() => {
    cargar()
    api.get<RubroAdmin[]>('/admin/rubros').then(setRubros).catch(() => {})
  }, [])

  const guardar = async () => {
    if (!form) return
    if (!form.nombre.trim()) { setErrorNombre('Este campo es obligatorio'); return }
    const cuerpo = { nombre: form.nombre, rubro: form.rubro || null }
    try {
      if (form.id) await api.put(`/admin/productos-tipo/${form.id}`, cuerpo)
      else await api.post('/admin/productos-tipo', cuerpo)
      setAviso(form.id ? 'Tipo de producto actualizado' : 'Tipo de producto creado')
      setForm(null); cargar()
    } catch (e) {
      if (e instanceof ApiError) setErrorNombre(e.campos.nombre ?? e.message)
    }
  }

  const cambiarEstado = async (t: ProductoTipo) => {
    try {
      await api.post(`/admin/productos-tipo/${t.id}/${t.activo ? 'baja' : 'reactivar'}`)
      setAviso(t.activo ? `"${t.nombre}" ya no se ofrece en la ficha técnica` : `"${t.nombre}" vuelve a ofrecerse`)
      cargar()
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
  }

  return (
    <>
      <Titulo titulo="Tipos de producto" subtitulo="Agrupan productos de distintas empresas en los indicadores sectoriales"
        acciones={<Button variant="contained" onClick={() => { setErrorNombre(null); setForm({ nombre: '', rubro: '' }) }}>+ Nuevo tipo</Button>} />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Card>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Tipo de producto</TableCell><TableCell>Rubro</TableCell><TableCell align="right">Productos</TableCell>
              <TableCell>Estado</TableCell><TableCell align="center">Acciones</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {lista.map((t) => (
              <TableRow key={t.id} hover>
                <TableCell sx={{ fontWeight: 600 }}>{t.nombre}</TableCell>
                <TableCell>{t.rubro ?? 'Cualquiera'}</TableCell>
                <TableCell align="right">{t.productos}</TableCell>
                <TableCell>
                  <Chip size="small" variant="outlined" label={t.activo ? 'Disponible' : 'Dado de baja'} color={t.activo ? 'success' : 'default'} />
                </TableCell>
                <TableCell align="center" sx={{ whiteSpace: 'nowrap' }}>
                  <Tooltip title="Editar">
                    <IconButton size="small" onClick={() => { setErrorNombre(null); setForm({ id: t.id, nombre: t.nombre, rubro: t.rubro ?? '' }) }}>
                      <EditIcon fontSize="small" />
                    </IconButton>
                  </Tooltip>
                  <Tooltip title={t.activo && t.productos > 0 ? 'Los productos que ya lo tienen lo conservan' : ''}>
                    <Button size="small" color={t.activo ? 'error' : 'primary'} onClick={() => cambiarEstado(t)}>
                      {t.activo ? 'Dar de baja' : 'Reactivar'}
                    </Button>
                  </Tooltip>
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </Card>

      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="xs">
        <DialogTitle>{form?.id ? 'Editar tipo de producto' : 'Nuevo tipo de producto'}</DialogTitle>
        {form && (
          <DialogContent sx={{ pt: '8px !important' }}>
            <TextField label="Nombre *" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })}
              placeholder="Ej.: Duraznos en almíbar" error={!!errorNombre} helperText={errorNombre || ' '} />
            <TextField select label="Rubro" value={form.rubro} onChange={(e) => setForm({ ...form, rubro: e.target.value })}
              helperText="Solo para ordenar la lista; cualquier empresa lo puede elegir">
              <MenuItem value=""><em>Cualquiera</em></MenuItem>
              {rubros.map((r) => <MenuItem key={r.id} value={r.nombre}>{r.nombre}</MenuItem>)}
            </TextField>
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

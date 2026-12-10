import {
  Alert, Box, Button, Card, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, IconButton, MenuItem,
  Snackbar, Table, TableBody, TableCell, TableHead, TableRow, TextField, Tooltip, Typography,
} from '@mui/material'
import EditIcon from '@mui/icons-material/EditOutlined'
import DeleteIcon from '@mui/icons-material/DeleteOutlined'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { Magnitud, Unidad } from '../api/tipos'
import Titulo from '../components/Titulo'
import { numero } from '../utils/formato'

const MAGNITUDES: { valor: Magnitud; nombre: string; base: string }[] = [
  { valor: 'MASA', nombre: 'Masa', base: 'kg' },
  { valor: 'VOLUMEN', nombre: 'Volumen', base: 'l' },
  { valor: 'CANTIDAD', nombre: 'Cantidad', base: 'u' },
]

interface Formulario { id?: number; nombre: string; simbolo: string; magnitud: Magnitud; factor: string }

interface Conversion { cantidad: number; de: string; resultado: number; a: string }

/** Historia #34: unidades de medida y factores de conversión (administrador del sistema). */
export default function Unidades() {
  const [lista, setLista] = useState<Unidad[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [form, setForm] = useState<Formulario | null>(null)
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [errorForm, setErrorForm] = useState<string | null>(null)
  const [eliminar, setEliminar] = useState<Unidad | null>(null)

  // Herramienta "Probar conversión"
  const [cantidad, setCantidad] = useState('750')
  const [de, setDe] = useState<number | ''>('')
  const [a, setA] = useState<number | ''>('')
  const [conversion, setConversion] = useState<Conversion | null>(null)
  const [errorConversion, setErrorConversion] = useState<string | null>(null)

  const cargar = () => api.get<Unidad[]>('/unidades').then((l) => {
    setLista(l)
    setDe((v) => v || (l.find((u) => u.simbolo === 'g')?.id ?? ''))
    setA((v) => v || (l.find((u) => u.simbolo === 'kg')?.id ?? ''))
  }).catch((e: ApiError) => setError(e.message))
  useEffect(() => { cargar() }, [])

  const guardar = async () => {
    if (!form) return
    const e: Record<string, string> = {}
    if (!form.nombre.trim()) e.nombre = 'Este campo es obligatorio'
    if (!form.simbolo.trim()) e.simbolo = 'Este campo es obligatorio'
    if (!(Number(form.factor) > 0)) e.factor = 'Debe ser mayor a cero'
    setErrores(e); setErrorForm(null)
    if (Object.keys(e).length) return
    try {
      const cuerpo = { ...form, factor: Number(form.factor) }
      if (form.id) await api.put(`/unidades/${form.id}`, cuerpo)
      else await api.post('/unidades', cuerpo)
      setAviso(form.id ? 'Unidad actualizada' : 'Unidad creada')
      setForm(null); cargar()
    } catch (err) {
      if (err instanceof ApiError) { setErrores(err.campos); setErrorForm(err.message) }
    }
  }

  const confirmarEliminar = async () => {
    if (!eliminar) return
    try {
      await api.delete(`/unidades/${eliminar.id}`)
      setAviso('Unidad eliminada'); cargar()
    } catch (e) {
      if (e instanceof ApiError) setError(e.message)
    }
    setEliminar(null)
  }

  const convertir = async () => {
    setConversion(null); setErrorConversion(null)
    if (!(Number(cantidad) >= 0) || de === '' || a === '') { setErrorConversion('Completá cantidad y unidades'); return }
    try {
      setConversion(await api.get<Conversion>(`/unidades/convertir?cantidad=${Number(cantidad)}&de=${de}&a=${a}`))
    } catch (e) {
      if (e instanceof ApiError) setErrorConversion(e.message)
    }
  }

  const magnitudForm = MAGNITUDES.find((m) => m.valor === form?.magnitud)

  return (
    <>
      <Titulo titulo="Unidades de medida" subtitulo="Unidades y conversiones disponibles para todas las empresas"
        acciones={<Button variant="contained" onClick={() => { setErrores({}); setErrorForm(null); setForm({ nombre: '', simbolo: '', magnitud: 'MASA', factor: '' }) }}>+ Nueva unidad</Button>} />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '2fr 1fr' }, gap: 2, alignItems: 'start' }}>
        <Card>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Unidad</TableCell><TableCell>Símbolo</TableCell><TableCell>Magnitud</TableCell>
                <TableCell>Unidad base</TableCell><TableCell align="right">Factor</TableCell><TableCell align="center">Acciones</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {lista.map((u) => (
                <TableRow key={u.id} hover>
                  <TableCell sx={{ fontWeight: 600 }}>{u.nombre}</TableCell>
                  <TableCell>{u.simbolo}</TableCell>
                  <TableCell>{u.magnitudDescripcion}</TableCell>
                  <TableCell>{u.unidadBase}</TableCell>
                  <TableCell align="right">{numero(u.factor)}</TableCell>
                  <TableCell align="center">
                    <Tooltip title="Editar">
                      <IconButton size="small" onClick={() => { setErrores({}); setErrorForm(null); setForm({ id: u.id, nombre: u.nombre, simbolo: u.simbolo, magnitud: u.magnitud, factor: String(u.factor) }) }}>
                        <EditIcon fontSize="small" />
                      </IconButton>
                    </Tooltip>
                    <Tooltip title={u.simbolo === u.unidadBase ? 'La unidad base no se puede eliminar' : 'Eliminar'}>
                      <span>
                        <IconButton size="small" disabled={u.simbolo === u.unidadBase} onClick={() => setEliminar(u)}>
                          <DeleteIcon fontSize="small" />
                        </IconButton>
                      </span>
                    </Tooltip>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Card>

        <Card sx={{ p: 2 }}>
          <Typography variant="h6" sx={{ mb: 1.5 }}>Probar conversión</Typography>
          <TextField label="Cantidad" type="number" value={cantidad} onChange={(e) => setCantidad(e.target.value)} sx={{ mb: 2 }} />
          <Box sx={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 2, mb: 2 }}>
            <TextField select label="De" value={de} onChange={(e) => setDe(Number(e.target.value))}>
              {lista.map((u) => <MenuItem key={u.id} value={u.id}>{u.simbolo}</MenuItem>)}
            </TextField>
            <TextField select label="A" value={a} onChange={(e) => setA(Number(e.target.value))}>
              {lista.map((u) => <MenuItem key={u.id} value={u.id}>{u.simbolo}</MenuItem>)}
            </TextField>
          </Box>
          <Button variant="outlined" fullWidth onClick={convertir}>Convertir</Button>
          {conversion && (
            <Typography sx={{ mt: 2, fontSize: 20, fontWeight: 700, color: 'primary.dark', textAlign: 'center' }}>
              {numero(conversion.cantidad)} {conversion.de} = {numero(conversion.resultado)} {conversion.a}
            </Typography>
          )}
          {errorConversion && <Alert severity="warning" sx={{ mt: 2 }}>{errorConversion}</Alert>}
        </Card>
      </Box>

      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="xs">
        <DialogTitle>{form?.id ? 'Editar unidad' : 'Nueva unidad'}</DialogTitle>
        {form && (
          <DialogContent sx={{ pt: '8px !important' }}>
            <TextField label="Nombre *" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })}
              error={!!errores.nombre} helperText={errores.nombre || ' '} />
            <TextField label="Símbolo *" value={form.simbolo} onChange={(e) => setForm({ ...form, simbolo: e.target.value })}
              error={!!errores.simbolo} helperText={errores.simbolo || ' '} />
            <TextField select label="Magnitud *" value={form.magnitud} onChange={(e) => setForm({ ...form, magnitud: e.target.value as Magnitud })} helperText=" ">
              {MAGNITUDES.map((m) => <MenuItem key={m.valor} value={m.valor}>{m.nombre} (base: {m.base})</MenuItem>)}
            </TextField>
            <TextField label="Factor *" type="number" value={form.factor} onChange={(e) => setForm({ ...form, factor: e.target.value })}
              error={!!errores.factor}
              helperText={errores.factor || `1 ${form.simbolo || 'unidad'} = ${form.factor || '?'} ${magnitudForm?.base}`}
              slotProps={{ htmlInput: { min: 0, step: 'any' } }} />
            {errorForm && <Alert severity="error">{errorForm}</Alert>}
          </DialogContent>
        )}
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={guardar}>Guardar</Button>
        </DialogActions>
      </Dialog>

      <Dialog open={!!eliminar} onClose={() => setEliminar(null)}>
        <DialogTitle>¿Eliminar la unidad "{eliminar?.nombre}"?</DialogTitle>
        <DialogContent>
          <DialogContentText>Solo se puede eliminar si ningún insumo la usa.</DialogContentText>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setEliminar(null)}>Cancelar</Button>
          <Button color="error" variant="contained" onClick={confirmarEliminar}>Eliminar</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={3000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

import {
  Alert, Box, Button, Card, Checkbox, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle,
  FormControlLabel, IconButton, InputAdornment, Snackbar, Table, TableBody, TableCell, TableHead, TableRow, TextField,
  Tooltip, Typography,
} from '@mui/material'
import EditIcon from '@mui/icons-material/EditOutlined'
import DeleteIcon from '@mui/icons-material/DeleteOutlined'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { Puesto } from '../api/tipos'
import { useAuth } from '../auth/AuthContext'
import Titulo from '../components/Titulo'
import { numero, pesos } from '../utils/formato'

interface Formulario {
  id?: number
  nombre: string
  costoDirecto: boolean
  sueldoBruto: string
  cargasSociales: string
  horasMensuales: string
  costoHora: string
}

const NUEVO: Formulario = { nombre: '', costoDirecto: false, sueldoBruto: '', cargasSociales: '33', horasMensuales: '160', costoHora: '' }

/** Historia #13: puestos de mano de obra. El encargado de producción ve el costo hora, pero no los sueldos. */
export default function ManoObra() {
  const { usuario } = useAuth()
  const esAdmin = usuario?.rol === 'ADMIN_EMPRESA'

  const [lista, setLista] = useState<Puesto[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [form, setForm] = useState<Formulario | null>(null)
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [errorForm, setErrorForm] = useState<string | null>(null)
  const [baja, setBaja] = useState<Puesto | null>(null)

  const cargar = () => api.get<Puesto[]>('/puestos').then(setLista).catch((e: ApiError) => setError(e.message))
  useEffect(() => { cargar() }, [])

  const abrir = (p?: Puesto) => {
    setErrores({}); setErrorForm(null)
    setForm(p ? {
      id: p.id, nombre: p.nombre, costoDirecto: p.costoDirecto,
      sueldoBruto: p.sueldoBruto?.toString() ?? '', cargasSociales: p.cargasSociales?.toString() ?? '33',
      horasMensuales: p.horasMensuales?.toString() ?? '160', costoHora: p.costoHora.toString(),
    } : NUEVO)
  }

  // Criterio 2: costo hora = sueldo × (1 + cargas) ÷ horas
  const costoCalculado = form && !form.costoDirecto && Number(form.horasMensuales) > 0 && form.sueldoBruto !== ''
    ? (Number(form.sueldoBruto) * (1 + Number(form.cargasSociales) / 100)) / Number(form.horasMensuales) : null

  const guardar = async () => {
    if (!form) return
    const e: Record<string, string> = {}
    if (!form.nombre.trim()) e.nombre = 'Este campo es obligatorio'
    if (form.costoDirecto) {
      if (!(Number(form.costoHora) > 0)) e.costoHora = 'Debe ser mayor a cero'
    } else {
      if (form.sueldoBruto === '' || Number(form.sueldoBruto) < 0) e.sueldoBruto = 'No puede ser negativo'
      if (form.cargasSociales === '' || Number(form.cargasSociales) < 0) e.cargasSociales = 'No puede ser negativo'
      if (!(Number(form.horasMensuales) > 0)) e.horasMensuales = 'Las horas deben ser mayores a cero'
    }
    setErrores(e); setErrorForm(null)
    if (Object.keys(e).length) return

    const cuerpo = form.costoDirecto
      ? { nombre: form.nombre, costoDirecto: true, costoHora: Number(form.costoHora) }
      : {
          nombre: form.nombre, costoDirecto: false, sueldoBruto: Number(form.sueldoBruto),
          cargasSociales: Number(form.cargasSociales), horasMensuales: Number(form.horasMensuales),
        }
    try {
      if (form.id) await api.put(`/puestos/${form.id}`, cuerpo)
      else await api.post('/puestos', cuerpo)
      setAviso(form.id ? 'Puesto actualizado' : 'Puesto creado')
      setForm(null); cargar()
    } catch (err) {
      if (err instanceof ApiError) {
        setErrores(err.estado === 409 ? { nombre: err.message } : err.campos)
        setErrorForm(err.message)
      }
    }
  }

  const darDeBaja = async () => {
    if (!baja) return
    try { await api.delete(`/puestos/${baja.id}`); setAviso('Puesto dado de baja'); cargar() }
    catch (e) { if (e instanceof ApiError) setError(e.message) }
    setBaja(null)
  }

  return (
    <>
      <Titulo titulo="Mano de obra" subtitulo="Puestos de trabajo y su costo por hora"
        acciones={esAdmin && <Button variant="contained" onClick={() => abrir()}>+ Nuevo puesto</Button>} />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}
      {!esAdmin && (
        <Alert severity="info" sx={{ mb: 2 }}>Ves el costo hora de cada puesto. Los sueldos solo los ve el administrador de la empresa.</Alert>
      )}

      <Card>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Puesto</TableCell>
              {esAdmin && <TableCell align="right">Sueldo bruto mensual ($)</TableCell>}
              {esAdmin && <TableCell align="right">Cargas sociales</TableCell>}
              {esAdmin && <TableCell align="right">Horas mensuales</TableCell>}
              <TableCell align="right">Costo hora ($)</TableCell>
              {esAdmin && <TableCell align="center">Acciones</TableCell>}
            </TableRow>
          </TableHead>
          <TableBody>
            {lista.map((p) => (
              <TableRow key={p.id} hover>
                <TableCell sx={{ fontWeight: 600 }}>{p.nombre}</TableCell>
                {esAdmin && <TableCell align="right">{p.costoDirecto ? '—' : pesos(p.sueldoBruto)}</TableCell>}
                {esAdmin && <TableCell align="right">{p.costoDirecto ? '—' : `${numero(p.cargasSociales)} %`}</TableCell>}
                {esAdmin && <TableCell align="right">{p.costoDirecto ? '—' : numero(p.horasMensuales)}</TableCell>}
                <TableCell align="right" sx={{ fontWeight: 600 }}>{pesos(p.costoHora)}</TableCell>
                {esAdmin && (
                  <TableCell align="center">
                    <Tooltip title="Editar"><IconButton size="small" onClick={() => abrir(p)}><EditIcon fontSize="small" /></IconButton></Tooltip>
                    <Tooltip title="Dar de baja"><IconButton size="small" onClick={() => setBaja(p)}><DeleteIcon fontSize="small" /></IconButton></Tooltip>
                  </TableCell>
                )}
              </TableRow>
            ))}
            {!lista.length && (
              <TableRow><TableCell colSpan={6} align="center" sx={{ py: 4, color: 'text.secondary' }}>Todavía no hay puestos cargados.</TableCell></TableRow>
            )}
          </TableBody>
        </Table>
      </Card>
      <Typography sx={{ fontSize: 13, color: 'text.secondary', mt: 1.5 }}>
        Costo hora = sueldo bruto × (1 + cargas sociales) ÷ horas mensuales. Podés cargar el costo hora directamente si preferís.
      </Typography>

      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="sm">
        <DialogTitle>{form?.id ? 'Editar puesto' : 'Nuevo puesto'}</DialogTitle>
        {form && (
          <DialogContent sx={{ pt: '8px !important' }}>
            <TextField label="Puesto *" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })}
              error={!!errores.nombre} helperText={errores.nombre || ' '} />
            <FormControlLabel sx={{ mb: 1 }}
              control={<Checkbox checked={form.costoDirecto} onChange={(e) => setForm({ ...form, costoDirecto: e.target.checked })} />}
              label="Ingresar costo hora directamente" />
            {form.costoDirecto ? (
              <TextField label="Costo hora *" type="number" value={form.costoHora} onChange={(e) => setForm({ ...form, costoHora: e.target.value })}
                error={!!errores.costoHora} helperText={errores.costoHora || ' '}
                slotProps={{ input: { startAdornment: <InputAdornment position="start">$</InputAdornment> }, htmlInput: { min: 0, step: 'any' } }} />
            ) : (
              <>
                <TextField label="Sueldo bruto mensual *" type="number" value={form.sueldoBruto} onChange={(e) => setForm({ ...form, sueldoBruto: e.target.value })}
                  error={!!errores.sueldoBruto} helperText={errores.sueldoBruto || ' '}
                  slotProps={{ input: { startAdornment: <InputAdornment position="start">$</InputAdornment> }, htmlInput: { min: 0, step: 'any' } }} />
                <Box sx={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 2 }}>
                  <TextField label="Cargas sociales *" type="number" value={form.cargasSociales} onChange={(e) => setForm({ ...form, cargasSociales: e.target.value })}
                    error={!!errores.cargasSociales} helperText={errores.cargasSociales || ' '}
                    slotProps={{ input: { endAdornment: <InputAdornment position="end">%</InputAdornment> }, htmlInput: { min: 0, step: 'any' } }} />
                  <TextField label="Horas mensuales *" type="number" value={form.horasMensuales} onChange={(e) => setForm({ ...form, horasMensuales: e.target.value })}
                    error={!!errores.horasMensuales} helperText={errores.horasMensuales || ' '}
                    slotProps={{ htmlInput: { min: 0, step: 'any' } }} />
                </Box>
                <Typography variant="caption" color="text.secondary" component="p" sx={{ mt: -1.5, mb: 1.5 }}>
                  Cargas sociales: lo que paga la empresa además del sueldo bruto (contribuciones patronales, obra social y ART).
                  Suele estar entre 25 % y 35 %; consultalo con tu contador.
                </Typography>
                <Box sx={{ bgcolor: '#eef7f4', borderRadius: 2, px: 2, py: 1.5, mb: 1 }}>
                  <Typography sx={{ fontSize: 13, color: 'text.secondary' }}>Costo hora calculado</Typography>
                  <Typography sx={{ fontSize: 20, fontWeight: 700, color: 'primary.dark' }}>
                    {costoCalculado !== null ? `$ ${pesos(costoCalculado)}` : '—'}
                  </Typography>
                </Box>
              </>
            )}
            {errorForm && <Alert severity="error">{errorForm}</Alert>}
          </DialogContent>
        )}
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={guardar}>Guardar puesto</Button>
        </DialogActions>
      </Dialog>

      <Dialog open={!!baja} onClose={() => setBaja(null)}>
        <DialogTitle>¿Dar de baja "{baja?.nombre}"?</DialogTitle>
        <DialogContent><DialogContentText>El puesto deja de aparecer en la lista.</DialogContentText></DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setBaja(null)}>Cancelar</Button>
          <Button color="error" variant="contained" onClick={darDeBaja}>Dar de baja</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={3000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

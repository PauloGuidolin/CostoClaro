import {
  Alert, Box, Button, Card, CircularProgress, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle,
  IconButton, InputAdornment, MenuItem, Snackbar, Table, TableBody, TableCell, TableHead, TableRow, TextField, Tooltip,
  Typography,
} from '@mui/material'
import EditIcon from '@mui/icons-material/EditOutlined'
import DeleteIcon from '@mui/icons-material/DeleteOutlined'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { CategoriaGasto, Gasto, Opcion, ResumenGastos } from '../api/tipos'
import Titulo from '../components/Titulo'
import { numero, pesos } from '../utils/formato'

interface Formulario { id?: number; concepto: string; categoria: CategoriaGasto | ''; monto: string }

const MESES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre']
const nombreMes = (p: string) => { const [a, m] = p.split('-'); return `${MESES[Number(m) - 1]} ${a}` }
const mesActual = () => { const h = new Date(); return `${h.getFullYear()}-${String(h.getMonth() + 1).padStart(2, '0')}` }
const COLORES = ['#0E7C66', '#3FA58C', '#E0A030', '#B7791F', '#6C8EAD', '#9B7BB8', '#C0392B', '#8A9A96']

/** Historia #14: gastos fijos mensuales y tasa de gastos indirectos. */
export default function GastosFijos() {
  const [periodo, setPeriodo] = useState(mesActual())
  const [resumen, setResumen] = useState<ResumenGastos | null>(null)
  const [categorias, setCategorias] = useState<Opcion[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [form, setForm] = useState<Formulario | null>(null)
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [errorForm, setErrorForm] = useState<string | null>(null)
  const [eliminar, setEliminar] = useState<Gasto | null>(null)

  const cargar = (p = periodo) => api.get<ResumenGastos>(`/gastos?periodo=${p}`).then(setResumen).catch((e: ApiError) => setError(e.message))
  useEffect(() => { api.get<Opcion[]>('/gastos/categorias').then(setCategorias).catch(() => {}) }, [])
  useEffect(() => { setResumen(null); cargar(periodo) }, [periodo]) // eslint-disable-line react-hooks/exhaustive-deps

  const abrir = (g?: Gasto) => {
    setErrores({}); setErrorForm(null)
    setForm(g ? { id: g.id, concepto: g.concepto, categoria: g.categoria, monto: String(g.monto) } : { concepto: '', categoria: '', monto: '' })
  }

  const guardar = async () => {
    if (!form) return
    const e: Record<string, string> = {}
    if (!form.concepto.trim()) e.concepto = 'Este campo es obligatorio'
    if (!form.categoria) e.categoria = 'Este campo es obligatorio'
    if (!(Number(form.monto) > 0)) e.monto = 'El monto debe ser mayor a cero'
    setErrores(e); setErrorForm(null)
    if (Object.keys(e).length) return
    const cuerpo = { periodo, concepto: form.concepto, categoria: form.categoria, monto: Number(form.monto) }
    try {
      if (form.id) await api.put(`/gastos/${form.id}`, cuerpo)
      else await api.post('/gastos', cuerpo)
      setAviso(form.id ? 'Gasto actualizado' : 'Gasto agregado')
      setForm(null); cargar()
    } catch (err) {
      if (err instanceof ApiError) { setErrores(err.campos); setErrorForm(err.message) }
    }
  }

  const copiarAnterior = async () => {
    try {
      setResumen(await api.post<ResumenGastos>(`/gastos/copiar-mes-anterior?periodo=${periodo}`))
      setAviso('Se copiaron los gastos del mes anterior. Revisalos y ajustá los montos.')
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
  }

  const confirmarEliminar = async () => {
    if (!eliminar) return
    try { await api.delete(`/gastos/${eliminar.id}`); setAviso('Gasto eliminado'); cargar() }
    catch (e) { if (e instanceof ApiError) setError(e.message) }
    setEliminar(null)
  }

  return (
    <>
      <Titulo titulo="Gastos fijos" subtitulo="Gastos mensuales que no dependen de cuánto producís"
        acciones={
          <Box sx={{ display: 'flex', gap: 1.5, alignItems: 'center' }}>
            <TextField type="month" label="Mes" value={periodo} onChange={(e) => e.target.value && setPeriodo(e.target.value)}
              sx={{ width: 180 }} slotProps={{ inputLabel: { shrink: true } }} />
            <Button variant="contained" onClick={() => abrir()}>+ Nuevo gasto</Button>
          </Box>
        } />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}
      {!resumen && !error && <CircularProgress />}

      {resumen && resumen.gastos.length === 0 && (
        <Alert severity="info" sx={{ mb: 2 }}
          action={resumen.puedeCopiarAnterior && <Button color="inherit" size="small" onClick={copiarAnterior}>Copiar de {nombreMes(resumen.periodoAnterior)}</Button>}>
          No hay gastos cargados para {nombreMes(resumen.periodo)}.
          {resumen.puedeCopiarAnterior ? ' Podés copiar los del mes anterior y editarlos.' : ' Agregá el primero con "+ Nuevo gasto".'}
        </Alert>
      )}

      {resumen && resumen.gastos.length > 0 && (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '3fr 2fr' }, gap: 2, alignItems: 'start' }}>
          <Card>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Concepto</TableCell><TableCell>Categoría</TableCell>
                  <TableCell align="right">Monto mensual ($)</TableCell><TableCell align="center">Acciones</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {resumen.gastos.map((g) => (
                  <TableRow key={g.id} hover>
                    <TableCell sx={{ fontWeight: 600 }}>{g.concepto}</TableCell>
                    <TableCell>{g.categoriaDescripcion}</TableCell>
                    <TableCell align="right">{pesos(g.monto)}</TableCell>
                    <TableCell align="center">
                      <Tooltip title="Editar"><IconButton size="small" onClick={() => abrir(g)}><EditIcon fontSize="small" /></IconButton></Tooltip>
                      <Tooltip title="Eliminar"><IconButton size="small" onClick={() => setEliminar(g)}><DeleteIcon fontSize="small" /></IconButton></Tooltip>
                    </TableCell>
                  </TableRow>
                ))}
                <TableRow>
                  <TableCell colSpan={2} align="right" sx={{ fontWeight: 700 }}>Total mensual</TableCell>
                  <TableCell align="right" sx={{ fontWeight: 700, fontSize: 15 }}>$ {pesos(resumen.total)}</TableCell>
                  <TableCell />
                </TableRow>
              </TableBody>
            </Table>
          </Card>

          <Box sx={{ display: 'grid', gap: 2 }}>
            {/* Criterio 5: distribución por categoría */}
            <Card sx={{ p: 2 }}>
              <Typography variant="h6" sx={{ mb: 1.5 }}>Distribución</Typography>
              <Box sx={{ display: 'flex', height: 14, borderRadius: 7, overflow: 'hidden', mb: 1.5 }}>
                {resumen.porCategoria.map((c, i) => (
                  <Tooltip key={c.categoria} title={`${c.descripcion}: ${numero(c.porcentaje)} %`}>
                    <Box sx={{ width: `${c.porcentaje}%`, bgcolor: COLORES[i % COLORES.length] }} />
                  </Tooltip>
                ))}
              </Box>
              {resumen.porCategoria.map((c, i) => (
                <Box key={c.categoria} sx={{ display: 'flex', alignItems: 'center', gap: 1, py: 0.4 }}>
                  <Box sx={{ width: 10, height: 10, borderRadius: '50%', bgcolor: COLORES[i % COLORES.length] }} />
                  <Typography sx={{ fontSize: 14, flex: 1 }}>{c.descripcion}</Typography>
                  <Typography sx={{ fontSize: 14, color: 'text.secondary' }}>$ {pesos(c.monto)}</Typography>
                  <Typography sx={{ fontSize: 14, fontWeight: 600, width: 56, textAlign: 'right' }}>{numero(c.porcentaje)} %</Typography>
                </Box>
              ))}
            </Card>

            {/* Criterio 4: tasa de gastos indirectos */}
            <Card sx={{ p: 2, bgcolor: '#eef7f4' }}>
              <Typography sx={{ fontSize: 13, color: 'text.secondary' }}>Tasa de gastos indirectos</Typography>
              {resumen.tasa !== null ? (
                <>
                  <Typography sx={{ fontSize: 24, fontWeight: 700, color: 'primary.dark' }}>$ {pesos(resumen.tasa)} por hora de MO</Typography>
                  <Typography sx={{ fontSize: 13, color: 'text.secondary' }}>
                    $ {pesos(resumen.total)} ÷ {numero(resumen.horasMoMes)} h mensuales (definidas en Mi empresa)
                  </Typography>
                </>
              ) : (
                <Typography sx={{ fontSize: 14 }}>
                  Tu empresa prorratea por unidades producidas: la parte de indirectos se calcula en cada producto.
                </Typography>
              )}
            </Card>
          </Box>
        </Box>
      )}

      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="xs">
        <DialogTitle>{form?.id ? 'Editar gasto' : `Nuevo gasto · ${nombreMes(periodo)}`}</DialogTitle>
        {form && (
          <DialogContent sx={{ pt: '8px !important' }}>
            <TextField label="Concepto *" value={form.concepto} onChange={(e) => setForm({ ...form, concepto: e.target.value })}
              error={!!errores.concepto} helperText={errores.concepto || ' '} />
            <TextField select label="Categoría *" value={form.categoria} onChange={(e) => setForm({ ...form, categoria: e.target.value as CategoriaGasto })}
              error={!!errores.categoria} helperText={errores.categoria || ' '}>
              {categorias.map((c) => <MenuItem key={c.valor} value={c.valor}>{c.descripcion}</MenuItem>)}
            </TextField>
            <TextField label="Monto mensual *" type="number" value={form.monto} onChange={(e) => setForm({ ...form, monto: e.target.value })}
              error={!!errores.monto} helperText={errores.monto || ' '}
              slotProps={{ input: { startAdornment: <InputAdornment position="start">$</InputAdornment> }, htmlInput: { min: 0, step: 'any' } }} />
            {errorForm && <Alert severity="error">{errorForm}</Alert>}
          </DialogContent>
        )}
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={guardar}>Guardar</Button>
        </DialogActions>
      </Dialog>

      <Dialog open={!!eliminar} onClose={() => setEliminar(null)}>
        <DialogTitle>¿Eliminar "{eliminar?.concepto}"?</DialogTitle>
        <DialogContent><DialogContentText>Se quita de los gastos de {nombreMes(periodo)}.</DialogContentText></DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setEliminar(null)}>Cancelar</Button>
          <Button color="error" variant="contained" onClick={confirmarEliminar}>Eliminar</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={4000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

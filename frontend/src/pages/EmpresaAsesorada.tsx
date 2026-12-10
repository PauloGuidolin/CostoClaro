import {
  Alert, Box, Button, Card, CardContent, Chip, Dialog, DialogActions, DialogContent, DialogTitle, MenuItem, Snackbar, Tab,
  Table, TableBody, TableCell, TableHead, TableRow, Tabs, TextField, Typography,
} from '@mui/material'
import { useEffect, useState } from 'react'
import { useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type { AccesoEmpresa, Observacion, ProductoFila, TemaObservacion } from '../api/tipos'
import ListaObservaciones from '../components/ListaObservaciones'
import Titulo from '../components/Titulo'
import { fecha, pesos } from '../utils/formato'
import Reportes from './Reportes'

const TEMAS: [TemaObservacion, string][] = [
  ['COSTOS', 'Costos'], ['PROCESO', 'Proceso y mermas'], ['ENERGIA', 'Energía'], ['CALIDAD', 'Calidad'], ['OTRO', 'Otro'],
]

/** Historia #29, criterios 2 y 3: consulta de una empresa en modo solo lectura y nuevas observaciones. */
export default function EmpresaAsesorada() {
  const { empresaId } = useParams()
  const navegar = useNavigate()
  const [parametros, setParametros] = useSearchParams()
  const pestana = parametros.get('ver') ?? 'productos'
  const base = `/asesor/empresas/${empresaId}`

  const [empresa, setEmpresa] = useState<AccesoEmpresa | null>(null)
  const [productos, setProductos] = useState<ProductoFila[]>([])
  const [observaciones, setObservaciones] = useState<Observacion[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [form, setForm] = useState<{ productoId: number | ''; tema: TemaObservacion; texto: string } | null>(null)
  const [errorTexto, setErrorTexto] = useState<string | null>(null)

  const cargarObservaciones = () => api.get<Observacion[]>(`${base}/observaciones`).then(setObservaciones).catch(() => {})
  useEffect(() => {
    api.get<AccesoEmpresa>(base).then(setEmpresa).catch((e: ApiError) => setError(e.message))
    api.get<ProductoFila[]>(`${base}/productos`).then(setProductos).catch(() => {})
    cargarObservaciones()
  }, [base])

  const enviar = async () => {
    if (!form) return
    if (!form.texto.trim()) { setErrorTexto('Escribí la observación'); return }
    try {
      await api.post(`${base}/observaciones`, { ...form, productoId: form.productoId === '' ? null : form.productoId })
      setAviso('Observación enviada: la empresa recibió una alerta')
      setForm(null); cargarObservaciones()
    } catch (e) { if (e instanceof ApiError) setErrorTexto(e.campos.texto ?? e.message) }
  }

  if (error) {
    return (
      <>
        <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>
        <Button onClick={() => navegar('/asesor/empresas')}>Volver a Mis empresas</Button>
      </>
    )
  }
  if (!empresa) return null

  const terminados = productos.filter((p) => p.tipo === 'TERMINADO')

  return (
    <>
      <Titulo titulo={empresa.razonSocial}
        subtitulo={`${empresa.rubro} · ${empresa.alcance} · Acceso hasta el ${fecha(empresa.vigencia)}`}
        acciones={
          <Box sx={{ display: 'flex', gap: 1 }}>
            <Button onClick={() => navegar('/asesor/empresas')}>Volver</Button>
            <Button variant="contained" sx={{ whiteSpace: 'nowrap' }} onClick={() => { setErrorTexto(null); setForm({ productoId: '', tema: 'COSTOS', texto: '' }) }}>
              + Nueva observación
            </Button>
          </Box>
        } />
      <Alert severity="info" sx={{ mb: 2 }}>
        Estás viendo la información en modo solo lectura.
        {!empresa.incluyeGastos && ' La empresa no compartió el detalle de sus gastos fijos ni de su mano de obra.'}
      </Alert>

      <Tabs value={pestana} onChange={(_, v) => setParametros({ ver: v })} sx={{ mb: 2 }}>
        <Tab value="productos" label={`Productos (${productos.length})`} />
        <Tab value="reportes" label="Reportes" />
        <Tab value="observaciones" label={`Mis observaciones (${observaciones.length})`} />
      </Tabs>

      {pestana === 'productos' && (
        <Card>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Producto</TableCell><TableCell>Categoría</TableCell><TableCell>Presentación</TableCell>
                <TableCell align="right">Costo unitario</TableCell><TableCell align="right">Precio s/IVA</TableCell>
                <TableCell align="right">Margen real</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {productos.map((p) => (
                <TableRow key={p.id} hover sx={{ cursor: 'pointer' }} onClick={() => navegar(`/asesor/empresas/${empresaId}/productos/${p.id}`)}>
                  <TableCell>
                    <Typography variant="body2" sx={{ fontWeight: 600 }}>{p.nombre}</Typography>
                    {p.tipo === 'SEMIELABORADO' && <Typography variant="caption" color="text.secondary">Semielaborado</Typography>}
                  </TableCell>
                  <TableCell>{p.categoria}</TableCell>
                  <TableCell>{p.presentacion ?? '—'}</TableCell>
                  <TableCell align="right">{p.costoUnitario == null ? '—' : `$ ${pesos(p.costoUnitario)}`}</TableCell>
                  <TableCell align="right">{p.precioVenta == null ? '—' : `$ ${pesos(p.precioVenta)}`}</TableCell>
                  <TableCell align="right">
                    {p.margenReal == null ? '—' : (
                      <Chip size="small" variant="outlined" color={p.estadoMargen === 'BAJO_MINIMO' ? 'error' : 'success'}
                        label={`${p.margenReal.toLocaleString('es-AR', { maximumFractionDigits: 1 })} %`} />
                    )}
                  </TableCell>
                </TableRow>
              ))}
              {!productos.length && (
                <TableRow><TableCell colSpan={6} align="center" sx={{ py: 4, color: 'text.secondary' }}>No hay productos dentro del alcance compartido.</TableCell></TableRow>
              )}
            </TableBody>
          </Table>
        </Card>
      )}

      {pestana === 'reportes' && <Reportes base={base} sinGastos={!empresa.incluyeGastos} embebido />}

      {pestana === 'observaciones' && (
        <Card><CardContent><ListaObservaciones lista={observaciones} /></CardContent></Card>
      )}

      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="sm">
        <DialogTitle>Nueva observación para {empresa.razonSocial}</DialogTitle>
        {form && (
          <DialogContent sx={{ pt: '8px !important' }}>
            <TextField select label="Producto" value={form.productoId}
              onChange={(e) => setForm({ ...form, productoId: e.target.value === '' ? '' : Number(e.target.value) })}
              slotProps={{ inputLabel: { shrink: true }, select: { displayEmpty: true } }} helperText=" ">
              <MenuItem value="">Observación general (sin producto)</MenuItem>
              {terminados.map((p) => <MenuItem key={p.id} value={p.id}>{p.nombre}</MenuItem>)}
            </TextField>
            <TextField select label="Tema" value={form.tema} onChange={(e) => setForm({ ...form, tema: e.target.value as TemaObservacion })} helperText=" ">
              {TEMAS.map(([v, t]) => <MenuItem key={v} value={v}>{t}</MenuItem>)}
            </TextField>
            <TextField label="Observación *" multiline minRows={4} value={form.texto}
              onChange={(e) => setForm({ ...form, texto: e.target.value })} placeholder="Ej.: La merma de proceso es alta para el rubro. Sugerimos revisar…"
              error={!!errorTexto} helperText={errorTexto || `${form.texto.length}/2000`} slotProps={{ htmlInput: { maxLength: 2000 } }} />
          </DialogContent>
        )}
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={enviar}>Enviar observación</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={4000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

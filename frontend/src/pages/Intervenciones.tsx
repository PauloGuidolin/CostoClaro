import {
  Alert, Box, Button, Card, Checkbox, Chip, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle,
  FormControlLabel, FormGroup, FormHelperText, MenuItem, Snackbar, TextField, Typography,
} from '@mui/material'
import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type { DetalleIntervencion as Detalle, IntervencionFila, MisEmpresas, ProductoFila, TipoIntervencion } from '../api/tipos'
import DetalleIntervencion, { ESTADO_INTERVENCION } from '../components/DetalleIntervencion'
import Titulo from '../components/Titulo'
import { hoyIso } from '../utils/formato'

const TIPOS: [TipoIntervencion, string][] = [
  ['PROCESO', 'Mejora de proceso (Kaizen)'], ['ENERGIA', 'Eficiencia energética'], ['COSTOS', 'Costos'], ['CALIDAD', 'Calidad'], ['OTRO', 'Otro'],
]

interface Formulario {
  id?: number; empresaId: number | ''; titulo: string; tipo: TipoIntervencion; productoIds: number[]
  descripcion: string; fechaInicio: string; fechaFin: string
}

/**
 * Historia #32: intervenciones e impacto. El asesor las registra y edita ({@code modo="asesor"}); el administrador de la
 * empresa las ve en modo lectura ({@code modo="empresa"}, criterio 6).
 */
export default function Intervenciones({ modo }: { modo: 'asesor' | 'empresa' }) {
  const asesor = modo === 'asesor'
  const raiz = asesor ? '/asesor/intervenciones' : '/intervenciones'
  const [parametros, setParametros] = useSearchParams()
  const seleccion = parametros.get('id') ? Number(parametros.get('id')) : null

  const [lista, setLista] = useState<IntervencionFila[]>([])
  const [detalle, setDetalle] = useState<Detalle | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [errorDetalle, setErrorDetalle] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [empresas, setEmpresas] = useState<MisEmpresas['lista']>([])
  const [productos, setProductos] = useState<ProductoFila[]>([])
  const [form, setForm] = useState<Formulario | null>(null)
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [errorForm, setErrorForm] = useState<string | null>(null)
  const [eliminar, setEliminar] = useState<IntervencionFila | null>(null)

  const cargar = () => api.get<IntervencionFila[]>(raiz).then((l) => {
    setLista(l)
    if (!seleccion && l.length) setParametros({ id: String(l[0].id) }, { replace: true })
  }).catch((e: ApiError) => setError(e.message))

  useEffect(() => {
    cargar()
    if (asesor) api.get<MisEmpresas>('/asesor/empresas').then((d) => setEmpresas(d.lista)).catch(() => {})
  }, [raiz])

  useEffect(() => {
    if (!seleccion) { setDetalle(null); return }
    setErrorDetalle(null)
    api.get<Detalle>(`${raiz}/${seleccion}`).then(setDetalle).catch((e: ApiError) => { setDetalle(null); setErrorDetalle(e.message) })
  }, [seleccion, raiz])

  useEffect(() => {
    if (!form || form.empresaId === '') { setProductos([]); return }
    api.get<ProductoFila[]>(`/asesor/empresas/${form.empresaId}/productos`)
      .then((l) => setProductos(l.filter((p) => p.tipo === 'TERMINADO' && p.estado === 'ACTIVO'))).catch(() => setProductos([]))
  }, [form?.empresaId])

  const nueva = () => {
    setErrores({}); setErrorForm(null)
    setForm({ empresaId: empresas[0]?.empresaId ?? '', titulo: '', tipo: 'PROCESO', productoIds: [], descripcion: '', fechaInicio: hoyIso(), fechaFin: hoyIso() })
  }

  const editar = () => {
    if (!detalle) return
    const i = detalle.intervencion
    setErrores({}); setErrorForm(null)
    setForm({ id: i.id, empresaId: i.empresaId, titulo: i.titulo, tipo: i.tipo, productoIds: detalle.productos.map((p) => p.productoId),
      descripcion: detalle.descripcion ?? '', fechaInicio: i.fechaInicio, fechaFin: i.fechaFin })
  }

  const guardar = async () => {
    if (!form) return
    const faltan: Record<string, string> = {}
    if (form.empresaId === '') faltan.empresaId = 'Elegí una empresa'
    if (!form.titulo.trim()) faltan.titulo = 'Este campo es obligatorio'
    if (!form.productoIds.length) faltan.productoIds = 'Elegí al menos un producto'
    if (Object.keys(faltan).length) { setErrores(faltan); return }
    setErrores({}); setErrorForm(null)
    try {
      const d = form.id
        ? await api.put<Detalle>(`/asesor/intervenciones/${form.id}`, form)
        : await api.post<Detalle>(`/asesor/empresas/${form.empresaId}/intervenciones`, form)
      setAviso(form.id ? 'Intervención actualizada' : 'Intervención creada: se guardó la línea de base de los productos')
      setForm(null); setDetalle(d); cargar()
      setParametros({ id: String(d.intervencion.id) })
    } catch (e) {
      if (e instanceof ApiError) { setErrores(e.campos); setErrorForm(e.message) }
    }
  }

  const confirmarEliminar = async () => {
    if (!eliminar) return
    try {
      await api.delete(`/asesor/intervenciones/${eliminar.id}`)
      setAviso('Intervención eliminada'); setParametros({}); setDetalle(null); cargar()
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
    setEliminar(null)
  }

  const exportar = () => {
    if (!detalle) return
    api.descargar(`${raiz}/${detalle.intervencion.id}/pdf`, `informe-de-impacto-${detalle.intervencion.id}.pdf`)
      .catch((e: ApiError) => setError(e.message))
  }

  const alternarProducto = (id: number) => {
    if (!form) return
    setForm({ ...form, productoIds: form.productoIds.includes(id) ? form.productoIds.filter((x) => x !== id) : [...form.productoIds, id] })
  }

  return (
    <>
      <Titulo titulo="Intervenciones"
        subtitulo={asesor ? 'Asistencias técnicas y su impacto medido' : 'Asistencias técnicas del INTI en tu empresa y sus resultados'}
        acciones={asesor && <Button variant="contained" onClick={nueva} disabled={!empresas.length}>+ Nueva intervención</Button>} />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}
      {asesor && !empresas.length && (
        <Alert severity="info" sx={{ mb: 2 }}>Para registrar una intervención, una empresa te tiene que compartir sus costos.</Alert>
      )}

      {!lista.length ? (
        <Card sx={{ p: 4, textAlign: 'center', color: 'text.secondary' }}>
          {asesor ? 'Todavía no registraste intervenciones.' : 'El INTI todavía no registró intervenciones en tu empresa.'}
        </Card>
      ) : (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: 'minmax(0, 1fr)', lg: 'minmax(0, 1fr) 300px' }, gap: 2, alignItems: 'start' }}>
          <Box sx={{ minWidth: 0 }}>
            {errorDetalle && <Alert severity="warning">{errorDetalle}</Alert>}
            {detalle && (
              <DetalleIntervencion detalle={detalle} alExportar={exportar}
                acciones={asesor && detalle.editable && (
                  <>
                    <Button size="small" onClick={editar}>Editar</Button>
                    <Button size="small" color="error" onClick={() => setEliminar(detalle.intervencion)}>Eliminar</Button>
                  </>
                )} />
            )}
          </Box>
          <Card>
            <Typography variant="subtitle2" sx={{ px: 2, pt: 1.5, pb: 1 }}>{asesor ? 'Mis intervenciones' : 'Intervenciones'}</Typography>
            {lista.map((i) => {
              const e = ESTADO_INTERVENCION[i.estado]
              return (
                <Box key={i.id} onClick={() => setParametros({ id: String(i.id) })}
                  sx={{ px: 2, py: 1.25, cursor: 'pointer', borderTop: 1, borderColor: 'divider',
                    bgcolor: i.id === seleccion ? 'action.selected' : 'transparent', '&:hover': { bgcolor: 'action.hover' } }}>
                  <Box sx={{ display: 'flex', gap: 1, alignItems: 'center' }}>
                    <Typography variant="body2" sx={{ fontWeight: 600, flex: 1 }}>{i.titulo}</Typography>
                    <Chip size="small" variant="outlined" label={e.texto} color={e.color} />
                  </Box>
                  <Typography variant="caption" color="text.secondary">{asesor ? i.empresa : i.asesor} · {i.tipoDescripcion}</Typography>
                </Box>
              )
            })}
          </Card>
        </Box>
      )}

      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="sm">
        <DialogTitle>{form?.id ? 'Editar intervención' : 'Nueva intervención'}</DialogTitle>
        {form && (
          <DialogContent sx={{ pt: '8px !important' }}>
            <TextField select label="Empresa" value={form.empresaId} disabled={!!form.id}
              onChange={(e) => setForm({ ...form, empresaId: Number(e.target.value), productoIds: [] })}
              error={!!errores.empresaId} helperText={errores.empresaId || ' '}>
              {empresas.map((e) => <MenuItem key={e.empresaId} value={e.empresaId}>{e.razonSocial}</MenuItem>)}
            </TextField>
            <TextField label="Título *" value={form.titulo} onChange={(e) => setForm({ ...form, titulo: e.target.value })}
              placeholder="Ej.: Optimización del pelado químico" error={!!errores.titulo} helperText={errores.titulo || ' '} />
            <TextField select label="Tipo" value={form.tipo} onChange={(e) => setForm({ ...form, tipo: e.target.value as TipoIntervencion })} helperText=" ">
              {TIPOS.map(([v, t]) => <MenuItem key={v} value={v}>{t}</MenuItem>)}
            </TextField>
            <Typography variant="body2" sx={{ fontWeight: 600 }}>Productos involucrados *</Typography>
            <FormGroup sx={{ mb: 0.5, maxHeight: 160, overflowY: 'auto' }}>
              {productos.map((p) => (
                <FormControlLabel key={p.id} label={p.nombre}
                  control={<Checkbox size="small" checked={form.productoIds.includes(p.id)} onChange={() => alternarProducto(p.id)} />} />
              ))}
              {!productos.length && <Typography variant="body2" color="text.secondary">La empresa no tiene productos activos en el alcance compartido.</Typography>}
            </FormGroup>
            <FormHelperText error={!!errores.productoIds} sx={{ mb: 1.5 }}>
              {errores.productoIds || 'Al guardar se registra la línea de base de cada producto a la fecha de inicio.'}
            </FormHelperText>
            <Box sx={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 2 }}>
              <TextField type="date" label="Inicio" value={form.fechaInicio} onChange={(e) => setForm({ ...form, fechaInicio: e.target.value })}
                slotProps={{ inputLabel: { shrink: true } }} error={!!errores.fechaInicio} helperText={errores.fechaInicio || ' '} />
              <TextField type="date" label="Fin" value={form.fechaFin} onChange={(e) => setForm({ ...form, fechaFin: e.target.value })}
                slotProps={{ inputLabel: { shrink: true }, htmlInput: { min: form.fechaInicio } }} error={!!errores.fechaFin} helperText={errores.fechaFin || ' '} />
            </Box>
            <TextField label="Descripción" multiline minRows={3} value={form.descripcion}
              onChange={(e) => setForm({ ...form, descripcion: e.target.value })} error={!!errores.descripcion} helperText={errores.descripcion || ' '} />
            {errorForm && <Alert severity="error">{errorForm}</Alert>}
          </DialogContent>
        )}
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={guardar}>Guardar</Button>
        </DialogActions>
      </Dialog>

      <Dialog open={!!eliminar} onClose={() => setEliminar(null)}>
        <DialogTitle>¿Eliminar "{eliminar?.titulo}"?</DialogTitle>
        <DialogContent><DialogContentText>Se borran la intervención y su línea de base. No se puede deshacer.</DialogContentText></DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setEliminar(null)}>Cancelar</Button>
          <Button variant="contained" color="error" onClick={confirmarEliminar}>Eliminar</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={4000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

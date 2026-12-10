import {
  Alert, Box, Button, Card, CardActionArea, CardContent, CircularProgress, MenuItem, Table, TableBody, TableCell,
  TableHead, TableRow, TextField, Typography,
} from '@mui/material'
import PdfIcon from '@mui/icons-material/PictureAsPdfOutlined'
import ExcelIcon from '@mui/icons-material/GridOnOutlined'
import { useEffect, useMemo, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { Categoria, ProductoFila, Reporte, TipoColumna, TipoReporte } from '../api/tipos'
import GraficoReporte from '../components/GraficoReporte'
import Titulo from '../components/Titulo'

const REPORTES: { tipo: TipoReporte; titulo: string; texto: string }[] = [
  { tipo: 'COSTOS', titulo: 'Costos por producto', texto: 'Cuánto cuesta cada producto y de qué se compone ese costo.' },
  { tipo: 'RENTABILIDAD', titulo: 'Ranking de rentabilidad', texto: 'Tus productos ordenados del que más deja al que menos.' },
  { tipo: 'EVOLUCION', titulo: 'Evolución de costos', texto: 'Cómo cambió el costo de un producto mes a mes.' },
  { tipo: 'EQUILIBRIO', titulo: 'Punto de equilibrio', texto: 'Cuántas unidades vender por mes para cubrir los gastos fijos.' },
  { tipo: 'INSUMOS', titulo: 'Variación de precios de insumos', texto: 'Qué insumos y envases aumentaron en el período.' },
  { tipo: 'GASTOS', titulo: 'Gastos fijos', texto: 'Tus gastos fijos por categoría y por mes.' },
]

const USA_PERIODO: TipoReporte[] = ['EVOLUCION', 'INSUMOS', 'GASTOS']
const USA_CATEGORIA: TipoReporte[] = ['COSTOS', 'RENTABILIDAD', 'EQUILIBRIO']

const mesActual = () => new Date().toISOString().slice(0, 7)
const restarMeses = (p: string, n: number) => {
  const [a, m] = p.split('-').map(Number)
  const d = new Date(a, m - 1 - n, 1)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

const celda = (v: string | number | null, tipo: TipoColumna) => {
  if (v == null) return '—'
  if (typeof v === 'string') return v
  if (tipo === 'PESOS') return `$ ${v.toLocaleString('es-AR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
  if (tipo === 'PORCENTAJE') return `${v.toLocaleString('es-AR', { maximumFractionDigits: 1 })} %`
  return v.toLocaleString('es-AR', { maximumFractionDigits: 2 })
}

/** Historia #27: reportes con filtros, vista previa y exportación a PDF y Excel. */
/** {@code base} permite usar la página como asesor (historia #29): las llamadas van a {@code /asesor/empresas/:id/...}. */
export default function Reportes({ base = '', sinGastos = false, embebido = false }: { base?: string; sinGastos?: boolean; embebido?: boolean }) {
  const [tipo, setTipo] = useState<TipoReporte>('COSTOS')
  const [desde, setDesde] = useState(restarMeses(mesActual(), 5))
  const [hasta, setHasta] = useState(mesActual())
  const [categoriaId, setCategoriaId] = useState<number | ''>('')
  const [productoId, setProductoId] = useState<number | ''>('')
  const [categoriaInsumo, setCategoriaInsumo] = useState('')
  const [mezcla, setMezcla] = useState<Record<number, string>>({})

  const [categorias, setCategorias] = useState<Categoria[]>([])
  const [productos, setProductos] = useState<ProductoFila[]>([])
  const [categoriasInsumo, setCategoriasInsumo] = useState<string[]>([])
  const [reporte, setReporte] = useState<Reporte | null>(null)
  const [cargando, setCargando] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api.get<Categoria[]>(`${base}/categorias`).then(setCategorias).catch(() => {})
    api.get<ProductoFila[]>(`${base}/productos`).then((l) => setProductos(l.filter((p) => p.tipo === 'TERMINADO' && p.estado === 'ACTIVO'))).catch(() => {})
    api.get<string[]>(`${base}/insumos/categorias`).then(setCategoriasInsumo).catch(() => {})
  }, [base])

  const productosMezcla = useMemo(
    () => productos.filter((p) => p.precioVenta != null && (categoriaId === '' || p.categoriaId === categoriaId)),
    [productos, categoriaId])

  const consulta = useMemo(() => {
    const q = new URLSearchParams()
    if (USA_PERIODO.includes(tipo)) { q.set('desde', desde); q.set('hasta', hasta) }
    if (USA_CATEGORIA.includes(tipo) && categoriaId !== '') q.set('categoriaId', String(categoriaId))
    if (tipo === 'EVOLUCION' && productoId !== '') q.set('productoId', String(productoId))
    if (tipo === 'INSUMOS' && categoriaInsumo) q.set('categoriaInsumo', categoriaInsumo)
    if (tipo === 'EQUILIBRIO') {
      const partes = Object.entries(mezcla).filter(([, v]) => v.trim() !== '' && Number(v.replace(',', '.')) > 0)
        .map(([id, v]) => `${id}:${Number(v.replace(',', '.'))}`)
      if (partes.length) q.set('mezcla', partes.join(','))
    }
    return q.toString()
  }, [tipo, desde, hasta, categoriaId, productoId, categoriaInsumo, mezcla])

  useEffect(() => {
    setCargando(true); setError(null)
    const t = setTimeout(() => {
      api.get<Reporte>(`${base}/reportes/${tipo}?${consulta}`)
        .then(setReporte)
        .catch((e: ApiError) => { setError(e.message); setReporte(null) })
        .finally(() => setCargando(false))
    }, 300)
    return () => clearTimeout(t)
  }, [tipo, consulta])

  const descargar = (formato: 'pdf' | 'excel') =>
    api.descargar(`${base}/reportes/${tipo}/${formato}?${consulta}`, `reporte-${tipo.toLowerCase()}.${formato === 'excel' ? 'xlsx' : 'pdf'}`)
      .catch((e: ApiError) => setError(e.message))

  const sumaMezcla = Object.values(mezcla).reduce((a, v) => a + (Number(v.replace(',', '.')) || 0), 0)

  return (
    <>
      {!embebido && <Titulo titulo="Reportes" subtitulo="Elegí un reporte, ajustá los filtros y descargalo en PDF o Excel" />}

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(3, 1fr)' }, gap: 1.5, mb: 2.5 }}>
        {REPORTES.filter((r) => !sinGastos || (r.tipo !== 'GASTOS' && r.tipo !== 'EQUILIBRIO')).map((r) => (
          <Card key={r.tipo} variant="outlined"
            sx={{ borderColor: tipo === r.tipo ? 'primary.main' : 'divider', borderWidth: tipo === r.tipo ? 2 : 1 }}>
            <CardActionArea onClick={() => setTipo(r.tipo)} sx={{ height: '100%' }}>
              <CardContent sx={{ py: 1.5 }}>
                <Typography sx={{ fontWeight: 700, color: tipo === r.tipo ? 'primary.main' : 'text.primary' }}>{r.titulo}</Typography>
                <Typography variant="body2" color="text.secondary">{r.texto}</Typography>
              </CardContent>
            </CardActionArea>
          </Card>
        ))}
      </Box>

      <Card sx={{ mb: 2 }}>
        <CardContent sx={{ display: 'flex', gap: 2, flexWrap: 'wrap', alignItems: 'center' }}>
          {USA_PERIODO.includes(tipo) && (
            <>
              <TextField size="small" fullWidth={false} type="month" label="Desde" value={desde}
                onChange={(e) => setDesde(e.target.value)} slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: hasta } }} />
              <TextField size="small" fullWidth={false} type="month" label="Hasta" value={hasta}
                onChange={(e) => setHasta(e.target.value)} slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: mesActual() } }} />
            </>
          )}
          {USA_CATEGORIA.includes(tipo) && (
            <TextField select size="small" fullWidth={false} sx={{ minWidth: 220 }} label="Categoría" value={categoriaId}
              slotProps={{ inputLabel: { shrink: true }, select: { displayEmpty: true } }}
              onChange={(e) => { setCategoriaId(e.target.value === '' ? '' : Number(e.target.value)); setMezcla({}) }}>
              <MenuItem value="">Todas</MenuItem>
              {categorias.map((c) => <MenuItem key={c.id} value={c.id}>{c.nombre}</MenuItem>)}
            </TextField>
          )}
          {tipo === 'EVOLUCION' && (
            <TextField select size="small" fullWidth={false} sx={{ minWidth: 280 }} label="Producto"
              value={productoId === '' ? (productos[0]?.id ?? '') : productoId}
              onChange={(e) => setProductoId(Number(e.target.value))}>
              {productos.map((p) => <MenuItem key={p.id} value={p.id}>{p.nombre}</MenuItem>)}
            </TextField>
          )}
          {tipo === 'INSUMOS' && (
            <TextField select size="small" fullWidth={false} sx={{ minWidth: 220 }} label="Categoría de insumo" value={categoriaInsumo}
              slotProps={{ inputLabel: { shrink: true }, select: { displayEmpty: true } }}
              onChange={(e) => setCategoriaInsumo(e.target.value)}>
              <MenuItem value="">Todas</MenuItem>
              {categoriasInsumo.map((c) => <MenuItem key={c} value={c}>{c}</MenuItem>)}
            </TextField>
          )}
          <Box sx={{ flex: 1 }} />
          <Button variant="outlined" startIcon={<ExcelIcon />} onClick={() => descargar('excel')} disabled={!reporte}>Excel</Button>
          <Button variant="outlined" startIcon={<PdfIcon />} onClick={() => descargar('pdf')} disabled={!reporte}>PDF</Button>
        </CardContent>

        {tipo === 'EQUILIBRIO' && productosMezcla.length > 0 && (
          <CardContent sx={{ pt: 0 }}>
            <Typography variant="subtitle2">Mezcla de ventas (opcional)</Typography>
            <Typography variant="body2" color="text.secondary" sx={{ mb: 1.5 }}>
              ¿Qué porcentaje de tus ventas es cada producto? Si lo dejás vacío se supone que se venden en partes iguales.
            </Typography>
            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: 'repeat(3, 1fr)' }, gap: 1.5 }}>
              {productosMezcla.map((p) => (
                <TextField key={p.id} size="small" label={p.nombre} value={mezcla[p.id] ?? ''} placeholder="0"
                  onChange={(e) => setMezcla({ ...mezcla, [p.id]: e.target.value.replace(/[^0-9.,]/g, '') })}
                  slotProps={{ inputLabel: { shrink: true }, input: { endAdornment: <Typography color="text.secondary">%</Typography> } }} />
              ))}
            </Box>
            {sumaMezcla > 0 && Math.abs(sumaMezcla - 100) > 0.01 && (
              <Typography variant="caption" color="text.secondary">
                Los porcentajes suman {sumaMezcla.toLocaleString('es-AR')} %: se toman como proporción (no hace falta que sumen 100).
              </Typography>
            )}
          </CardContent>
        )}
      </Card>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      {reporte && (
        <Card sx={{ opacity: cargando ? 0.6 : 1, transition: 'opacity .2s' }}>
          <CardContent>
            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
              <Typography variant="h6">{reporte.titulo}</Typography>
              {cargando && <CircularProgress size={16} />}
            </Box>
            <Typography color="text.secondary" sx={{ mb: 2 }}>{reporte.subtitulo}</Typography>

            {reporte.indicadores.length > 0 && (
              <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: `repeat(${reporte.indicadores.length}, 1fr)` }, gap: 1.5, mb: 3 }}>
                {reporte.indicadores.map((i) => (
                  <Box key={i.titulo} sx={{ bgcolor: 'action.hover', borderRadius: 1.5, p: 1.5 }}>
                    <Typography variant="body2" color="text.secondary">{i.titulo}</Typography>
                    <Typography variant="h6" sx={{ fontWeight: 700 }}>{i.valor}</Typography>
                  </Box>
                ))}
              </Box>
            )}

            {reporte.grafico && reporte.grafico.etiquetas.length > 0 && (
              <Box sx={{ mb: 3 }}><GraficoReporte grafico={reporte.grafico} /></Box>
            )}

            <Box sx={{ overflowX: 'auto' }}>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    {reporte.columnas.map((c) => (
                      <TableCell key={c.titulo} align={c.tipo === 'TEXTO' ? 'left' : 'right'} sx={{ whiteSpace: 'nowrap' }}>{c.titulo}</TableCell>
                    ))}
                  </TableRow>
                </TableHead>
                <TableBody>
                  {reporte.filas.map((f, i) => {
                    const total = reporte.filasTotal.includes(i)
                    return (
                      <TableRow key={i} hover>
                        {f.map((v, k) => {
                          const col = reporte.columnas[k]
                          const bajo = v === 'Bajo mínimo' || v === 'No alcanza'
                          return (
                            <TableCell key={k} align={col.tipo === 'TEXTO' ? 'left' : 'right'}
                              sx={{ fontWeight: total || k === (col.titulo === '#' ? 1 : 0) ? 600 : 400, whiteSpace: col.tipo === 'TEXTO' ? 'normal' : 'nowrap', minWidth: col.tipo === 'TEXTO' && k <= 1 && col.titulo !== '#' ? 160 : undefined,
                                color: bajo ? 'error.main' : undefined, fontVariantNumeric: 'tabular-nums' }}>
                              {celda(v, col.tipo)}
                            </TableCell>
                          )
                        })}
                      </TableRow>
                    )
                  })}
                  {!reporte.filas.length && (
                    <TableRow>
                      <TableCell colSpan={reporte.columnas.length} align="center" sx={{ py: 4, color: 'text.secondary' }}>
                        No hay datos para los filtros elegidos.
                      </TableCell>
                    </TableRow>
                  )}
                </TableBody>
              </Table>
            </Box>

            {reporte.notas.map((n) => (
              <Typography key={n} variant="caption" color="text.secondary" sx={{ display: 'block', mt: 1 }}>{n}</Typography>
            ))}
          </CardContent>
        </Card>
      )}
    </>
  )
}

import {
  Alert, Box, Button, Card, CardContent, Chip, Collapse, IconButton, MenuItem, Snackbar, Table, TableBody, TableCell,
  TableHead, TableRow, TextField, Tooltip, Typography,
} from '@mui/material'
import ExpandIcon from '@mui/icons-material/KeyboardArrowDown'
import CollapseIcon from '@mui/icons-material/KeyboardArrowUp'
import PdfIcon from '@mui/icons-material/PictureAsPdfOutlined'
import { useEffect, useState, type ReactNode } from 'react'
import { useLocation, useNavigate, useParams } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type { Costeo, CosteoPresentacion, HojaCostos as Hoja } from '../api/tipos'
import { useAuth } from '../auth/AuthContext'
import Titulo from '../components/Titulo'
import { fecha, numero, pesos } from '../utils/formato'

/** Colores de los componentes del costo (paleta categórica en orden fijo: azul, naranja, aqua, amarillo, magenta). */
const COLORES = ['#257de0', '#f47230', '#00b894', '#f2a600', '#ee7fac']

interface Componente { nombre: string; porLote: number | null; porUnidad: number }

/** Historia #21: hoja de costos con indicadores, composición, desglose y exportación a PDF. */
/**
 * {@code base} permite reutilizar la página en modo solo lectura para el asesor del INTI (historia #29): las llamadas van a
 * {@code /asesor/empresas/:id/...} y se ocultan las acciones de la empresa.
 */
export default function HojaCostos({ base = '', volver = '/app/productos' }: { base?: string; volver?: string }) {
  const { id } = useParams()
  const soloLectura = base !== ''
  const navegar = useNavigate()
  const ubicacion = useLocation()
  const { usuario } = useAuth()
  const puedeEditar = !soloLectura && (usuario?.rol === 'ADMIN_EMPRESA' || usuario?.rol === 'ENCARGADO_PRODUCCION')
  const [hoja, setHoja] = useState<Hoja | null>(null)
  const [presentacionId, setPresentacionId] = useState<number | null>(null)
  const [verIngredientes, setVerIngredientes] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>((ubicacion.state as { aviso?: string } | null)?.aviso ?? null)

  useEffect(() => {
    api.get<Hoja>(`${base}/productos/${id}/hoja`).then((h) => {
      setHoja(h)
      setPresentacionId(h.costeo.presentaciones[0]?.id ?? null)
    }).catch((e: ApiError) => setError(e.message))
  }, [id, base])

  if (error) return <Alert severity="error">{error}</Alert>
  if (!hoja) return null
  const c = hoja.costeo
  const semi = hoja.tipo === 'SEMIELABORADO'
  const p = c.presentaciones.find((x) => x.id === presentacionId) ?? c.presentaciones[0] ?? null
  const calculado = c.unidadesUtiles != null && (semi || p?.costoTotal != null)

  const descargarPdf = () => {
    const nombre = `hoja-de-costos-${hoja.nombre.toLowerCase().replace(/[^a-z0-9]+/g, '-')}.pdf`
    api.descargar(`${base}/productos/${hoja.id}/hoja/pdf${p?.id ? `?presentacionId=${p.id}` : ''}`, nombre)
      .catch((e: ApiError) => setError(e.message))
  }

  return (
    <>
      <Titulo titulo={hoja.nombre}
        subtitulo={`Hoja de costos · ${hoja.categoria}${hoja.codigo ? ` · ${hoja.codigo}` : ''}${hoja.fechaCalculo ? ` · Costos al ${fecha(hoja.fechaCalculo)}` : ''}`}
        acciones={
          <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap' }}>
            <Button onClick={() => navegar(volver)}>Volver</Button>
            {calculado && <Button variant="outlined" startIcon={<PdfIcon />} onClick={descargarPdf}>Descargar PDF</Button>}
            {!soloLectura && !semi && calculado && hoja.estado === 'ACTIVO' && (
              <Button variant="outlined" onClick={() => navegar(`/app/productos/${hoja.id}/precio`)}>Formación de precio</Button>
            )}
            {puedeEditar && <Button variant="contained" onClick={() => navegar(`/app/productos/${hoja.id}/editar`)}>Editar ficha técnica</Button>}
          </Box>
        } />
      {c.avisos.map((a) => <Alert key={a} severity="warning" sx={{ mb: 2 }}>{a}</Alert>)}
      {hoja.insumosDesactualizados.length > 0 && (
        <Alert severity="warning" sx={{ mb: 2 }}>
          Estos insumos tienen el precio desactualizado (más de {hoja.diasDesactualizado} días), así que el costo puede no
          reflejar la realidad: <strong>{hoja.insumosDesactualizados.join(', ')}</strong>.
        </Alert>
      )}

      {!semi && c.presentaciones.length > 1 && (
        <TextField select label="Presentación" value={p?.id ?? ''} onChange={(e) => setPresentacionId(Number(e.target.value))}
          sx={{ mb: 2, minWidth: 280 }} fullWidth={false}>
          {c.presentaciones.map((x) => <MenuItem key={x.id ?? x.nombre} value={x.id ?? ''}>{x.nombre}</MenuItem>)}
        </TextField>
      )}

      {calculado && (
        <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(4, 1fr)' }, mb: 2 }}>
          {semi || !p ? (
            <>
              <Dato titulo="Costo unitario" valor={`$ ${pesos(c.costoUnitario)}`} detalle={`por ${hoja.unidadRendimiento}`} />
              <Dato titulo="Unidades útiles por lote" valor={numero(c.unidadesUtiles)} />
              <Dato titulo="Rendimiento por lote" valor={`${numero(hoja.rendimiento)} ${hoja.unidadRendimiento}`} />
              <Dato titulo="Merma del proceso" valor={`${numero(hoja.mermaProceso)} %`} />
            </>
          ) : (
            <>
              <Dato titulo="Costo unitario" valor={`$ ${pesos(p.costoTotal)}`} detalle={p.nombre} />
              <Dato titulo="Precio sugerido s/IVA" valor={`$ ${pesos(p.precioSugerido)}`} detalle={`con margen de ${numero(c.margen)} %`} />
              <Dato titulo="Precio sugerido c/IVA" valor={`$ ${pesos(p.precioSugeridoConIva)}`} detalle={`IVA ${numero(c.iva)} %`} />
              <Card><CardContent>
                <Typography variant="body2" color="text.secondary">Margen real</Typography>
                <Typography variant="h6">{p.margenReal == null ? '—' : `${numero(p.margenReal)} %`}</Typography>
                {p.margenReal != null && (
                  <Chip size="small" variant="outlined" color={p.margenReal < c.margenMinimo ? 'error' : 'success'}
                    label={`${p.margenReal < c.margenMinimo ? '⚠ Bajo mínimo' : '✓ En margen'} (mín. ${numero(c.margenMinimo)} %)`} />
                )}
              </CardContent></Card>
            </>
          )}
        </Box>
      )}

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', lg: '3fr 2fr' }, alignItems: 'start' }}>
        <Card>
          <CardContent>
            {calculado && (
              <Composicion componentes={componentes(c, p, semi)} total={semi || !p ? c.costoUnitario ?? 0 : p.costoTotal ?? 0} />
            )}

            <Typography variant="subtitle1" sx={{ fontWeight: 600, mt: calculado ? 3 : 0 }}>Desglose del costo</Typography>
            <Box sx={{ overflowX: 'auto' }}>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Componente</TableCell><TableCell align="right">Por lote ($)</TableCell>
                    <TableCell align="right">Por unidad ($)</TableCell><TableCell align="right">Participación</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {calculado && componentes(c, p, semi).map((k, i) => {
                    const total = semi || !p ? c.costoUnitario ?? 0 : p.costoTotal ?? 0
                    const esMp = i === 0
                    return [
                      <TableRow key={k.nombre} hover={esMp} onClick={esMp ? () => setVerIngredientes(!verIngredientes) : undefined}
                        sx={esMp ? { cursor: 'pointer' } : undefined}>
                        <TableCell>
                          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                            <Box sx={{ width: 10, height: 10, borderRadius: '2px', bgcolor: COLORES[i], flexShrink: 0 }} />
                            {k.nombre}
                            {esMp && (
                              <IconButton size="small" aria-label={verIngredientes ? 'Ocultar ingredientes' : 'Ver ingredientes'}>
                                {verIngredientes ? <CollapseIcon fontSize="small" /> : <ExpandIcon fontSize="small" />}
                              </IconButton>
                            )}
                          </Box>
                        </TableCell>
                        <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{k.porLote == null ? '—' : pesos(k.porLote)}</TableCell>
                        <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{pesos(k.porUnidad)}</TableCell>
                        <TableCell align="right">{total > 0 ? `${numero(Math.round((k.porUnidad / total) * 1000) / 10)} %` : '—'}</TableCell>
                      </TableRow>,
                      esMp && (
                        <TableRow key="ingredientes">
                          <TableCell colSpan={4} sx={{ p: 0, borderBottom: verIngredientes ? undefined : 'none' }}>
                            <Collapse in={verIngredientes} unmountOnExit>
                              <Ingredientes c={c} />
                            </Collapse>
                          </TableCell>
                        </TableRow>
                      ),
                    ]
                  })}
                  {calculado && (
                    <TableRow>
                      <TableCell sx={{ fontWeight: 700 }}>Costo unitario total</TableCell>
                      <TableCell align="right">—</TableCell>
                      <TableCell align="right" sx={{ fontWeight: 700, whiteSpace: 'nowrap' }}>{pesos(semi || !p ? c.costoUnitario : p.costoTotal)}</TableCell>
                      <TableCell align="right" sx={{ fontWeight: 700 }}>100 %</TableCell>
                    </TableRow>
                  )}
                </TableBody>
              </Table>
            </Box>
            {!calculado && <Ingredientes c={c} />}

            <Typography variant="subtitle1" sx={{ fontWeight: 600, mt: 3 }}>Mano de obra y energía por lote</Typography>
            <Table size="small">
              <TableBody>
                {c.manoObra.map((m) => (
                  <TableRow key={m.puesto}>
                    <TableCell>{m.puesto}</TableCell>
                    <TableCell align="right">{numero(m.horas)} h × $ {pesos(m.costoHora)}</TableCell>
                    <TableCell align="right">{pesos(m.costo)}</TableCell>
                  </TableRow>
                ))}
                {!c.manoObra.length && c.manoObraTotal != null && c.manoObraTotal > 0 && (
                  <TableRow>
                    <TableCell colSpan={2}>Mano de obra (la empresa no compartió el detalle por puesto)</TableCell>
                    <TableCell align="right">{pesos(c.manoObraTotal)}</TableCell>
                  </TableRow>
                )}
                <TableRow><TableCell colSpan={2}>Energía (electricidad y gas)</TableCell><TableCell align="right">{pesos(c.energia)}</TableCell></TableRow>
              </TableBody>
            </Table>
          </CardContent>
        </Card>

        <Box sx={{ display: 'grid', gap: 2 }}>
          <Card>
            <CardContent>
              <Typography variant="subtitle1" sx={{ fontWeight: 600, mb: 1 }}>Datos del lote</Typography>
              <Linea texto="Rendimiento" valor={`${numero(hoja.rendimiento)} ${hoja.unidadRendimiento}`} />
              <Linea texto="Merma del proceso" valor={`${numero(hoja.mermaProceso)} %`} />
              <Linea texto="Unidades útiles" valor={numero(c.unidadesUtiles)} />
              <Linea texto="Costo directo del lote" valor={`$ ${pesos(c.costoDirectoLote)}`} />
              <Linea texto="Gastos indirectos por hora de MO" valor={c.tasaIndirectos == null ? 'No compartido' : `$ ${pesos(c.tasaIndirectos)}`} />
              {!semi && (
                <VolumenAnual productoId={hoja.id} valor={hoja.volumenAnual} editable={puedeEditar} unidad={p?.nombre ?? 'unidades'}
                  alGuardar={(v) => { setHoja({ ...hoja, volumenAnual: v }); setAviso('Volumen anual guardado') }} />
              )}
            </CardContent>
          </Card>
          {!semi && p && (
            <Card>
              <CardContent>
                <Typography variant="subtitle1" sx={{ fontWeight: 600, mb: 1 }}>Precio vigente · {p.nombre}</Typography>
                {p.precioVenta == null ? (
                  <Typography color="text.secondary">Todavía no tiene precio de venta.</Typography>
                ) : (
                  <>
                    <Linea texto="Minorista s/IVA" valor={`$ ${pesos(p.precioVenta)}`} fuerte />
                    <Linea texto="Minorista c/IVA" valor={`$ ${pesos(p.precioVentaConIva)}`} />
                    <Linea texto="Mayorista s/IVA" valor={`$ ${pesos(p.precioMayorista)}`} />
                    <Linea texto="Vigente desde" valor={fecha(p.fechaPrecio)} />
                  </>
                )}
              </CardContent>
            </Card>
          )}
        </Box>
      </Box>
      <Snackbar open={!!aviso} autoHideDuration={3000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

/** Componentes del costo por unidad. En semielaborados no hay envase y la unidad es la de rendimiento. */
function componentes(c: Costeo, p: CosteoPresentacion | null, semi: boolean): Componente[] {
  const u = c.unidadesUtiles ?? 1
  const r = (n: number) => Math.round(n * 100) / 100
  if (semi || !p) {
    return [
      { nombre: 'Materia prima', porLote: c.materiaPrima, porUnidad: r((c.materiaPrima ?? 0) / u) },
      { nombre: 'Mano de obra', porLote: c.manoObraTotal, porUnidad: r((c.manoObraTotal ?? 0) / u) },
      { nombre: 'Energía', porLote: c.energia, porUnidad: r((c.energia ?? 0) / u) },
      { nombre: 'Gastos indirectos', porLote: null, porUnidad: r(c.costoIndirectoUnitario ?? 0) },
    ]
  }
  return [
    { nombre: 'Materia prima', porLote: c.materiaPrima, porUnidad: p.materiaPrima ?? 0 },
    { nombre: 'Mano de obra', porLote: c.manoObraTotal, porUnidad: p.manoObra ?? 0 },
    { nombre: 'Energía', porLote: c.energia, porUnidad: p.energia ?? 0 },
    { nombre: 'Envase', porLote: null, porUnidad: p.costoEnvase ?? 0 },
    { nombre: 'Gastos indirectos', porLote: null, porUnidad: p.costoIndirecto ?? 0 },
  ]
}

/** Barra segmentada con la composición del costo unitario (historia #21, criterio 2). */
function Composicion({ componentes, total }: { componentes: Componente[]; total: number }) {
  const pct = (n: number) => (total > 0 ? (n / total) * 100 : 0)
  return (
    <>
      <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>Composición del costo unitario</Typography>
      <Box sx={{ display: 'flex', gap: '2px', height: 40, mt: 1.5, mb: 1.5 }} role="img"
        aria-label={componentes.map((k) => `${k.nombre} ${pct(k.porUnidad).toFixed(1)} %`).join(', ')}>
        {componentes.filter((k) => k.porUnidad > 0).map((k, i, lista) => {
          const color = COLORES[componentes.indexOf(k)]
          const p = pct(k.porUnidad)
          return (
            <Tooltip key={k.nombre} arrow title={`${k.nombre}: $ ${pesos(k.porUnidad)} por unidad (${numero(Math.round(p * 10) / 10)} %)`}>
              <Box sx={{
                flexBasis: `${p}%`, flexGrow: 0, flexShrink: 1, minWidth: 4, bgcolor: color, display: 'flex',
                alignItems: 'center', justifyContent: 'center', color: '#191919', fontSize: 13, fontWeight: 600, overflow: 'hidden',
                borderTopLeftRadius: i === 0 ? 4 : 0, borderBottomLeftRadius: i === 0 ? 4 : 0,
                borderTopRightRadius: i === lista.length - 1 ? 4 : 0, borderBottomRightRadius: i === lista.length - 1 ? 4 : 0,
                '&:hover': { opacity: 0.85 },
              }}>
                {p >= 9 ? `${Math.round(p)} %` : ''}
              </Box>
            </Tooltip>
          )
        })}
      </Box>
      <Box sx={{ display: 'flex', flexWrap: 'wrap', columnGap: 2.5, rowGap: 0.5 }}>
        {componentes.map((k, i) => (
          <Box key={k.nombre} sx={{ display: 'flex', alignItems: 'center', gap: 0.75, fontSize: 14 }}>
            <Box sx={{ width: 10, height: 10, borderRadius: '2px', bgcolor: COLORES[i] }} />
            <span>{k.nombre}</span>
            <Typography component="span" variant="body2" color="text.secondary">{numero(Math.round(pct(k.porUnidad) * 10) / 10)} %</Typography>
          </Box>
        ))}
      </Box>
    </>
  )
}

function Ingredientes({ c }: { c: Costeo }) {
  return (
    <Box sx={{ overflowX: 'auto', bgcolor: 'action.hover', px: 1, py: 0.5 }}>
      <Table size="small">
        <TableHead>
          <TableRow>
            <TableCell>Ingrediente</TableCell><TableCell align="right">Cantidad</TableCell><TableCell align="right">Precio unit.</TableCell>
            <TableCell align="right">Merma</TableCell><TableCell align="right">Costo del lote ($)</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {c.ingredientes.map((i) => (
            <TableRow key={i.nombre}>
              <TableCell>{i.nombre}{i.semielaborado && <Chip size="small" label="semielaborado" sx={{ ml: 1 }} />}</TableCell>
              <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{numero(i.cantidad)} {i.unidad}</TableCell>
              <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{pesos(i.precioUnitario)}</TableCell>
              <TableCell align="right">{numero(i.merma)} %</TableCell>
              <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{pesos(i.costo)}</TableCell>
            </TableRow>
          ))}
          <TableRow>
            <TableCell colSpan={4} sx={{ fontWeight: 700 }}>Total materia prima</TableCell>
            <TableCell align="right" sx={{ fontWeight: 700 }}>{pesos(c.materiaPrima)}</TableCell>
          </TableRow>
        </TableBody>
      </Table>
    </Box>
  )
}

function Dato({ titulo, valor, detalle }: { titulo: string; valor: string; detalle?: string }) {
  return (
    <Card><CardContent>
      <Typography variant="body2" color="text.secondary">{titulo}</Typography>
      <Typography variant="h6">{valor}</Typography>
      {detalle && <Typography variant="body2" color="text.secondary">{detalle}</Typography>}
    </CardContent></Card>
  )
}

function Linea({ texto, valor, fuerte }: { texto: string; valor: ReactNode; fuerte?: boolean }) {
  return (
    <Box sx={{ display: 'flex', justifyContent: 'space-between', py: 0.25, fontWeight: fuerte ? 700 : 400 }}>
      <span>{texto}</span><span style={{ whiteSpace: 'nowrap', marginLeft: 12 }}>{valor}</span>
    </Box>
  )
}

/**
 * Historia #32, criterio 4: volumen anual de producción de la presentación principal. Lo informa la empresa y sirve para
 * estimar el ahorro de las intervenciones del INTI.
 */
function VolumenAnual({ productoId, valor, editable, unidad, alGuardar }: {
  productoId: number; valor: number | null; editable: boolean; unidad: string; alGuardar: (v: number | null) => void
}) {
  const [editando, setEditando] = useState(false)
  const [texto, setTexto] = useState(valor == null ? '' : String(valor))
  const [error, setError] = useState<string | null>(null)
  const guardar = async () => {
    const n = texto.trim() === '' ? null : Number(texto.replace(/\./g, ''))
    if (n != null && (!Number.isInteger(n) || n < 0)) { setError('Ingresá un número entero'); return }
    try {
      const r = await api.put<{ volumenAnual: number | null }>(`/productos/${productoId}/volumen`, { volumenAnual: n })
      alGuardar(r.volumenAnual); setEditando(false); setError(null)
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
  }
  if (editando) {
    return (
      <Box sx={{ display: 'flex', gap: 1, alignItems: 'flex-start', mt: 1 }}>
        <TextField size="small" label={`Producción anual (${unidad})`} value={texto} autoFocus
          onChange={(e) => setTexto(e.target.value.replace(/[^0-9]/g, ''))} error={!!error} helperText={error ?? ' '} />
        <Button size="small" variant="contained" onClick={guardar} sx={{ mt: 0.5 }}>Guardar</Button>
      </Box>
    )
  }
  return (
    <Linea texto="Producción anual estimada"
      valor={
        <Box component="span" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5 }}>
          {valor == null ? 'Sin informar' : `${numero(valor)} u`}
          {editable && <Button size="small" sx={{ minWidth: 0, py: 0 }} onClick={() => setEditando(true)}>Editar</Button>}
        </Box>
      } />
  )
}

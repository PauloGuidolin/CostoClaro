import { Alert, Box, Button, Card, CardContent, Chip, Table, TableBody, TableCell, TableHead, TableRow, Typography } from '@mui/material'
import PdfIcon from '@mui/icons-material/PictureAsPdfOutlined'
import { useState } from 'react'
import type { DetalleIntervencion as Detalle, EstadoIntervencion } from '../api/tipos'
import { fecha, pesos } from '../utils/formato'
import { PALETA } from './GraficoReporte'

export const ESTADO_INTERVENCION: Record<EstadoIntervencion, { texto: string; color: 'default' | 'info' | 'success' }> = {
  PLANIFICADA: { texto: 'Planificada', color: 'default' },
  EN_CURSO: { texto: 'En curso', color: 'info' },
  FINALIZADA: { texto: 'Finalizada', color: 'success' },
}

const pct = (v: number | null) => (v == null ? '—' : `${v.toLocaleString('es-AR', { maximumFractionDigits: 1 })} %`)
const millones = (v: number) => Math.abs(v) >= 1_000_000
  ? `$ ${(v / 1_000_000).toLocaleString('es-AR', { maximumFractionDigits: 1 })} M`
  : `$ ${pesos(v)}`

function puntos(antes: number | null, despues: number | null) {
  if (antes == null || despues == null) return ''
  const d = Math.round((despues - antes) * 10) / 10
  return `${d > 0 ? '+' : ''}${d.toLocaleString('es-AR')} puntos`
}

/** Historia #32, criterios 3 a 7: impacto de una intervención, gráfico e informe PDF. */
export default function DetalleIntervencion({ detalle, alExportar, acciones }: {
  detalle: Detalle
  alExportar: () => void
  acciones?: React.ReactNode
}) {
  const i = detalle.intervencion
  const r = detalle.resumen
  const estado = ESTADO_INTERVENCION[i.estado]
  const ahorro = r.ahorroAnual

  // Para la merma y el costo, bajar es bueno; para el margen, subir es bueno.
  const tarjetas: { titulo: string; valor: string; detalle: string; bueno: boolean | null }[] = [
    {
      titulo: 'Merma de proceso', valor: `${pct(r.mermaBase)} → ${pct(r.mermaActual)}`, detalle: puntos(r.mermaBase, r.mermaActual),
      bueno: r.mermaBase == null || r.mermaActual == null || r.mermaBase === r.mermaActual ? null : r.mermaActual < r.mermaBase,
    },
    {
      titulo: 'Costo unitario', valor: r.variacionCosto == null ? '—' : `${r.variacionCosto > 0 ? '+' : ''}${pct(r.variacionCosto)}`,
      detalle: `$ ${pesos(r.costoBase)} → $ ${pesos(r.costoActual)}`,
      bueno: r.variacionCosto == null || r.variacionCosto === 0 ? null : r.variacionCosto < 0,
    },
    {
      titulo: 'Margen', valor: `${pct(r.margenBase)} → ${pct(r.margenActual)}`, detalle: puntos(r.margenBase, r.margenActual),
      bueno: r.margenBase == null || r.margenActual == null || r.margenBase === r.margenActual ? null : r.margenActual > r.margenBase,
    },
    {
      titulo: ahorro != null && ahorro < 0 ? 'Mayor costo anual' : 'Ahorro estimado anual',
      valor: ahorro == null ? '—' : millones(Math.abs(ahorro)),
      detalle: r.faltaVolumen ? 'Falta el volumen anual' : 'a volumen actual',
      bueno: ahorro == null || ahorro === 0 ? null : ahorro > 0,
    },
  ]

  return (
    <Card>
      <CardContent>
        <Box sx={{ display: 'flex', alignItems: 'flex-start', gap: 1, flexWrap: 'wrap' }}>
          <Box sx={{ flex: 1, minWidth: 240 }}>
            <Typography variant="h6">{i.titulo}</Typography>
            <Typography variant="body2" color="text.secondary">
              {i.empresa} · {i.productos.join(', ')} · {i.tipoDescripcion} · {fecha(i.fechaInicio)} – {fecha(i.fechaFin)} · {i.asesor}
            </Typography>
          </Box>
          <Chip size="small" label={estado.texto} color={estado.color} variant="outlined" />
          {acciones}
          <Button size="small" variant="outlined" startIcon={<PdfIcon />} onClick={alExportar}>Exportar</Button>
        </Box>

        {i.estado !== 'FINALIZADA' && (
          <Alert severity="info" sx={{ mt: 2 }}>
            {i.estado === 'PLANIFICADA' ? 'La intervención todavía no empezó.' : 'La intervención está en curso: el impacto es parcial.'}
          </Alert>
        )}

        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr 1fr', md: 'repeat(4, 1fr)' }, gap: 1.5, my: 2 }}>
          {tarjetas.map((t) => (
            <Box key={t.titulo} sx={{ bgcolor: 'action.hover', borderRadius: 1.5, p: 1.5 }}>
              <Typography variant="body2" color="text.secondary">{t.titulo}</Typography>
              <Typography variant="h6" sx={{ fontWeight: 700, whiteSpace: 'nowrap' }}>{t.valor}</Typography>
              <Typography variant="caption" sx={{ color: t.bueno == null ? 'text.secondary' : t.bueno ? 'success.main' : 'error.main' }}>
                {t.bueno != null && (t.bueno ? '▲ mejoró · ' : '▼ empeoró · ')}{t.detalle}
              </Typography>
            </Box>
          ))}
        </Box>

        {detalle.descripcion && <Typography variant="body2" sx={{ mb: 2, whiteSpace: 'pre-line' }}>{detalle.descripcion}</Typography>}

        <Typography variant="subtitle2" sx={{ mb: 1 }}>Costo unitario antes y después</Typography>
        <GraficoEvolucion evolucion={detalle.evolucion} />

        <Box sx={{ overflowX: 'auto', mt: 2 }}>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Producto</TableCell><TableCell align="right">Costo base</TableCell><TableCell align="right">Costo actual</TableCell>
                <TableCell align="right">Merma</TableCell><TableCell align="right">kWh por lote</TableCell>
                <TableCell align="right">Margen</TableCell><TableCell align="right">Volumen anual</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {detalle.productos.map((p) => (
                <TableRow key={p.productoId}>
                  <TableCell sx={{ fontWeight: 600 }}>{p.producto}{p.presentacion ? ` · ${p.presentacion}` : ''}</TableCell>
                  <TableCell align="right">$ {pesos(p.costoBase)}</TableCell>
                  <TableCell align="right">$ {pesos(p.costoActual)}</TableCell>
                  <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{pct(p.mermaBase)} → {pct(p.mermaActual)}</TableCell>
                  <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{p.kwhBase?.toLocaleString('es-AR') ?? '—'} → {p.kwhActual?.toLocaleString('es-AR') ?? '—'}</TableCell>
                  <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{pct(p.margenBase)} → {pct(p.margenActual)}</TableCell>
                  <TableCell align="right">{p.volumenAnual == null ? 'Sin informar' : `${p.volumenAnual.toLocaleString('es-AR')} u`}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Box>

        {detalle.notas.map((n) => (
          <Typography key={n} variant="caption" color="text.secondary" sx={{ display: 'block', mt: 1 }}>{n}</Typography>
        ))}
      </CardContent>
    </Card>
  )
}

/** Criterio 5: costo unitario mensual de cada producto con el período de la intervención sombreado. */
function GraficoEvolucion({ evolucion }: { evolucion: Detalle['evolucion'] }) {
  const [hover, setHover] = useState<number | null>(null)
  const { meses, series, inicio, fin } = evolucion
  const todos = series.flatMap((s) => s.valores).filter((v): v is number => v != null)
  if (!meses.length || !todos.length) return <Typography color="text.secondary">Sin datos para graficar.</Typography>
  const W = 560, H = 220, iz = 76, de = 16, ar = 14, ab = 28
  const min = Math.min(...todos), max = Math.max(...todos)
  const margen = (max - min) * 0.15 || max * 0.05 || 1
  const y0 = min - margen, y1 = max + margen
  const paso = (W - iz - de) / Math.max(1, meses.length - 1)
  const x = (i: number) => iz + (meses.length === 1 ? (W - iz - de) / 2 : i * paso)
  const y = (v: number) => ar + (1 - (v - y0) / (y1 - y0)) * (H - ar - ab)
  const marcas = [0, 1, 2, 3].map((k) => y0 + ((y1 - y0) * k) / 3)
  const desde = inicio ?? 0
  const hasta = fin ?? meses.length - 1

  return (
    <Box sx={{ position: 'relative' }}>
      {series.length > 1 && (
        <Box sx={{ display: 'flex', gap: 2, flexWrap: 'wrap', mb: 1 }}>
          {series.map((s, k) => (
            <Box key={s.nombre} sx={{ display: 'flex', alignItems: 'center', gap: 0.75 }}>
              <Box sx={{ width: 10, height: 10, borderRadius: '2px', bgcolor: PALETA[k % PALETA.length] }} />
              <Typography variant="caption">{s.nombre}</Typography>
            </Box>
          ))}
        </Box>
      )}
      <svg viewBox={`0 0 ${W} ${H}`} width="100%" role="img" aria-label="Costo unitario por mes" onMouseLeave={() => setHover(null)}>
        {(inicio != null || fin != null) && (
          <g>
            <rect x={x(desde) - paso / 2} y={ar} width={x(hasta) - x(desde) + paso} height={H - ar - ab} fill="currentColor" opacity={0.06} />
            <text x={(x(desde) + x(hasta)) / 2} y={ar + 12} textAnchor="middle" fontSize={11} fill="currentColor" opacity={0.6}>Intervención</text>
          </g>
        )}
        {marcas.map((m) => (
          <g key={m}>
            <line x1={iz} x2={W - de} y1={y(m)} y2={y(m)} stroke="currentColor" strokeOpacity={0.12} />
            <text x={iz - 8} y={y(m) + 4} textAnchor="end" fontSize={12} fill="currentColor" opacity={0.6}>$ {Math.round(m).toLocaleString('es-AR')}</text>
          </g>
        ))}
        {meses.map((e, i) => (
          <text key={e} x={x(i)} y={H - 8} textAnchor="middle" fontSize={12} fill="currentColor" opacity={0.7}>{e}</text>
        ))}
        {hover != null && <line x1={x(hover)} x2={x(hover)} y1={ar} y2={H - ab} stroke="currentColor" strokeOpacity={0.3} />}
        {series.map((s, k) => {
          const puntos = s.valores.map((v, i) => (v == null ? null : [x(i), y(v)] as const)).filter((p): p is readonly [number, number] => p != null)
          return (
            <g key={s.nombre}>
              <path d={puntos.map(([px, py], i) => `${i ? 'L' : 'M'}${px},${py}`).join(' ')} fill="none" stroke={PALETA[k % PALETA.length]} strokeWidth={2} />
              {puntos.map(([px, py]) => <circle key={px} cx={px} cy={py} r={4} fill={PALETA[k % PALETA.length]} stroke="#fff" strokeWidth={2} />)}
            </g>
          )
        })}
        {meses.map((_, i) => (
          <rect key={`h${i}`} x={x(i) - paso / 2} y={0} width={paso} height={H} fill="transparent" onMouseEnter={() => setHover(i)} />
        ))}
      </svg>
      {hover != null && (
        <Box sx={{ position: 'absolute', top: 0, left: `${(x(hover) / W) * 100}%`, transform: 'translateX(-50%)',
          bgcolor: 'background.paper', boxShadow: 3, borderRadius: 1, px: 1.25, py: 0.75, pointerEvents: 'none', minWidth: 160 }}>
          <Typography variant="caption" sx={{ display: 'block', fontWeight: 700 }}>{meses[hover]}</Typography>
          {series.map((s, k) => (
            <Box key={s.nombre} sx={{ display: 'flex', alignItems: 'center', gap: 0.75 }}>
              <Box sx={{ width: 8, height: 8, borderRadius: '2px', bgcolor: PALETA[k % PALETA.length] }} />
              <Typography variant="caption" sx={{ flex: 1 }}>{series.length > 1 ? s.nombre : 'Costo unitario'}</Typography>
              <Typography variant="caption">{s.valores[hover] == null ? '—' : `$ ${pesos(s.valores[hover])}`}</Typography>
            </Box>
          ))}
        </Box>
      )}
    </Box>
  )
}

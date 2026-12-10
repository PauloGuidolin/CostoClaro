import { Box, Typography } from '@mui/material'
import { useState } from 'react'
import type { Reporte } from '../api/tipos'

/** Paleta categórica en orden fijo (la misma del panel y el simulador). */
export const PALETA = ['#257de0', '#f47230', '#00b894', '#f2a600', '#ee7fac', '#008a17', '#6a4ce2', '#ec4647']

type Grafico = NonNullable<Reporte['grafico']>

const formato = (v: number, unidad: string) => {
  const n = v.toLocaleString('es-AR', { maximumFractionDigits: unidad === 'u' ? 0 : unidad === '%' ? 1 : 2 })
  return unidad === '$' ? `$ ${n}` : unidad === '%' ? `${n} %` : unidad === 'u' ? `${n} u` : n
}

/** Gráfico del reporte: barras horizontales, barras apiladas o línea. Muestra el valor al pasar el mouse. */
export default function GraficoReporte({ grafico }: { grafico: Grafico }) {
  if (!grafico.etiquetas.length) return null
  return (
    <Box>
      <Typography variant="subtitle2" sx={{ mb: 1 }}>{grafico.titulo}</Typography>
      {grafico.series.length > 1 && (
        <Box sx={{ display: 'flex', gap: 2, flexWrap: 'wrap', mb: 1.5 }}>
          {grafico.series.map((s, i) => (
            <Box key={s.nombre} sx={{ display: 'flex', alignItems: 'center', gap: 0.75 }}>
              <Box sx={{ width: 10, height: 10, borderRadius: '2px', bgcolor: PALETA[i % PALETA.length] }} />
              <Typography variant="caption">{s.nombre}</Typography>
            </Box>
          ))}
        </Box>
      )}
      {grafico.tipo === 'LINEA' ? <Linea g={grafico} /> : <Barras g={grafico} />}
    </Box>
  )
}

function Barras({ g }: { g: Grafico }) {
  const [hover, setHover] = useState<number | null>(null)
  const apilado = g.tipo === 'APILADO'
  const totales = g.etiquetas.map((_, i) => apilado
    ? g.series.reduce((a, s) => a + Math.max(0, s.valores[i] ?? 0), 0)
    : g.series[0].valores[i] ?? 0)
  const minimo = Math.min(0, ...totales)
  const maximo = Math.max(...totales, g.referencia ?? 0, 0.0001)
  const rango = maximo - minimo
  const pos = (v: number) => ((v - minimo) / rango) * 100
  const cero = pos(0)

  return (
    <Box sx={{ position: 'relative' }}>
      {g.etiquetas.map((etiqueta, i) => {
        const total = totales[i]
        const destacado = g.destacados?.[i]
        return (
          <Box key={etiqueta + i} onMouseEnter={() => setHover(i)} onMouseLeave={() => setHover(null)}
            sx={{ display: 'grid', gridTemplateColumns: 'minmax(120px, 30%) 1fr 110px', alignItems: 'center', gap: 1.5, py: 0.5,
              borderRadius: 1, bgcolor: hover === i ? 'action.hover' : 'transparent' }}>
            <Typography variant="body2" noWrap title={etiqueta}>{etiqueta}</Typography>
            <Box sx={{ position: 'relative', height: 18 }}>
              {apilado ? (
                <Box sx={{ position: 'absolute', left: 0, top: 0, bottom: 0, width: `${pos(total)}%`, display: 'flex', gap: '2px' }}>
                  {g.series.map((s, k) => {
                    const v = Math.max(0, s.valores[i] ?? 0)
                    if (!v) return null
                    const ultimo = g.series.slice(k + 1).every((x) => !(x.valores[i] > 0))
                    return <Box key={s.nombre} sx={{ flex: v, bgcolor: PALETA[k % PALETA.length], borderRadius: ultimo ? '0 4px 4px 0' : 0 }} />
                  })}
                </Box>
              ) : (
                <Box sx={{ position: 'absolute', top: 0, bottom: 0,
                  left: `${Math.min(cero, pos(total))}%`, width: `${Math.abs(pos(total) - cero)}%`,
                  bgcolor: destacado ? '#ec4647' : PALETA[0],
                  borderRadius: total >= 0 ? '0 4px 4px 0' : '4px 0 0 4px' }} />
              )}
              {g.referencia != null && (
                <Box title={`${g.referenciaTexto}: ${formato(g.referencia, g.unidad)}`}
                  sx={{ position: 'absolute', top: -3, bottom: -3, left: `${pos(g.referencia)}%`, borderLeft: '2px dashed', borderColor: 'text.secondary' }} />
              )}
            </Box>
            <Typography variant="body2" sx={{ textAlign: 'right', fontVariantNumeric: 'tabular-nums' }}>{formato(total, g.unidad)}</Typography>
            {hover === i && apilado && (
              <Box sx={{ position: 'absolute', right: 120, mt: 4, zIndex: 2, bgcolor: 'background.paper', boxShadow: 3, borderRadius: 1, p: 1.25, minWidth: 200 }}>
                <Typography variant="caption" sx={{ fontWeight: 700, display: 'block', mb: 0.5 }}>{etiqueta}</Typography>
                {g.series.map((s, k) => (
                  <Box key={s.nombre} sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                    <Box sx={{ width: 8, height: 8, borderRadius: '2px', bgcolor: PALETA[k % PALETA.length] }} />
                    <Typography variant="caption" sx={{ flex: 1 }}>{s.nombre}</Typography>
                    <Typography variant="caption" sx={{ fontVariantNumeric: 'tabular-nums' }}>{formato(s.valores[i] ?? 0, g.unidad)}</Typography>
                  </Box>
                ))}
              </Box>
            )}
          </Box>
        )
      })}
      {g.referencia != null && (
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mt: 1 }}>
          <Box sx={{ width: 16, borderTop: '2px dashed', borderColor: 'text.secondary' }} />
          <Typography variant="caption" color="text.secondary">{g.referenciaTexto} ({formato(g.referencia, g.unidad)})</Typography>
          {g.destacados?.some(Boolean) && (
            <>
              <Box sx={{ width: 10, height: 10, borderRadius: '2px', bgcolor: '#ec4647', ml: 2 }} />
              <Typography variant="caption" color="text.secondary">Por debajo del mínimo</Typography>
            </>
          )}
        </Box>
      )}
    </Box>
  )
}

function Linea({ g }: { g: Grafico }) {
  const [hover, setHover] = useState<number | null>(null)
  const valores = g.series[0].valores
  const W = 560, H = 220, iz = 78, de = 34, ar = 14, ab = 28
  const min = Math.min(...valores), max = Math.max(...valores)
  const margen = (max - min) * 0.15 || max * 0.05 || 1
  const y0 = min - margen, y1 = max + margen
  const x = (i: number) => iz + (valores.length === 1 ? (W - iz - de) / 2 : (i * (W - iz - de)) / (valores.length - 1))
  const y = (v: number) => ar + (1 - (v - y0) / (y1 - y0)) * (H - ar - ab)
  const marcas = [0, 1, 2, 3].map((k) => y0 + ((y1 - y0) * k) / 3)
  const camino = valores.map((v, i) => `${i ? 'L' : 'M'}${x(i)},${y(v)}`).join(' ')

  return (
    <Box sx={{ position: 'relative' }}>
      <svg viewBox={`0 0 ${W} ${H}`} width="100%" role="img" aria-label={g.titulo} onMouseLeave={() => setHover(null)}>
        {marcas.map((m) => (
          <g key={m}>
            <line x1={iz} x2={W - de} y1={y(m)} y2={y(m)} stroke="currentColor" strokeOpacity={0.12} />
            <text x={iz - 8} y={y(m) + 4} textAnchor="end" fontSize={12} fill="currentColor" opacity={0.6}>{formato(m, g.unidad)}</text>
          </g>
        ))}
        {g.etiquetas.map((e, i) => (
          <text key={e} x={x(i)} y={H - 8} textAnchor="middle" fontSize={12} fill="currentColor" opacity={0.7}>{e}</text>
        ))}
        {hover != null && <line x1={x(hover)} x2={x(hover)} y1={ar} y2={H - ab} stroke="currentColor" strokeOpacity={0.3} />}
        <path d={camino} fill="none" stroke={PALETA[0]} strokeWidth={2} />
        {valores.map((v, i) => (
          <circle key={i} cx={x(i)} cy={y(v)} r={hover === i ? 6 : 4} fill={PALETA[0]} stroke="#fff" strokeWidth={2} />
        ))}
        {valores.map((_, i) => (
          <rect key={`h${i}`} x={x(i) - (W - iz - de) / Math.max(1, valores.length - 1) / 2} y={0}
            width={(W - iz - de) / Math.max(1, valores.length - 1)} height={H} fill="transparent" onMouseEnter={() => setHover(i)} />
        ))}
      </svg>
      {hover != null && (
        <Box sx={{ position: 'absolute', top: 0, left: `${(x(hover) / W) * 100}%`, transform: 'translateX(-50%)',
          bgcolor: 'background.paper', boxShadow: 3, borderRadius: 1, px: 1.25, py: 0.75, pointerEvents: 'none' }}>
          <Typography variant="caption" sx={{ display: 'block', fontWeight: 700 }}>{g.etiquetas[hover]}</Typography>
          <Typography variant="caption">{formato(valores[hover], g.unidad)}</Typography>
        </Box>
      )}
    </Box>
  )
}

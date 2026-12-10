import {
  Alert, Box, Button, CircularProgress, Dialog, DialogActions, DialogContent, DialogTitle,
  Table, TableBody, TableCell, TableHead, TableRow, ToggleButton, ToggleButtonGroup, Typography,
} from '@mui/material'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { Historial, Insumo } from '../api/tipos'
import { fecha, pesos } from '../utils/formato'

const PERIODOS = [3, 6, 12, 0] // 0 = todo el historial

/** Historia #10: diálogo con el gráfico, la tabla y la variación del precio de un insumo o envase. */
export default function HistorialPrecios({ base, item, onClose }: { base: 'insumos' | 'envases'; item: Insumo | null; onClose: () => void }) {
  const [meses, setMeses] = useState(6)
  const [datos, setDatos] = useState<Historial | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!item) return
    setDatos(null); setError(null)
    api.get<Historial>(`/${base}/${item.id}/historial?meses=${meses}`).then(setDatos).catch((e: ApiError) => setError(e.message))
  }, [base, item, meses])

  useEffect(() => { if (!item) setMeses(6) }, [item])

  const precios = datos?.precios ?? []
  const masNuevo = precios[0]
  const masViejo = precios[precios.length - 1]
  const variacion = precios.length >= 2 && masViejo.precioUnitario > 0
    ? ((masNuevo.precioUnitario - masViejo.precioUnitario) / masViejo.precioUnitario) * 100
    : null
  const textoPeriodo = meses === 0 ? 'en todo el historial' : `en los últimos ${meses} meses`

  const exportar = () => {
    if (!item) return
    api.descargar(`/${base}/${item.id}/historial/excel?meses=${meses}`, `historial-${item.nombre}.xlsx`)
      .catch((e: ApiError) => setError(e.message))
  }

  return (
    <Dialog open={!!item} onClose={onClose} fullWidth maxWidth="md">
      <DialogTitle>Historial de precios · {item?.nombre}</DialogTitle>
      <DialogContent>
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2, gap: 2, flexWrap: 'wrap' }}>
          <ToggleButtonGroup size="small" exclusive value={meses} onChange={(_, v) => v !== null && setMeses(v)}>
            {PERIODOS.map((p) => <ToggleButton key={p} value={p}>{p === 0 ? 'Todo' : `${p} meses`}</ToggleButton>)}
          </ToggleButtonGroup>
          {variacion !== null && (
            <Typography sx={{ fontWeight: 600 }}>
              Variación {textoPeriodo}:{' '}
              <Box component="span" sx={{ color: variacion > 0 ? 'warning.main' : 'success.main' }}>
                {variacion > 0 ? '+' : ''}{variacion.toLocaleString('es-AR', { maximumFractionDigits: 1 })} %
              </Box>
            </Typography>
          )}
        </Box>

        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
        {!datos && !error && <CircularProgress />}

        {datos && precios.length === 0 && (
          <Alert severity="info">No hay precios registrados {textoPeriodo}. Probá con un período más largo.</Alert>
        )}

        {datos && precios.length >= 2 && <Grafico precios={[...precios].reverse()} unidad={datos.unidadSimbolo} />}

        {datos && precios.length > 0 && (
          <Table size="small" sx={{ mt: 2 }}>
            <TableHead>
              <TableRow>
                <TableCell>Fecha</TableCell>
                <TableCell align="right">Precio de compra ($)</TableCell>
                <TableCell align="right">Precio ($/{datos.unidadSimbolo})</TableCell>
                <TableCell>Usuario</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {precios.map((p) => (
                <TableRow key={p.id}>
                  <TableCell>{fecha(p.fecha)}</TableCell>
                  <TableCell align="right">{pesos(p.precioCompra)}</TableCell>
                  <TableCell align="right" sx={{ fontWeight: 600 }}>{pesos(p.precioUnitario)}</TableCell>
                  <TableCell>{p.usuario ?? '—'}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 2 }}>
        <Button onClick={onClose}>Cerrar</Button>
        <Button variant="contained" onClick={exportar} disabled={!precios.length}>Exportar</Button>
      </DialogActions>
    </Dialog>
  )
}

/** Gráfico de línea simple en SVG (precios ordenados del más antiguo al más reciente). */
function Grafico({ precios, unidad }: { precios: Historial['precios']; unidad: string }) {
  const W = 760, H = 220, M = { izq: 70, der: 16, arr: 14, aba: 30 }
  const tiempos = precios.map((p) => new Date(p.fecha + 'T00:00:00').getTime())
  const valores = precios.map((p) => p.precioUnitario)
  const tMin = Math.min(...tiempos), tMax = Math.max(...tiempos)
  const vMax = Math.max(...valores) * 1.1
  const x = (t: number) => M.izq + (tMax === tMin ? 0.5 : (t - tMin) / (tMax - tMin)) * (W - M.izq - M.der)
  const y = (v: number) => M.arr + (1 - v / vMax) * (H - M.arr - M.aba)
  const puntos = precios.map((p, i) => `${x(tiempos[i])},${y(p.precioUnitario)}`).join(' ')
  const lineasGuia = [0, 0.25, 0.5, 0.75, 1].map((f) => f * vMax)

  return (
    <Box sx={{ border: '1px solid #e3e8e6', borderRadius: 2, p: 1 }}>
      <svg viewBox={`0 0 ${W} ${H}`} width="100%" role="img" aria-label={`Evolución del precio por ${unidad}`}>
        {lineasGuia.map((v) => (
          <g key={v}>
            <line x1={M.izq} x2={W - M.der} y1={y(v)} y2={y(v)} stroke="#e3e8e6" />
            <text x={M.izq - 8} y={y(v) + 4} textAnchor="end" fontSize="11" fill="#56625f">{Math.round(v).toLocaleString('es-AR')}</text>
          </g>
        ))}
        <polyline points={puntos} fill="none" stroke="#0E7C66" strokeWidth="2.5" />
        {precios.map((p, i) => (
          <g key={p.id}>
            <circle cx={x(tiempos[i])} cy={y(p.precioUnitario)} r="4" fill="#0E7C66">
              <title>{`${fecha(p.fecha)}: $ ${pesos(p.precioUnitario)}/${unidad}`}</title>
            </circle>
            <text x={x(tiempos[i])} y={H - 10} textAnchor="middle" fontSize="11" fill="#56625f">{fecha(p.fecha).slice(0, 5)}</text>
          </g>
        ))}
      </svg>
    </Box>
  )
}

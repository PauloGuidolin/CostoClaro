import {
  Alert, Box, Button, Card, CardContent, Chip, Menu, MenuItem, Table, TableBody, TableCell, TableHead, TableRow, TextField,
  Tooltip, Typography,
} from '@mui/material'
import DownloadIcon from '@mui/icons-material/FileDownloadOutlined'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { Composicion, FiltrosIndicadores, IndicadoresSectoriales as Datos } from '../api/tipos'
import { PALETA } from '../components/GraficoReporte'
import Titulo from '../components/Titulo'
import { pesos } from '../utils/formato'

const pct = (v: number | null | undefined) => (v == null ? '—' : `${v.toLocaleString('es-AR', { maximumFractionDigits: 1 })} %`)

const COMPONENTES: [keyof Composicion, string][] = [
  ['materiaPrima', 'Materia prima'], ['manoObra', 'Mano de obra'], ['energia', 'Energía'], ['envase', 'Envase'], ['indirectos', 'Indirectos'],
]

/** Historia #30: indicadores agregados y anónimos de las empresas participantes, por rubro y período. */
export default function IndicadoresSectoriales() {
  const [filtros, setFiltros] = useState<FiltrosIndicadores | null>(null)
  const [rubro, setRubro] = useState('')
  const [periodo, setPeriodo] = useState('')
  const [datos, setDatos] = useState<Datos | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [menu, setMenu] = useState<HTMLElement | null>(null)

  useEffect(() => {
    api.get<FiltrosIndicadores>('/asesor/indicadores/filtros').then((f) => {
      setFiltros(f); setRubro(f.rubros[0] ?? ''); setPeriodo(f.periodos[0]?.valor ?? '')
    }).catch((e: ApiError) => setError(e.message))
  }, [])

  const consulta = `rubro=${encodeURIComponent(rubro)}&periodo=${encodeURIComponent(periodo)}`
  useEffect(() => {
    if (!rubro) return
    api.get<Datos>(`/asesor/indicadores?${consulta}`).then(setDatos).catch((e: ApiError) => setError(e.message))
  }, [rubro, periodo])

  const exportar = (formato: 'pdf' | 'excel') => {
    setMenu(null)
    api.descargar(`/asesor/indicadores/${formato}?${consulta}`, `indicadores-sectoriales-${periodo}.${formato === 'pdf' ? 'pdf' : 'xlsx'}`)
      .catch((e: ApiError) => setError(e.message))
  }

  return (
    <>
      <Titulo titulo="Indicadores sectoriales" subtitulo="Datos agregados y anónimos de las empresas participantes"
        acciones={<Button variant="outlined" startIcon={<DownloadIcon />} onClick={(e) => setMenu(e.currentTarget)} disabled={!datos}>Exportar</Button>} />
      <Menu anchorEl={menu} open={!!menu} onClose={() => setMenu(null)}>
        <MenuItem onClick={() => exportar('pdf')}>Informe PDF</MenuItem>
        <MenuItem onClick={() => exportar('excel')}>Planilla Excel</MenuItem>
      </Menu>
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {filtros && (
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '2fr 1fr' }, gap: 2, mb: 2, maxWidth: 640 }}>
          <TextField select label="Rubro" value={rubro} onChange={(e) => setRubro(e.target.value)}>
            {filtros.rubros.map((r) => <MenuItem key={r} value={r}>{r}</MenuItem>)}
          </TextField>
          <TextField select label="Período" value={periodo} onChange={(e) => setPeriodo(e.target.value)}>
            {filtros.periodos.map((p) => <MenuItem key={p.valor} value={p.valor}>{p.texto}</MenuItem>)}
          </TextField>
        </Box>
      )}

      {datos && (
        <>
          {!datos.suficiente ? (
            <Alert severity="info" sx={{ mb: 2 }}>
              <strong>Datos insuficientes para preservar el anonimato.</strong> {datos.rubro} tiene {datos.empresas}{' '}
              {datos.empresas === 1 ? 'empresa participante' : 'empresas participantes'} con productos costeados en {datos.periodoTexto.toLowerCase()};
              se necesitan al menos {datos.minimo} para mostrar sus indicadores.
            </Alert>
          ) : (
            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr 1fr', md: 'repeat(4, 1fr)' }, gap: 2, mb: 2 }}>
              {[
                ['Empresas participantes', String(datos.empresas)],
                ['Productos analizados', String(datos.productos)],
                ['Merma de proceso promedio', pct(datos.mermaPromedio)],
                ['Peso de la energía en el costo', pct(datos.pesoEnergia)],
              ].map(([t, v]) => (
                <Card key={t}><CardContent>
                  <Typography variant="body2" color="text.secondary">{t}</Typography>
                  <Typography variant="h4" sx={{ fontWeight: 700 }}>{v}</Typography>
                </CardContent></Card>
              ))}
            </Box>
          )}

          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: 'minmax(0, 1fr)', lg: 'minmax(0, 1fr) minmax(0, 1fr)' }, gap: 2, mb: 2 }}>
            <Card><CardContent>
              <Typography variant="subtitle1" sx={{ fontWeight: 700, mb: 1.5 }}>Costo energético por kg producido, por rubro</Typography>
              <EnergiaPorRubro datos={datos} />
            </CardContent></Card>
            <Card><CardContent>
              <Typography variant="subtitle1" sx={{ fontWeight: 700, mb: 1.5 }}>Composición promedio del costo · {datos.rubro}</Typography>
              {datos.composicion ? <BarraComposicion c={datos.composicion} />
                : <Typography color="text.secondary">Datos insuficientes para preservar el anonimato.</Typography>}
            </CardContent></Card>
          </Box>

          {datos.suficiente && (
            <Card sx={{ mb: 2 }}>
              <CardContent sx={{ pb: 0 }}>
                <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>Procesos con mayor dispersión de merma</Typography>
                <Typography variant="body2" color="text.secondary">
                  Cuanto más distinta es la merma entre empresas que hacen lo mismo, más margen hay para mejorar.
                </Typography>
              </CardContent>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Producto tipo</TableCell><TableCell align="right">Empresas</TableCell>
                    <TableCell align="right">Merma promedio</TableCell><TableCell align="right">Rango (mín. – máx.)</TableCell>
                    <TableCell>Oportunidad</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {datos.dispersion.map((f) => (
                    <TableRow key={f.tipo}>
                      <TableCell sx={{ fontWeight: 600 }}>{f.tipo}</TableCell>
                      <TableCell align="right">{f.empresas}</TableCell>
                      <TableCell align="right">{pct(f.promedio)}</TableCell>
                      <TableCell align="right">{pct(f.minimo)} – {pct(f.maximo)}</TableCell>
                      <TableCell>
                        <Chip size="small" variant="outlined" label={f.oportunidad}
                          color={f.oportunidad === 'Alta' ? 'error' : f.oportunidad === 'Media' ? 'warning' : 'default'} />
                      </TableCell>
                    </TableRow>
                  ))}
                  {!datos.dispersion.length && (
                    <TableRow><TableCell colSpan={5} align="center" sx={{ py: 3, color: 'text.secondary' }}>
                      Ningún tipo de producto tiene {datos.minimo} empresas o más todavía.
                    </TableCell></TableRow>
                  )}
                </TableBody>
              </Table>
            </Card>
          )}

          {datos.notas.map((n) => <Typography key={n} variant="caption" color="text.secondary" sx={{ display: 'block' }}>{n}</Typography>)}
        </>
      )}
    </>
  )
}

/** Criterio 4: barras horizontales de una sola serie; el rubro elegido se resalta. */
function EnergiaPorRubro({ datos }: { datos: Datos }) {
  const lista = datos.energiaRubros
  if (!lista.length) return <Typography color="text.secondary">Todavía no hay empresas participantes con datos de energía.</Typography>
  const max = Math.max(...lista.map((e) => e.valor ?? 0), 1)
  return (
    <Box sx={{ display: 'grid', gap: 1 }}>
      {lista.map((e) => (
        <Box key={e.rubro} sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '160px 1fr' }, gap: { xs: 0.25, sm: 1.5 }, alignItems: 'center' }}>
          <Typography variant="body2" noWrap sx={{ fontWeight: e.rubro === datos.rubro ? 700 : 400 }}>{e.rubro}</Typography>
          {e.valor == null ? (
            <Typography variant="body2" color="text.secondary">Datos insuficientes ({e.empresas} {e.empresas === 1 ? 'empresa' : 'empresas'})</Typography>
          ) : (
            <Tooltip title={`${e.rubro}: $ ${pesos(e.valor)} por kg · ${e.empresas} empresas`} placement="top">
              <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
                <Box sx={{ height: 14, width: `${(e.valor / max) * 100}%`, minWidth: 4, borderRadius: '0 4px 4px 0',
                  bgcolor: PALETA[0], opacity: e.rubro === datos.rubro ? 1 : 0.55 }} />
                <Typography variant="body2" sx={{ whiteSpace: 'nowrap' }}>$ {pesos(e.valor)}</Typography>
              </Box>
            </Tooltip>
          )}
        </Box>
      ))}
    </Box>
  )
}

/** Criterio 5: barra 100 % apilada con leyenda y valores (la identidad nunca depende solo del color). */
export function BarraComposicion({ c }: { c: Composicion }) {
  return (
    <>
      <Box sx={{ display: 'flex', height: 22, gap: '2px', mb: 2 }}>
        {COMPONENTES.map(([k, t], i) => c[k] > 0 && (
          <Tooltip key={k} title={`${t}: ${pct(c[k])}`} placement="top">
            <Box sx={{ width: `${c[k]}%`, bgcolor: PALETA[i], borderRadius: i === 0 ? '4px 0 0 4px' : i === COMPONENTES.length - 1 ? '0 4px 4px 0' : 0 }} />
          </Tooltip>
        ))}
      </Box>
      <Box sx={{ display: 'grid', gap: 0.75 }}>
        {COMPONENTES.map(([k, t], i) => (
          <Box key={k} sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
            <Box sx={{ width: 10, height: 10, borderRadius: '2px', bgcolor: PALETA[i] }} />
            <Typography variant="body2" sx={{ flex: 1 }}>{t}</Typography>
            <Typography variant="body2" sx={{ fontWeight: 600 }}>{pct(c[k])}</Typography>
          </Box>
        ))}
      </Box>
    </>
  )
}

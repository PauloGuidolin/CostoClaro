import { Alert, Box, Button, Card, CardActionArea, CardContent, Tooltip, Typography } from '@mui/material'
import CheckCircleIcon from '@mui/icons-material/CheckCircle'
import RadioButtonUncheckedIcon from '@mui/icons-material/RadioButtonUnchecked'
import WarningIcon from '@mui/icons-material/WarningAmberRounded'
import TrendingUpIcon from '@mui/icons-material/TrendingUp'
import TrendingDownIcon from '@mui/icons-material/TrendingDown'
import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type { MargenProducto, PanelDatos } from '../api/tipos'
import { useAuth } from '../auth/AuthContext'
import Titulo from '../components/Titulo'
import { fecha, numero } from '../utils/formato'

/** Historia #24: panel principal con indicadores, margen por producto, mayores aumentos y alertas recientes. */
export default function Panel() {
  const { usuario } = useAuth()
  const navegar = useNavigate()
  const [datos, setDatos] = useState<PanelDatos | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api.get<PanelDatos>('/panel').then(setDatos).catch((e: ApiError) => setError(e.message))
  }, [])

  const saludo = `Hola, ${usuario?.nombre.split(' ')[0]}. Este es el resumen de tus costos.`
  if (error) return <Alert severity="error">{error}</Alert>
  if (!datos) return <Titulo titulo="Panel principal" subtitulo={saludo} />

  // Criterio 6: empresa sin productos → guía de primeros pasos
  if (datos.productosActivos === 0) {
    const pasos = [
      { texto: 'Configurar los parámetros de costeo de tu empresa', ruta: '/app/empresa', listo: true },
      { texto: 'Cargar tus insumos y envases con sus precios', ruta: '/app/insumos', listo: datos.pasos.insumos },
      { texto: 'Cargar la mano de obra', ruta: '/app/mano-de-obra', listo: datos.pasos.manoObra },
      { texto: 'Cargar los gastos fijos del mes', ruta: '/app/gastos', listo: datos.pasos.gastos },
      { texto: 'Crear la ficha técnica de tu primer producto', ruta: '/app/productos/nuevo', listo: datos.pasos.productos },
    ]
    return (
      <>
        <Titulo titulo="Panel principal" subtitulo={saludo} />
        <Card sx={{ p: 3 }}>
          <Typography variant="h6" sx={{ mb: 1 }}>Primeros pasos</Typography>
          <Typography color="text.secondary" sx={{ mb: 2 }}>Completá estos pasos para obtener el costo de tus productos.</Typography>
          {pasos.map((p) => (
            <Box key={p.texto} sx={{ display: 'flex', alignItems: 'center', gap: 1.5, py: 1, borderTop: '1px solid #eef2f1' }}>
              {p.listo ? <CheckCircleIcon color="primary" /> : <RadioButtonUncheckedIcon sx={{ color: '#b9c2c0' }} />}
              <Typography sx={{ flex: 1, color: p.listo ? 'text.secondary' : 'text.primary' }}>{p.texto}</Typography>
              <Button size="small" onClick={() => navegar(p.ruta)}>{p.listo ? 'Ver' : 'Ir'}</Button>
            </Box>
          ))}
        </Card>
      </>
    )
  }

  const v = datos.variacionMargen
  return (
    <>
      <Titulo titulo="Panel principal" subtitulo={saludo} />

      {/* Criterios 1 y 5: indicadores que llevan a la página correspondiente con el filtro aplicado */}
      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(4, 1fr)' }, mb: 2 }}>
        <Indicador titulo="Productos activos" valor={numero(datos.productosActivos)} detalle="Ver productos" alHacerClic={() => navegar('/app/productos')} />
        <Indicador titulo="Margen promedio" valor={datos.margenPromedio == null ? '—' : `${numero(datos.margenPromedio)} %`}
          detalle={v == null ? 'Sin datos del mes anterior' : (
            <Box component="span" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5, color: v < 0 ? 'error.main' : 'success.main' }}>
              {v < 0 ? <TrendingDownIcon fontSize="small" /> : <TrendingUpIcon fontSize="small" />}
              {v > 0 ? '+' : ''}{numero(v)} pp vs. mes anterior
            </Box>
          )}
          alHacerClic={() => navegar('/app/productos')} />
        <Indicador titulo="Bajo margen mínimo" valor={numero(datos.bajoMinimo)} alerta={datos.bajoMinimo > 0}
          detalle={datos.bajoMinimo > 0 ? 'Revisar precios' : `Todos sobre el ${numero(datos.margenMinimo)} %`}
          alHacerClic={() => navegar('/app/productos?estado=BAJO_MINIMO')} />
        <Indicador titulo="Precios desactualizados" valor={numero(datos.preciosDesactualizados)} alerta={datos.preciosDesactualizados > 0}
          detalle={`Insumos con +${datos.diasDesactualizado} días`} alHacerClic={() => navegar('/app/insumos?estado=DESACTUALIZADO')} />
      </Box>

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', lg: '3fr 2fr' }, alignItems: 'start' }}>
        <Card>
          <CardContent>
            <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>Margen por producto</Typography>
            <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
              Margen real de la presentación principal. La línea marca el mínimo de la empresa ({numero(datos.margenMinimo)} %).
            </Typography>
            <Margenes margenes={datos.margenes} minimo={datos.margenMinimo} alHacerClic={(id) => navegar(`/app/productos/${id}`)} />
          </CardContent>
        </Card>

        <Box sx={{ display: 'grid', gap: 2 }}>
          <Card>
            <CardContent>
              <Typography variant="subtitle1" sx={{ fontWeight: 600, mb: 1 }}>Insumos con mayor aumento (30 días)</Typography>
              {datos.aumentos.length === 0 ? (
                <Typography color="text.secondary">No hubo aumentos en los últimos 30 días.</Typography>
              ) : datos.aumentos.map((a) => (
                <Box key={a.id} onClick={() => navegar(`/app/${a.tipo === 'ENVASE' ? 'envases' : 'insumos'}?buscar=${encodeURIComponent(a.nombre)}`)}
                  sx={{ display: 'flex', justifyContent: 'space-between', py: 0.75, borderTop: '1px solid #eef2f1', cursor: 'pointer', '&:hover': { color: 'primary.main' } }}>
                  <span>{a.nombre}</span>
                  <Typography component="span" sx={{ fontWeight: 600 }}>+{numero(a.variacion)} %</Typography>
                </Box>
              ))}
            </CardContent>
          </Card>
          <Card>
            <CardContent>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 1 }}>
                <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>Alertas recientes</Typography>
                <Button size="small" onClick={() => navegar('/app/alertas')}>
                  Ver todas{datos.alertasNoLeidas ? ` (${datos.alertasNoLeidas} nuevas)` : ''}
                </Button>
              </Box>
              {datos.alertas.length === 0 ? (
                <Typography color="text.secondary">No hay alertas nuevas.</Typography>
              ) : datos.alertas.map((a) => (
                <Box key={a.id} onClick={() => navegar('/app/alertas')}
                  sx={{ display: 'flex', gap: 1, py: 0.75, borderTop: '1px solid #eef2f1', cursor: 'pointer', '&:hover': { color: 'primary.main' } }}>
                  <WarningIcon fontSize="small" sx={{ color: 'warning.main', mt: 0.25 }} />
                  <Box>
                    <Typography variant="body2">{a.mensaje}</Typography>
                    <Typography variant="caption" color="text.secondary">{a.tipoDescripcion} · {fecha(a.fecha)}</Typography>
                  </Box>
                </Box>
              ))}
            </CardContent>
          </Card>
        </Box>
      </Box>
    </>
  )
}

function Indicador({ titulo, valor, detalle, alerta, alHacerClic }: {
  titulo: string; valor: string; detalle?: React.ReactNode; alerta?: boolean; alHacerClic: () => void
}) {
  return (
    <Card>
      <CardActionArea onClick={alHacerClic} sx={{ height: '100%' }}>
        <CardContent>
          <Typography variant="body2" color="text.secondary">{titulo}</Typography>
          <Typography sx={{ fontSize: 28, fontWeight: 800, color: alerta ? 'error.main' : 'primary.dark' }}>{valor}</Typography>
          {detalle && <Typography variant="body2" color="text.secondary" component="div">{detalle}</Typography>}
        </CardContent>
      </CardActionArea>
    </Card>
  )
}

/** Criterio 2: barras horizontales con el margen de cada producto; en rojo (y con ⚠) los que están bajo el mínimo. */
function Margenes({ margenes, minimo, alHacerClic }: { margenes: MargenProducto[]; minimo: number; alHacerClic: (id: number) => void }) {
  if (margenes.length === 0) return <Typography color="text.secondary">Todavía no hay productos con precio de venta.</Typography>
  const maximo = Math.max(50, ...margenes.map((m) => m.margen), minimo + 10)
  const pos = (n: number) => `${(Math.max(0, n) / maximo) * 100}%`
  return (
    <Box>
      {margenes.map((m) => (
        <Tooltip key={m.id} placement="top" arrow
          title={`${m.nombre}: margen real ${numero(m.margen)} % (${m.bajoMinimo ? 'bajo el mínimo' : 'en margen'})`}>
          <Box onClick={() => alHacerClic(m.id)}
            sx={{ display: 'grid', gridTemplateColumns: { xs: '110px 1fr 64px', sm: '180px 1fr 72px' }, alignItems: 'center', gap: 1.5,
              py: 0.6, cursor: 'pointer', borderRadius: 1, '&:hover': { bgcolor: 'action.hover' } }}>
            <Typography variant="body2" noWrap title={m.nombre}>{m.nombre}</Typography>
            <Box sx={{ position: 'relative', height: 18 }}>
              <Box sx={{ position: 'absolute', left: 0, top: 2, bottom: 2, width: pos(m.margen), minWidth: m.margen > 0 ? 2 : 0,
                bgcolor: m.bajoMinimo ? 'error.main' : 'primary.main', borderRadius: '0 4px 4px 0' }} />
              <Box sx={{ position: 'absolute', left: pos(minimo), top: -3, bottom: -3, borderLeft: '2px dashed', borderColor: 'text.secondary', opacity: 0.6 }} />
            </Box>
            <Typography variant="body2" sx={{ textAlign: 'right', fontWeight: 600, color: m.bajoMinimo ? 'error.main' : 'text.primary',
              display: 'flex', alignItems: 'center', justifyContent: 'flex-end', gap: 0.25 }}>
              {m.bajoMinimo && <WarningIcon sx={{ fontSize: 16 }} />}{numero(m.margen)} %
            </Typography>
          </Box>
        </Tooltip>
      ))}
      <Box sx={{ display: 'flex', gap: 2.5, mt: 1.5, flexWrap: 'wrap' }}>
        <Leyenda color="primary.main" texto="En margen" />
        <Leyenda color="error.main" texto="Bajo el mínimo" />
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 0.75, fontSize: 13, color: 'text.secondary' }}>
          <Box sx={{ width: 14, borderTop: '2px dashed', borderColor: 'text.secondary', opacity: 0.6 }} />Margen mínimo
        </Box>
      </Box>
    </Box>
  )
}

function Leyenda({ color, texto }: { color: string; texto: string }) {
  return (
    <Box sx={{ display: 'flex', alignItems: 'center', gap: 0.75, fontSize: 13, color: 'text.secondary' }}>
      <Box sx={{ width: 10, height: 10, borderRadius: '2px', bgcolor: color }} />{texto}
    </Box>
  )
}

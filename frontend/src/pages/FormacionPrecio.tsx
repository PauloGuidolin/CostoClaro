import {
  Alert, Box, Button, Card, CardContent, Chip, InputAdornment, MenuItem, Slider, Snackbar, Table, TableBody, TableCell,
  TableHead, TableRow, TextField, Typography,
} from '@mui/material'
import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type {
  FormacionPrecio as Formacion, Opcion, PrecioHistorialProducto, Redondeo, ResultadoPrecio,
} from '../api/tipos'
import { useAuth } from '../auth/AuthContext'
import CampoNumero from '../components/CampoNumero'
import Titulo from '../components/Titulo'
import { fecha, numero, pesos } from '../utils/formato'

const REDONDEO_CORTO: Record<Redondeo, string> = { SIN: 'Sin redondeo', DECENA: 'Decena', CENTENA: 'Centena' }

/** Historia #22: formación del precio de venta minorista y mayorista de una presentación. */
export default function FormacionPrecio() {
  const { id } = useParams()
  const navegar = useNavigate()
  const { usuario } = useAuth()
  const puedeFijar = usuario?.rol === 'ADMIN_EMPRESA' || usuario?.rol === 'RESPONSABLE_COMERCIAL'
  const [datos, setDatos] = useState<Formacion | null>(null)
  const [redondeos, setRedondeos] = useState<Opcion[]>([])
  const [presentacionId, setPresentacionId] = useState<number | null>(null)
  const [margen, setMargen] = useState<number | null>(null)
  const [descuento, setDescuento] = useState<number | null>(0)
  const [redondeo, setRedondeo] = useState<Redondeo>('SIN')
  const [resultado, setResultado] = useState<ResultadoPrecio | null>(null)
  const [historial, setHistorial] = useState<PrecioHistorialProducto[]>([])
  const [error, setError] = useState<string | null>(null)
  const [errorCalculo, setErrorCalculo] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [guardando, setGuardando] = useState(false)

  // Carga inicial: arranca con el último precio vigente o, si no hay, con el margen de la ficha técnica
  useEffect(() => {
    Promise.all([api.get<Formacion>(`/precios/productos/${id}`), api.get<Opcion[]>('/precios/redondeos')])
      .then(([f, r]) => {
        setDatos(f); setRedondeos(r)
        const pr = f.presentaciones[0]
        if (pr) elegir(f, pr.id)
      })
      .catch((e: ApiError) => setError(e.message))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id])

  const elegir = (f: Formacion, presId: number) => {
    const pr = f.presentaciones.find((x) => x.id === presId)
    setPresentacionId(presId)
    setMargen(pr?.vigente?.margen ?? f.margenFicha)
    setDescuento(pr?.vigente?.descuentoMayorista ?? 0)
    setRedondeo(pr?.vigente?.redondeo ?? 'SIN')
  }

  // Historial de la presentación elegida
  useEffect(() => {
    if (presentacionId == null) return
    api.get<PrecioHistorialProducto[]>(`/precios/productos/${id}/historial?presentacionId=${presentacionId}`)
      .then(setHistorial).catch(() => setHistorial([]))
  }, [id, presentacionId, datos])

  // Cálculo en vivo (criterio 2): se recalcula al cambiar margen, descuento o redondeo
  const valido = margen != null && margen >= 0 && margen <= 99 && descuento != null && descuento >= 0 && descuento <= 99
  useEffect(() => {
    if (presentacionId == null || !valido) { setResultado(null); return }
    const t = setTimeout(() => {
      api.post<ResultadoPrecio>(`/precios/productos/${id}/calcular`, { presentacionId, margen, descuentoMayorista: descuento, redondeo })
        .then((r) => { setResultado(r); setErrorCalculo(null) })
        .catch((e: ApiError) => { setResultado(null); setErrorCalculo(e.message) })
    }, 250)
    return () => clearTimeout(t)
  }, [id, presentacionId, margen, descuento, redondeo, valido])

  if (error && !datos) return <Alert severity="error">{error}</Alert>
  if (!datos) return null
  const pres = datos.presentaciones.find((x) => x.id === presentacionId)
  const vigente = pres?.vigente

  const guardar = async () => {
    if (!valido || presentacionId == null) return
    setGuardando(true); setError(null)
    try {
      const f = await api.post<Formacion>(`/precios/productos/${id}`, { presentacionId, margen, descuentoMayorista: descuento, redondeo })
      setDatos(f)
      setAviso('Precio vigente guardado. Ya figura en la lista de precios.')
    } catch (e) {
      if (e instanceof ApiError) setError(e.message)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <>
      <Titulo titulo="Formación de precio" subtitulo={`${datos.producto}${datos.codigo ? ` · ${datos.codigo}` : ''}`}
        acciones={
          <Box sx={{ display: 'flex', gap: 1 }}>
            <Button onClick={() => navegar(`/app/productos/${datos.productoId}`)}>Ver hoja de costos</Button>
            {puedeFijar && (
              <Button variant="contained" onClick={guardar} disabled={!resultado || guardando}>Guardar como precio vigente</Button>
            )}
          </Box>
        } />
      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {!puedeFijar && (
        <Alert severity="info" sx={{ mb: 2 }}>Podés simular márgenes, pero solo el administrador o el responsable comercial fijan el precio vigente.</Alert>
      )}

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, alignItems: 'start' }}>
        <Card>
          <CardContent sx={{ display: 'grid', gap: 2 }}>
            <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>Datos para el cálculo</Typography>
            {datos.presentaciones.length > 1 && (
              <TextField select label="Presentación" value={presentacionId ?? ''} onChange={(e) => elegir(datos, Number(e.target.value))}>
                {datos.presentaciones.map((p) => <MenuItem key={p.id} value={p.id}>{p.nombre}</MenuItem>)}
              </TextField>
            )}
            <Box sx={{ p: 1.5, borderRadius: 2, bgcolor: 'action.hover' }}>
              <Typography variant="body2" color="text.secondary">Costo unitario total{datos.presentaciones.length === 1 ? ` · ${pres?.nombre}` : ''}</Typography>
              <Typography variant="h5" sx={{ fontWeight: 700 }}>$ {pesos(pres?.costoTotal)}</Typography>
            </Box>

            <Box>
              <Typography variant="body2" gutterBottom>Margen de ganancia deseado</Typography>
              <Box sx={{ display: 'flex', gap: 2, alignItems: 'center' }}>
                <Slider value={margen ?? 0} min={0} max={80} step={1} onChange={(_, v) => setMargen(v as number)}
                  aria-label="Margen de ganancia" sx={{ flex: 1 }}
                  marks={[{ value: datos.margenMinimo, label: `mín. ${numero(datos.margenMinimo)} %` }]} />
                <CampoNumero value={margen} onChange={setMargen} sx={{ width: 110 }} size="small"
                  error={margen != null && (margen < 0 || margen > 99)}
                  slotProps={{ input: { endAdornment: <InputAdornment position="end">%</InputAdornment> } }} />
              </Box>
              {margen != null && (margen < 0 || margen > 99) && <Typography variant="caption" color="error">El margen debe estar entre 0 % y 99 %</Typography>}
            </Box>

            <CampoNumero label="Descuento mayorista" value={descuento} onChange={setDescuento}
              error={descuento == null || descuento < 0 || descuento > 99}
              helperText={descuento == null || descuento < 0 || descuento > 99 ? 'El descuento debe estar entre 0 % y 99 %' : 'Se aplica sobre el precio minorista'}
              slotProps={{ input: { endAdornment: <InputAdornment position="end">%</InputAdornment> } }} />

            <TextField select label="Redondeo" value={redondeo} onChange={(e) => setRedondeo(e.target.value as Redondeo)}
              helperText="Siempre hacia arriba, para no perder margen">
              {redondeos.map((r) => <MenuItem key={r.valor} value={r.valor}>{r.descripcion}</MenuItem>)}
            </TextField>
          </CardContent>
        </Card>

        <Card>
          <CardContent>
            <Typography variant="subtitle1" sx={{ fontWeight: 600, mb: 1 }}>Resultado</Typography>
            {errorCalculo && <Alert severity="error">{errorCalculo}</Alert>}
            {resultado && (
              <>
                <Precio titulo="Precio minorista" sinIva={resultado.minorista} conIva={resultado.minoristaConIva}
                  margen={resultado.margenMinorista} bajo={resultado.minoristaBajoMinimo} iva={resultado.iva} />
                <Precio titulo="Precio mayorista" sinIva={resultado.mayorista} conIva={resultado.mayoristaConIva}
                  margen={resultado.margenMayorista} bajo={resultado.mayoristaBajoMinimo} iva={resultado.iva} />
                {redondeo !== 'SIN' && (
                  <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
                    Sin redondeo el minorista sería $ {pesos(resultado.precioSinRedondeo)}.
                  </Typography>
                )}
                {(resultado.minoristaBajoMinimo || resultado.mayoristaBajoMinimo) && (
                  <Alert severity="error" sx={{ mt: 2 }}>
                    {resultado.minoristaBajoMinimo && resultado.mayoristaBajoMinimo ? 'Los dos precios quedan' :
                      resultado.minoristaBajoMinimo ? 'El precio minorista queda' : 'El precio mayorista queda'}
                    {' '}por debajo del margen mínimo de la empresa ({numero(resultado.margenMinimo)} %).
                  </Alert>
                )}
              </>
            )}
            {vigente && (
              <Box sx={{ mt: 2, pt: 2, borderTop: 1, borderColor: 'divider' }}>
                <Typography variant="body2" color="text.secondary">
                  Precio vigente desde el {fecha(vigente.fecha)}: minorista <strong>$ {pesos(vigente.minorista)}</strong>
                  {vigente.mayorista != null && <> · mayorista <strong>$ {pesos(vigente.mayorista)}</strong></>} (s/IVA).
                </Typography>
              </Box>
            )}
          </CardContent>
        </Card>
      </Box>

      <Card sx={{ mt: 2 }}>
        <CardContent>
          <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>Historial de precios{pres ? ` · ${pres.nombre}` : ''}</Typography>
          {historial.length === 0 ? (
            <Typography color="text.secondary" sx={{ mt: 1 }}>Todavía no hay precios guardados.</Typography>
          ) : (
            <Box sx={{ overflowX: 'auto' }}>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Fecha</TableCell><TableCell align="right">Costo ($)</TableCell><TableCell align="right">Margen</TableCell>
                    <TableCell align="right">Desc. mayorista</TableCell><TableCell>Redondeo</TableCell>
                    <TableCell align="right">Minorista s/IVA ($)</TableCell><TableCell align="right">Mayorista s/IVA ($)</TableCell>
                    <TableCell>Usuario</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {historial.map((h, i) => (
                    <TableRow key={h.id}>
                      <TableCell sx={{ whiteSpace: 'nowrap' }}>{fecha(h.fecha)}{i === 0 && <Chip size="small" color="success" variant="outlined" label="Vigente" sx={{ ml: 1 }} />}</TableCell>
                      <TableCell align="right">{pesos(h.costoTotal)}</TableCell>
                      <TableCell align="right">{numero(h.margen)} %</TableCell>
                      <TableCell align="right">{numero(h.descuentoMayorista)} %</TableCell>
                      <TableCell>{REDONDEO_CORTO[h.redondeo]}</TableCell>
                      <TableCell align="right">{pesos(h.minorista)}</TableCell>
                      <TableCell align="right">{pesos(h.mayorista)}</TableCell>
                      <TableCell>{h.usuario}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </Box>
          )}
        </CardContent>
      </Card>
      <Snackbar open={!!aviso} autoHideDuration={3500} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

function Precio({ titulo, sinIva, conIva, margen, bajo, iva }: {
  titulo: string; sinIva: number; conIva: number; margen: number; bajo: boolean; iva: number
}) {
  return (
    <Box sx={{ p: 1.5, mb: 1.5, borderRadius: 2, border: 1, borderColor: bajo ? 'error.main' : 'divider' }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 1 }}>
        <Typography sx={{ fontWeight: 600 }}>{titulo}</Typography>
        <Chip size="small" variant="outlined" color={bajo ? 'error' : 'success'}
          label={`${bajo ? '⚠' : '✓'} Margen real ${numero(margen)} %`} />
      </Box>
      <Box sx={{ display: 'flex', gap: 3, mt: 1, flexWrap: 'wrap' }}>
        <Box>
          <Typography variant="body2" color="text.secondary">Sin IVA</Typography>
          <Typography variant="h5" sx={{ fontWeight: 700 }}>$ {pesos(sinIva)}</Typography>
        </Box>
        <Box>
          <Typography variant="body2" color="text.secondary">Con IVA ({numero(iva)} %)</Typography>
          <Typography variant="h5">$ {pesos(conIva)}</Typography>
        </Box>
      </Box>
    </Box>
  )
}

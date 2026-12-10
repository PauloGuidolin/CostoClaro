import {
  Alert, Box, Button, Card, Checkbox, Chip, InputAdornment, MenuItem, Step, StepLabel, Stepper, Table, TableBody,
  TableCell, TableHead, TableRow, TextField, Typography,
} from '@mui/material'
import SearchIcon from '@mui/icons-material/Search'
import CheckIcon from '@mui/icons-material/CheckCircleOutlined'
import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type { Insumo, TipoAjuste, VistaPreviaAjuste } from '../api/tipos'
import Titulo from '../components/Titulo'
import { fecha, hoyIso, normalizar, numero, pesos } from '../utils/formato'

type Tipo = 'insumos' | 'envases'

// Textos que cambian según se actualicen insumos o envases
const TEXTOS: Record<Tipo, { singular: string; plural: string; volver: string; grupo: string }> = {
  insumos: { singular: 'insumo', plural: 'insumos', volver: 'Insumos', grupo: 'categoría' },
  envases: { singular: 'envase', plural: 'envases', volver: 'Envases', grupo: 'tipo' },
}

/** Historia #11: asistente para aplicar un aumento a varios insumos (o envases) a la vez. */
export default function ActualizarPrecios({ tipo: recurso = 'insumos' }: { tipo?: Tipo }) {
  const t = TEXTOS[recurso]
  const PASOS = [`Seleccionar ${t.plural}`, 'Definir aumento', 'Confirmar']
  const navegar = useNavigate()
  const [paso, setPaso] = useState(0)
  const [insumos, setInsumos] = useState<Insumo[]>([])
  const [seleccion, setSeleccion] = useState<Set<number>>(new Set())
  const [busqueda, setBusqueda] = useState('')
  const [tipo, setTipo] = useState<TipoAjuste>('PORCENTAJE')
  const [valor, setValor] = useState('')
  const [fechaPrecio, setFechaPrecio] = useState(hoyIso())
  const [previa, setPrevia] = useState<VistaPreviaAjuste | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [aplicando, setAplicando] = useState(false)
  const [actualizados, setActualizados] = useState(0)

  useEffect(() => { api.get<Insumo[]>(`/${recurso}`).then(setInsumos).catch((e: ApiError) => setError(e.message)) }, [recurso])

  // Los insumos se agrupan por categoría; los envases, por tipo (frasco, tapa…)
  const grupoDe = (i: Insumo) => (recurso === 'insumos' ? i.categoria : i.tipoEnvaseDescripcion)
  const categorias = useMemo(() => [...new Set(insumos.map(grupoDe).filter(Boolean) as string[])].sort(),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [insumos])
  const proveedores = useMemo(() => [...new Set(insumos.map((i) => i.proveedor).filter(Boolean) as string[])].sort(), [insumos])
  const visibles = insumos.filter((i) => normalizar(`${i.nombre} ${grupoDe(i) ?? ''} ${i.proveedor ?? ''}`).includes(normalizar(busqueda)))

  const alternar = (id: number) => {
    const s = new Set(seleccion)
    if (s.has(id)) s.delete(id); else s.add(id)
    setSeleccion(s)
  }
  // Criterio 1: selección individual, por categoría o por proveedor
  const agregarGrupo = (filtro: (i: Insumo) => boolean) => {
    const s = new Set(seleccion)
    const grupo = insumos.filter(filtro)
    const todos = grupo.every((i) => s.has(i.id))
    grupo.forEach((i) => (todos ? s.delete(i.id) : s.add(i.id)))
    setSeleccion(s)
  }

  const verVistaPrevia = async () => {
    setError(null); setPrevia(null)
    if (valor === '' || Number.isNaN(Number(valor)) || Number(valor) === 0) { setError('Ingresá un valor distinto de cero'); return }
    if (!fechaPrecio || fechaPrecio > hoyIso()) { setError('La fecha no puede estar vacía ni ser futura'); return }
    try {
      setPrevia(await api.post<VistaPreviaAjuste>(`/${recurso}/actualizacion-masiva/vista-previa`,
        { ids: [...seleccion], tipo, valor: Number(valor), fecha: fechaPrecio }))
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
  }

  const aplicar = async () => {
    setAplicando(true); setError(null)
    try {
      const r = await api.post<{ actualizados: number }>(`/${recurso}/actualizacion-masiva`,
        { ids: [...seleccion], tipo, valor: Number(valor), fecha: fechaPrecio })
      setActualizados(r.actualizados); setPaso(2)
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
    finally { setAplicando(false) }
  }

  // Si cambian los datos del ajuste, la vista previa deja de ser válida
  useEffect(() => { setPrevia(null) }, [tipo, valor, fechaPrecio])

  return (
    <>
      <Titulo titulo="Actualizar precios" subtitulo={`Aplicá un aumento a varios ${t.plural} a la vez`} />
      <Card sx={{ p: 2, mb: 2 }}>
        <Stepper activeStep={paso}>{PASOS.map((p) => <Step key={p}><StepLabel>{p}</StepLabel></Step>)}</Stepper>
      </Card>
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {paso === 0 && (
        <Card sx={{ p: 2 }}>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '2fr 1fr 1fr' }, gap: 2, mb: 2 }}>
            <TextField placeholder={`Buscar ${t.singular}`} value={busqueda} onChange={(e) => setBusqueda(e.target.value)}
              slotProps={{ input: { startAdornment: <InputAdornment position="start"><SearchIcon fontSize="small" /></InputAdornment> } }} />
            <TextField select label={`Seleccionar por ${t.grupo}`} value="" onChange={(e) => agregarGrupo((i) => grupoDe(i) === e.target.value)}>
              {categorias.map((c) => <MenuItem key={c} value={c}>{c}</MenuItem>)}
            </TextField>
            <TextField select label="Seleccionar por proveedor" value="" onChange={(e) => agregarGrupo((i) => i.proveedor === e.target.value)}
              disabled={!proveedores.length}>
              {proveedores.map((p) => <MenuItem key={p} value={p}>{p}</MenuItem>)}
            </TextField>
          </Box>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell padding="checkbox">
                  <Checkbox checked={!!insumos.length && seleccion.size === insumos.length}
                    indeterminate={seleccion.size > 0 && seleccion.size < insumos.length}
                    onChange={() => setSeleccion(seleccion.size === insumos.length ? new Set() : new Set(insumos.map((i) => i.id)))} />
                </TableCell>
                <TableCell>{recurso === 'insumos' ? 'Insumo' : 'Envase'}</TableCell><TableCell>{recurso === 'insumos' ? 'Categoría' : 'Tipo'}</TableCell><TableCell>Proveedor</TableCell>
                <TableCell align="right">Precio actual ($)</TableCell><TableCell>Últ. actualización</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {visibles.map((i) => (
                <TableRow key={i.id} hover onClick={() => alternar(i.id)} sx={{ cursor: 'pointer' }}>
                  <TableCell padding="checkbox"><Checkbox checked={seleccion.has(i.id)} /></TableCell>
                  <TableCell sx={{ fontWeight: 600 }}>{i.nombre}</TableCell>
                  <TableCell>{grupoDe(i)}</TableCell>
                  <TableCell>{i.proveedor ?? '—'}</TableCell>
                  <TableCell align="right">{pesos(i.precioUnitario)}/{i.unidadSimbolo}</TableCell>
                  <TableCell>{fecha(i.fechaPrecio)}</TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mt: 2 }}>
            <Chip label={`${seleccion.size} ${t.singular}(s) seleccionado(s)`} color={seleccion.size ? 'primary' : 'default'} variant="outlined" />
            <Box sx={{ display: 'flex', gap: 1 }}>
              <Button onClick={() => navegar(`/app/${recurso}`)}>Cancelar</Button>
              <Button variant="contained" disabled={!seleccion.size} onClick={() => setPaso(1)}>Continuar</Button>
            </Box>
          </Box>
        </Card>
      )}

      {paso === 1 && (
        <Card sx={{ p: 2 }}>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr 1fr auto' }, gap: 2, alignItems: 'start', mb: 2 }}>
            <TextField select label="Tipo de ajuste" value={tipo} onChange={(e) => setTipo(e.target.value as TipoAjuste)}>
              <MenuItem value="PORCENTAJE">Porcentaje</MenuItem>
              <MenuItem value="MONTO">Monto fijo por unidad</MenuItem>
            </TextField>
            <TextField label="Valor" type="number" value={valor} onChange={(e) => setValor(e.target.value)}
              helperText="Usá un valor negativo para una baja"
              slotProps={{
                input: tipo === 'PORCENTAJE'
                  ? { endAdornment: <InputAdornment position="end">%</InputAdornment> }
                  : { startAdornment: <InputAdornment position="start">$</InputAdornment> },
                htmlInput: { step: 'any' },
              }} />
            <TextField label="Fecha del nuevo precio" type="date" value={fechaPrecio} onChange={(e) => setFechaPrecio(e.target.value)}
              slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: hoyIso() } }} />
            <Button variant="outlined" sx={{ height: 40 }} onClick={verVistaPrevia}>Ver vista previa</Button>
          </Box>

          {previa && (
            <>
              <Typography variant="h6" sx={{ mb: 1 }}>Vista previa ({previa.filas.length} {t.plural} seleccionados)</Typography>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>{recurso === 'insumos' ? 'Insumo' : 'Envase'}</TableCell><TableCell align="right">Precio actual</TableCell>
                    <TableCell align="right">Precio nuevo</TableCell><TableCell align="right">Variación</TableCell><TableCell />
                  </TableRow>
                </TableHead>
                <TableBody>
                  {previa.filas.map((f) => (
                    <TableRow key={f.id} sx={f.error ? { bgcolor: '#fdecea' } : undefined}>
                      <TableCell sx={{ fontWeight: 600 }}>{f.nombre}</TableCell>
                      <TableCell align="right">$ {pesos(f.precioActual)}/{f.unidadSimbolo}</TableCell>
                      <TableCell align="right" sx={{ fontWeight: 600 }}>$ {pesos(f.precioNuevo)}/{f.unidadSimbolo}</TableCell>
                      <TableCell align="right" sx={{ color: f.variacion >= 0 ? 'warning.main' : 'success.main' }}>
                        {f.variacion > 0 ? '+' : ''}{numero(f.variacion)} %
                      </TableCell>
                      <TableCell sx={{ color: 'error.main', fontSize: 13 }}>{f.error}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
              {previa.valido ? (
                <>
                  {/* Criterio 4: impacto en productos y márgenes */}
                  <Alert severity={previa.productosBajoMargen ? 'warning' : 'info'} sx={{ mt: 2 }}>
                    {previa.productosAfectados
                      ? <>Afecta el costo de <b>{previa.productosAfectados} producto(s)</b>.{' '}
                        {previa.productosBajoMargen
                          ? <><b>{previa.productosBajoMargen}</b> quedaría(n) con un margen real debajo del mínimo si no cambiás su precio de venta.</>
                          : 'Ninguno quedaría debajo del margen mínimo.'}</>
                      : `Ningún producto activo usa estos ${t.plural}.`}
                  </Alert>
                  <Alert severity="info" sx={{ mt: 1 }}>
                    Se va a registrar un precio nuevo en el historial de cada {t.singular}, con fecha {fecha(fechaPrecio)}, y se recalculan los productos.
                  </Alert>
                </>
              ) : (
                <Alert severity="error" sx={{ mt: 2 }}>{previa.mensaje}</Alert>
              )}
            </>
          )}

          <Box sx={{ display: 'flex', justifyContent: 'flex-end', gap: 1, mt: 2 }}>
            <Button onClick={() => setPaso(0)}>Volver</Button>
            <Button variant="contained" disabled={!previa?.valido || aplicando} onClick={aplicar}>Aplicar aumento</Button>
          </Box>
        </Card>
      )}

      {paso === 2 && (
        <Card sx={{ p: 4, textAlign: 'center' }}>
          <CheckIcon color="success" sx={{ fontSize: 56 }} />
          <Typography variant="h6" sx={{ mt: 1 }}>Listo: se actualizaron {actualizados} {t.singular}(s)</Typography>
          <Typography color="text.secondary" sx={{ mb: 3 }}>Los precios anteriores quedan guardados en el historial de cada {t.singular}. El costo de los productos ya se recalculó.</Typography>
          <Button variant="contained" onClick={() => navegar(`/app/${recurso}`)}>Volver a {t.volver}</Button>
        </Card>
      )}
    </>
  )
}

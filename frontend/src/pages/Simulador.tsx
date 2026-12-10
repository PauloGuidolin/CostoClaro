import {
  Alert, Autocomplete, Box, Button, Card, CardContent, Chip, Dialog, DialogActions, DialogContent, DialogTitle, IconButton,
  InputAdornment, ListItemText, Menu, MenuItem, Snackbar, Table, TableBody, TableCell, TableHead, TableRow, TextField,
  ToggleButton, ToggleButtonGroup, Tooltip, Typography,
} from '@mui/material'
import DeleteIcon from '@mui/icons-material/DeleteOutlined'
import AddIcon from '@mui/icons-material/Add'
import WarningIcon from '@mui/icons-material/WarningAmberRounded'
import FolderIcon from '@mui/icons-material/FolderOpenOutlined'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { Escenario, OpcionesSimulador, ResultadoSimulacion, TipoCambio, TipoVariable, VariableSimulada } from '../api/tipos'
import CampoNumero from '../components/CampoNumero'
import Titulo from '../components/Titulo'
import { fecha, numero, pesos } from '../utils/formato'

const TIPOS: { valor: TipoVariable; texto: string }[] = [
  { valor: 'INSUMO', texto: 'Insumo o envase' },
  { valor: 'CATEGORIA_INSUMO', texto: 'Categoría de insumos' },
  { valor: 'PUESTO', texto: 'Costo hora de un puesto' },
  { valor: 'ENERGIA_ELECTRICA', texto: 'Precio energía eléctrica' },
  { valor: 'GAS', texto: 'Precio gas natural' },
  { valor: 'GASTOS_FIJOS', texto: 'Gastos fijos mensuales' },
]

interface Fila { clave: number; tipo: TipoVariable; id: number | null; categoria: string | null; cambio: TipoCambio; valor: number | null }

let siguiente = 1
const nueva = (): Fila => ({ clave: siguiente++, tipo: 'INSUMO', id: null, categoria: null, cambio: 'PORCENTAJE', valor: null })

/** Historia #25: simulador de escenarios. No modifica ningún dato real. */
export default function Simulador() {
  const [opciones, setOpciones] = useState<OpcionesSimulador | null>(null)
  const [filas, setFilas] = useState<Fila[]>([nueva()])
  const [resultado, setResultado] = useState<ResultadoSimulacion | null>(null)
  const [escenarios, setEscenarios] = useState<Escenario[]>([])
  const [menuEscenarios, setMenuEscenarios] = useState<HTMLElement | null>(null)
  const [guardar, setGuardar] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [simulando, setSimulando] = useState(false)

  const cargarEscenarios = () => api.get<Escenario[]>('/simulador/escenarios').then(setEscenarios).catch(() => {})
  useEffect(() => {
    api.get<OpcionesSimulador>('/simulador/opciones').then(setOpciones).catch((e: ApiError) => setError(e.message))
    cargarEscenarios()
  }, [])

  if (!opciones) return error ? <Alert severity="error">{error}</Alert> : null

  const cambiar = (clave: number, cambios: Partial<Fila>) => {
    setFilas(filas.map((f) => (f.clave === clave ? { ...f, ...cambios } : f)))
    setResultado(null)
  }
  const variables = (): VariableSimulada[] | null => {
    const v = filas.map(({ tipo, id, categoria, cambio, valor }) => ({ tipo, id, categoria, cambio, valor: valor as number }))
    const incompleta = filas.find((f) => f.valor == null || (f.tipo === 'INSUMO' && !f.id) || (f.tipo === 'PUESTO' && !f.id) ||
      (f.tipo === 'CATEGORIA_INSUMO' && !f.categoria))
    if (incompleta) { setError('Completá todas las variables: qué cambia y cuánto.'); return null }
    return v
  }

  const simular = async () => {
    const v = variables(); if (!v) return
    setSimulando(true); setError(null)
    try {
      setResultado(await api.post<ResultadoSimulacion>('/simulador/simular', { variables: v }))
    } catch (e) {
      if (e instanceof ApiError) setError(e.message)
    } finally {
      setSimulando(false)
    }
  }

  const guardarEscenario = async () => {
    const v = variables(); if (!v || !guardar?.trim()) return
    try {
      await api.post('/simulador/escenarios', { nombre: guardar.trim(), variables: v })
      setAviso(`Escenario "${guardar.trim()}" guardado`); setGuardar(null); cargarEscenarios()
    } catch (e) {
      if (e instanceof ApiError) setError(e.message)
    }
  }

  const abrirEscenario = (e: Escenario) => {
    setMenuEscenarios(null)
    setFilas(e.variables.map((v) => ({ clave: siguiente++, ...v })))
    setResultado(null); setError(null)
    setAviso(`Escenario "${e.nombre}" cargado: tocá Simular para ver el resultado con los costos de hoy`)
  }

  const borrarEscenario = async (e: Escenario) => {
    await api.delete(`/simulador/escenarios/${e.id}`).catch(() => {})
    cargarEscenarios()
  }

  const exportar = () => {
    const v = variables(); if (!v) return
    api.descargar('/simulador/exportar', 'simulacion.xlsx', { variables: v }).catch((e: ApiError) => setError(e.message))
  }

  return (
    <>
      <Titulo titulo="Simulador de escenarios" subtitulo="Probá cambios sin modificar tus datos reales"
        acciones={
          <Button variant="outlined" startIcon={<FolderIcon />} onClick={(e) => setMenuEscenarios(e.currentTarget)}>
            Escenarios guardados ({escenarios.length})
          </Button>
        } />
      <Menu anchorEl={menuEscenarios} open={!!menuEscenarios} onClose={() => setMenuEscenarios(null)}>
        {escenarios.length === 0 && <MenuItem disabled>Todavía no guardaste escenarios</MenuItem>}
        {escenarios.map((e) => (
          <MenuItem key={e.id} onClick={() => abrirEscenario(e)} sx={{ minWidth: 300 }}>
            <ListItemText primary={e.nombre} secondary={`${e.variables.length} variables · ${fecha(e.fecha)}${e.usuario ? ` · ${e.usuario}` : ''}`} />
            <IconButton size="small" aria-label={`Eliminar ${e.nombre}`} onClick={(ev) => { ev.stopPropagation(); borrarEscenario(e) }}>
              <DeleteIcon fontSize="small" />
            </IconButton>
          </MenuItem>
        ))}
      </Menu>
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Card sx={{ mb: 2 }}>
        <CardContent>
          <Typography variant="subtitle1" sx={{ fontWeight: 600, mb: 1.5 }}>Cambios a simular</Typography>
          {filas.map((f) => (
            <FilaVariable key={f.clave} fila={f} opciones={opciones} alCambiar={(c) => cambiar(f.clave, c)}
              alQuitar={filas.length > 1 ? () => { setFilas(filas.filter((x) => x.clave !== f.clave)); setResultado(null) } : undefined} />
          ))}
          <Box sx={{ display: 'flex', gap: 1, mt: 1, flexWrap: 'wrap' }}>
            <Button startIcon={<AddIcon />} onClick={() => setFilas([...filas, nueva()])}>Agregar variable</Button>
            <Box sx={{ flex: 1 }} />
            <Button variant="contained" onClick={simular} disabled={simulando}>Simular</Button>
          </Box>
        </CardContent>
      </Card>

      {resultado && (
        <Card>
          <CardContent>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 1, mb: 1 }}>
              <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>
                Resultado · {resultado.productosAfectados} {resultado.productosAfectados === 1 ? 'producto afectado' : 'productos afectados'}
              </Typography>
              <Box sx={{ display: 'flex', gap: 1 }}>
                <Button variant="outlined" onClick={() => setGuardar('')}>Guardar escenario</Button>
                <Button variant="outlined" onClick={exportar} disabled={!resultado.filas.length}>Exportar</Button>
              </Box>
            </Box>
            <Box sx={{ display: 'flex', gap: 1, flexWrap: 'wrap', mb: 2 }}>
              {resultado.variables.map((v) => (
                <Chip key={v.descripcion} size="small" variant="outlined"
                  label={v.valorActual == null ? `${v.descripcion}: ${v.valorSimulado > 0 ? '+' : ''}${numero(v.valorSimulado)} %`
                    : `${v.descripcion}: ${pesos(v.valorActual)} → ${pesos(v.valorSimulado)} ${v.unidad}`} />
              ))}
            </Box>
            <Alert severity={resultado.productosBajoMinimo > 0 ? 'warning' : 'info'} sx={{ mb: 2 }}>{resultado.resumen}</Alert>
            {resultado.filas.length > 0 && (
              <Box sx={{ overflowX: 'auto' }}>
                <Table size="small">
                  <TableHead>
                    <TableRow>
                      <TableCell>Producto</TableCell>
                      <TableCell align="right">Costo actual ($)</TableCell><TableCell align="right">Costo simulado ($)</TableCell>
                      <TableCell align="right">Margen actual</TableCell><TableCell align="right">Margen simulado</TableCell>
                      <TableCell align="right">Precio de venta ($)</TableCell>
                      <TableCell align="right">Precio para mantener el margen ($)</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {resultado.filas.map((r) => (
                      <TableRow key={`${r.productoId}-${r.presentacion}`}>
                        <TableCell>{r.producto}<Typography variant="body2" color="text.secondary">{r.presentacion}</Typography></TableCell>
                        <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{pesos(r.costoActual)}</TableCell>
                        <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>
                          {pesos(r.costoSimulado)}
                          {r.variacionCosto != null && <Typography variant="caption" color="text.secondary" component="div">
                            {r.variacionCosto > 0 ? '+' : ''}{numero(r.variacionCosto)} %</Typography>}
                        </TableCell>
                        <TableCell align="right">{r.margenActual == null ? '—' : `${numero(r.margenActual)} %`}</TableCell>
                        <TableCell align="right" sx={{ whiteSpace: 'nowrap', fontWeight: 600, color: r.bajoMinimo ? 'error.main' : 'text.primary' }}>
                          {r.margenSimulado == null ? '—' : (
                            <Tooltip title={r.bajoMinimo ? `Por debajo del mínimo (${numero(resultado.margenMinimo)} %)` : ''}>
                              <Box component="span" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5 }}>
                                {r.bajoMinimo && <WarningIcon fontSize="small" />}{numero(r.margenSimulado)} %
                              </Box>
                            </Tooltip>
                          )}
                        </TableCell>
                        <TableCell align="right">{pesos(r.precioVenta)}</TableCell>
                        <TableCell align="right" sx={{ fontWeight: 600 }}>{r.precioNecesario == null ? '—' : pesos(r.precioNecesario)}</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </Box>
            )}
            <Typography variant="body2" color="text.secondary" sx={{ mt: 1.5 }}>
              Es solo una simulación: no se modificó ningún precio, costo ni margen real.
            </Typography>
          </CardContent>
        </Card>
      )}

      <Dialog open={guardar !== null} onClose={() => setGuardar(null)} fullWidth maxWidth="xs">
        <DialogTitle>Guardar escenario</DialogTitle>
        <DialogContent>
          <TextField autoFocus label="Nombre del escenario" value={guardar ?? ''} onChange={(e) => setGuardar(e.target.value)}
            helperText="Si ya existe uno con ese nombre, se reemplaza" sx={{ mt: 1 }}
            onKeyDown={(e) => { if (e.key === 'Enter') guardarEscenario() }} slotProps={{ htmlInput: { maxLength: 100 } }} />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setGuardar(null)}>Cancelar</Button>
          <Button variant="contained" onClick={guardarEscenario} disabled={!guardar?.trim()}>Guardar</Button>
        </DialogActions>
      </Dialog>
      <Snackbar open={!!aviso} autoHideDuration={4000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

function FilaVariable({ fila, opciones, alCambiar, alQuitar }: {
  fila: Fila; opciones: OpcionesSimulador; alCambiar: (c: Partial<Fila>) => void; alQuitar?: () => void
}) {
  const insumo = opciones.insumos.find((i) => i.id === fila.id)
  const puesto = opciones.puestos.find((p) => p.id === fila.id)
  let actual: string | null = null
  let unidad = '$'
  if (fila.tipo === 'INSUMO' && insumo) { actual = `$ ${pesos(insumo.precioUnitario)} por ${insumo.unidad}`; unidad = `$/${insumo.unidad}` }
  if (fila.tipo === 'PUESTO' && puesto) { actual = `$ ${pesos(puesto.costoHora)} por hora`; unidad = '$/h' }
  if (fila.tipo === 'ENERGIA_ELECTRICA') { actual = `$ ${pesos(opciones.precioKwh)} por kWh`; unidad = '$/kWh' }
  if (fila.tipo === 'GAS') { actual = `$ ${pesos(opciones.precioGas)} por m³`; unidad = '$/m³' }
  if (fila.tipo === 'GASTOS_FIJOS') actual = `$ ${pesos(opciones.gastosFijos)} por mes`
  const soloPorcentaje = fila.tipo === 'CATEGORIA_INSUMO'

  return (
    <Box sx={{ display: 'grid', gap: 1.5, alignItems: 'start', mb: 1.5, pb: 1.5, borderBottom: '1px solid #eef2f1',
      gridTemplateColumns: { xs: '1fr', md: '210px minmax(200px, 1fr) auto 150px 40px' } }}>
      <TextField select size="small" label="Variable" value={fila.tipo}
        onChange={(e) => alCambiar({ tipo: e.target.value as TipoVariable, id: null, categoria: null, cambio: 'PORCENTAJE' })}>
        {TIPOS.map((t) => <MenuItem key={t.valor} value={t.valor}>{t.texto}</MenuItem>)}
      </TextField>
      <Box>
        {fila.tipo === 'INSUMO' && (
          <Autocomplete size="small" options={opciones.insumos} value={insumo ?? null}
            groupBy={(o) => (o.tipo === 'ENVASE' ? 'Envases' : 'Insumos')} getOptionLabel={(o) => o.nombre}
            onChange={(_, o) => alCambiar({ id: o?.id ?? null })}
            renderInput={(p) => <TextField {...p} label="Insumo o envase" />} />
        )}
        {fila.tipo === 'CATEGORIA_INSUMO' && (
          <TextField select size="small" fullWidth label="Categoría" value={fila.categoria ?? ''} onChange={(e) => alCambiar({ categoria: e.target.value })}>
            {opciones.categorias.map((c) => <MenuItem key={c} value={c}>{c}</MenuItem>)}
          </TextField>
        )}
        {fila.tipo === 'PUESTO' && (
          <TextField select size="small" fullWidth label="Puesto" value={fila.id ?? ''} onChange={(e) => alCambiar({ id: Number(e.target.value) })}>
            {opciones.puestos.map((p) => <MenuItem key={p.id} value={p.id}>{p.nombre}</MenuItem>)}
          </TextField>
        )}
        {actual && <Typography variant="caption" color="text.secondary" component="div" sx={{ mt: 0.5 }}>Actual: {actual}</Typography>}
      </Box>
      <ToggleButtonGroup exclusive size="small" color="primary" value={fila.cambio} sx={{ height: 40 }}
        onChange={(_, v) => v && alCambiar({ cambio: v })}>
        <ToggleButton value="PORCENTAJE">%</ToggleButton>
        <Tooltip title={soloPorcentaje ? 'Para una categoría completa el cambio es en porcentaje' : 'Nuevo valor'}>
          <span><ToggleButton value="VALOR" disabled={soloPorcentaje} sx={{ height: 40, whiteSpace: 'nowrap' }}>Nuevo valor</ToggleButton></span>
        </Tooltip>
      </ToggleButtonGroup>
      <CampoNumero size="small" label={fila.cambio === 'PORCENTAJE' ? 'Cambio' : 'Nuevo valor'} value={fila.valor}
        onChange={(v) => alCambiar({ valor: v })}
        helperText={fila.cambio === 'PORCENTAJE' ? 'Negativo para una baja' : undefined}
        slotProps={{ input: fila.cambio === 'PORCENTAJE'
          ? { endAdornment: <InputAdornment position="end">%</InputAdornment> }
          : { startAdornment: <InputAdornment position="start">{unidad}</InputAdornment> } }} />
      {alQuitar ? <IconButton aria-label="Quitar variable" onClick={alQuitar}><DeleteIcon /></IconButton> : <span />}
    </Box>
  )
}

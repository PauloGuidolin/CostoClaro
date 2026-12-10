import {
  Alert, Autocomplete, Box, Button, Card, CardContent, Dialog, DialogActions, DialogContent, DialogContentText,
  DialogTitle, Divider, IconButton, InputAdornment, MenuItem, Step, StepLabel, Stepper, Table, TableBody, TableCell,
  TableHead, TableRow, TextField, Tooltip, Typography,
} from '@mui/material'
import DeleteIcon from '@mui/icons-material/DeleteOutlined'
import { useEffect, useMemo, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type {
  Categoria, Costeo, Ficha, IngredienteFicha, Insumo, ProductoFila, Puesto, TipoProducto, Unidad, ProductoTipo,
} from '../api/tipos'
import CampoNumero from '../components/CampoNumero'
import Titulo from '../components/Titulo'
import { numero, pesos } from '../utils/formato'

const PASOS = ['Datos generales', 'Ingredientes', 'Proceso', 'Presentaciones']

const FICHA_VACIA: Ficha = {
  id: null, estado: null,
  datos: { nombre: '', categoriaId: null, tipo: 'TERMINADO', codigo: '', rendimiento: null, unidadRendimiento: '', unidadId: null, mermaProceso: 0, descripcion: '', productoTipoId: null },
  ingredientes: [], manoObra: [], kwh: 0, gasM3: 0, margen: null, iva: null, presentaciones: [],
}

/** Opción del buscador de ingredientes: un insumo o un semielaborado. */
interface Opcion { clave: string; tipo: 'insumo' | 'semi'; id: number; nombre: string; unidadId: number; detalle: string }

/** Historias #17 a #20: asistente de la ficha técnica en cuatro pasos (tres para los semielaborados). */
export default function FichaTecnica() {
  const { id } = useParams()
  const navegar = useNavigate()

  const [ficha, setFicha] = useState<Ficha>(FICHA_VACIA)
  const [paso, setPaso] = useState(0)
  const [costeo, setCosteo] = useState<Costeo | null>(null)
  const [errorCosteo, setErrorCosteo] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [guardando, setGuardando] = useState(false)
  const [cancelar, setCancelar] = useState(false)

  const [categorias, setCategorias] = useState<Categoria[]>([])
  const [tiposSector, setTiposSector] = useState<ProductoTipo[]>([])
  const [unidades, setUnidades] = useState<Unidad[]>([])
  const [insumos, setInsumos] = useState<Insumo[]>([])
  const [envases, setEnvases] = useState<Insumo[]>([])
  const [semis, setSemis] = useState<ProductoFila[]>([])
  const [puestos, setPuestos] = useState<Puesto[]>([])

  useEffect(() => {
    api.get<Categoria[]>('/categorias').then(setCategorias).catch(() => {})
    api.get<ProductoTipo[]>('/productos-tipo').then(setTiposSector).catch(() => {})
    api.get<Unidad[]>('/unidades').then(setUnidades).catch(() => {})
    api.get<Insumo[]>('/insumos').then(setInsumos).catch(() => {})
    api.get<Insumo[]>('/envases').then(setEnvases).catch(() => {})
    api.get<ProductoFila[]>('/productos/semielaborados').then(setSemis).catch(() => {})
    api.get<Puesto[]>('/puestos').then(setPuestos).catch(() => {})
  }, [])

  useEffect(() => {
    if (!id) return
    api.get<Ficha>(`/productos/${id}`)
      .then((f) => {
        setFicha(f)
        // Un borrador retoma desde el primer paso incompleto
        if (f.estado === 'BORRADOR') setPaso(f.ingredientes.length ? 2 : 1)
      })
      .catch((e: ApiError) => setError(e.message))
  }, [id])

  const semielaborado = ficha.datos.tipo === 'SEMIELABORADO'
  const pasos = semielaborado ? PASOS.slice(0, 3) : PASOS

  // Vista previa del costo en tiempo real (criterios #18-4, #19-4 y #20-4), con una pequeña espera al tipear
  const clave = JSON.stringify(ficha)
  useEffect(() => {
    const t = setTimeout(() => {
      api.post<Costeo>(`/productos/costear${ficha.id ? `?productoId=${ficha.id}` : ''}`, ficha)
        .then((c) => { setCosteo(c); setErrorCosteo(null) })
        .catch((e: ApiError) => setErrorCosteo(e.message))
    }, 300)
    return () => clearTimeout(t)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [clave])

  const datos = ficha.datos
  const setDatos = (cambios: Partial<Ficha['datos']>) => setFicha({ ...ficha, datos: { ...datos, ...cambios } })

  // ---------- Navegación entre pasos ----------

  const validarPaso1 = () => {
    const e: Record<string, string> = {}
    if (!datos.nombre.trim()) e.nombre = 'Este campo es obligatorio'
    if (!datos.categoriaId) e.categoriaId = 'Este campo es obligatorio'
    if (datos.rendimiento == null || datos.rendimiento <= 0) e.rendimiento = 'El rendimiento debe ser mayor a cero'
    if (!datos.unidadRendimiento.trim()) e.unidadRendimiento = 'Este campo es obligatorio'
    if (datos.mermaProceso == null || datos.mermaProceso < 0 || datos.mermaProceso > 99) e.mermaProceso = 'La merma debe estar entre 0 % y 99 %'
    if (semielaborado && !datos.unidadId) e.unidadId = 'Elegí la unidad para poder usarlo como ingrediente'
    setErrores(e)
    return Object.keys(e).length === 0
  }

  const siguiente = async () => {
    setError(null)
    if (paso === 0 && !validarPaso1()) return
    if (paso === 1 && !ficha.ingredientes.length) { setError('Agregá al menos un ingrediente para continuar.'); return }
    if (paso === 3 && !ficha.presentaciones.length) { setError('Agregá al menos una presentación.'); return }
    setGuardando(true)
    try {
      let f: Ficha
      if (paso === 0) {
        const cuerpo = { ...datos, unidadId: semielaborado ? datos.unidadId : null }
        f = ficha.id ? await api.put<Ficha>(`/productos/${ficha.id}/datos`, cuerpo) : await api.post<Ficha>('/productos', cuerpo)
        if (!ficha.id) navegar(`/app/productos/${f.id}/editar`, { replace: true })
      } else if (paso === 1) {
        f = await api.put<Ficha>(`/productos/${ficha.id}/ingredientes`, { ingredientes: ficha.ingredientes })
      } else if (paso === 2) {
        f = await api.put<Ficha>(`/productos/${ficha.id}/proceso`, { manoObra: ficha.manoObra, kwh: ficha.kwh, gasM3: ficha.gasM3 })
        if (semielaborado) { navegar(`/app/productos/${f.id}`, { state: { aviso: 'Producto guardado' } }); return }
      } else {
        f = await api.put<Ficha>(`/productos/${ficha.id}/presentaciones`, {
          margen: ficha.margen ?? costeo?.margen, iva: ficha.iva ?? costeo?.iva, presentaciones: ficha.presentaciones,
        })
        navegar(`/app/productos/${f.id}`, { state: { aviso: 'Producto guardado' } })
        return
      }
      if (paso === 2 && !f.presentaciones.length) {
        f = { ...f, presentaciones: [{ id: null, nombre: f.datos.unidadRendimiento, factor: 1, envases: [] }] }
      }
      setFicha(f)
      setErrores({})
      setPaso(paso + 1)
    } catch (e) {
      if (e instanceof ApiError) { setError(e.message); setErrores(e.campos) }
    } finally {
      setGuardando(false)
    }
  }

  const confirmarCancelar = async () => {
    // Criterio #17-5: se descarta el borrador; una ficha activa solo pierde los cambios sin guardar
    if (ficha.id && ficha.estado === 'BORRADOR') await api.delete(`/productos/${ficha.id}`).catch(() => {})
    navegar('/app/productos')
  }

  const titulo = ficha.id ? (ficha.estado === 'BORRADOR' ? `Nuevo producto · ${datos.nombre}` : `Editar · ${datos.nombre}`) : 'Nuevo producto'

  return (
    <>
      <Titulo titulo={titulo} subtitulo="Ficha técnica" />
      <Card>
        <CardContent>
          <Stepper activeStep={paso} alternativeLabel sx={{ mb: 3 }}>
            {pasos.map((p, i) => (
              <Step key={p} completed={i < paso}>
                <StepLabel onClick={() => ficha.estado === 'ACTIVO' && i < paso && setPaso(i)}
                  sx={{ cursor: ficha.estado === 'ACTIVO' && i < paso ? 'pointer' : 'default' }}>{p}</StepLabel>
              </Step>
            ))}
          </Stepper>

          {paso === 0 && <PasoDatos ficha={ficha} setDatos={setDatos} errores={errores} categorias={categorias} unidades={unidades} tiposSector={tiposSector} />}
          {paso === 1 && (
            <PasoIngredientes ficha={ficha} setFicha={setFicha} costeo={costeo} unidades={unidades} insumos={insumos}
              semis={semis.filter((s) => s.id !== ficha.id)} />
          )}
          {paso === 2 && <PasoProceso ficha={ficha} setFicha={setFicha} costeo={costeo} puestos={puestos} />}
          {paso === 3 && <PasoPresentaciones ficha={ficha} setFicha={setFicha} costeo={costeo} envases={envases} />}

          {errorCosteo && paso > 0 && <Alert severity="warning" sx={{ mt: 2 }}>{errorCosteo}</Alert>}
          {error && <Alert severity="error" sx={{ mt: 2 }} onClose={() => setError(null)}>{error}</Alert>}

          <Box sx={{ display: 'flex', justifyContent: 'flex-end', gap: 1, mt: 3 }}>
            <Button onClick={() => setCancelar(true)} sx={{ mr: 'auto' }}>Cancelar</Button>
            {paso > 0 && <Button variant="outlined" onClick={() => { setError(null); setPaso(paso - 1) }} disabled={guardando}>Anterior</Button>}
            <Button variant="contained" onClick={siguiente} disabled={guardando}>
              {paso === pasos.length - 1 ? 'Guardar producto' : 'Siguiente'}
            </Button>
          </Box>
        </CardContent>
      </Card>

      <Dialog open={cancelar} onClose={() => setCancelar(false)}>
        <DialogTitle>¿Cancelar la ficha técnica?</DialogTitle>
        <DialogContent>
          <DialogContentText>
            {ficha.estado === 'ACTIVO'
              ? 'Se pierden los cambios del paso actual que todavía no guardaste.'
              : 'Se descarta el borrador y los datos cargados hasta ahora.'}
          </DialogContentText>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setCancelar(false)}>Seguir editando</Button>
          <Button color="error" variant="contained" onClick={confirmarCancelar}>
            {ficha.estado === 'ACTIVO' ? 'Salir sin guardar' : 'Descartar'}
          </Button>
        </DialogActions>
      </Dialog>
    </>
  )
}

// ======================= Paso 1: Datos generales (#17) =======================

function PasoDatos({ ficha, setDatos, errores, categorias, unidades, tiposSector }: {
  ficha: Ficha; setDatos: (c: Partial<Ficha['datos']>) => void; errores: Record<string, string>
  categorias: Categoria[]; unidades: Unidad[]; tiposSector: ProductoTipo[]
}) {
  const d = ficha.datos
  // Las categorías inactivas no se ofrecen, salvo la que ya tiene el producto
  const opciones = categorias.filter((c) => c.activa || c.id === d.categoriaId)
  return (
    <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', md: 'repeat(6, 1fr)' } }}>
      <TextField label="Nombre del producto *" value={d.nombre} onChange={(e) => setDatos({ nombre: e.target.value })}
        error={!!errores.nombre} helperText={errores.nombre} sx={{ gridColumn: { md: 'span 3' } }} />
      <TextField select label="Categoría *" value={d.categoriaId ?? ''} onChange={(e) => setDatos({ categoriaId: Number(e.target.value) })}
        error={!!errores.categoriaId} helperText={errores.categoriaId} sx={{ gridColumn: { md: 'span 3' } }}>
        {opciones.map((c) => <MenuItem key={c.id} value={c.id}>{c.nombre}</MenuItem>)}
      </TextField>
      <TextField select label="Tipo *" value={d.tipo} onChange={(e) => setDatos({ tipo: e.target.value as TipoProducto })}
        disabled={ficha.estado === 'ACTIVO' && d.tipo === 'SEMIELABORADO'}
        helperText={d.tipo === 'SEMIELABORADO' ? 'Se usa como ingrediente de otros productos; no tiene precio de venta.' : ' '}
        sx={{ gridColumn: { md: 'span 3' } }}>
        <MenuItem value="TERMINADO">Producto terminado</MenuItem>
        <MenuItem value="SEMIELABORADO">Semielaborado</MenuItem>
      </TextField>
      <TextField label="Código interno" value={d.codigo ?? ''} onChange={(e) => setDatos({ codigo: e.target.value })}
        error={!!errores.codigo} helperText={errores.codigo || ' '} sx={{ gridColumn: { md: 'span 3' } }} />
      <CampoNumero label="Rendimiento por lote *" value={d.rendimiento} onChange={(v) => setDatos({ rendimiento: v })}
        error={!!errores.rendimiento} helperText={errores.rendimiento} sx={{ gridColumn: { md: 'span 2' } }} />
      <TextField label="Unidad del rendimiento *" placeholder="frascos de 454 g" value={d.unidadRendimiento}
        onChange={(e) => setDatos({ unidadRendimiento: e.target.value })}
        error={!!errores.unidadRendimiento} helperText={errores.unidadRendimiento} sx={{ gridColumn: { md: 'span 2' } }} />
      <CampoNumero label="Merma del proceso *" value={d.mermaProceso} onChange={(v) => setDatos({ mermaProceso: v })}
        error={!!errores.mermaProceso} helperText={errores.mermaProceso}
        slotProps={{ input: { endAdornment: <InputAdornment position="end">%</InputAdornment> } }} sx={{ gridColumn: { md: 'span 2' } }} />
      {d.tipo === 'SEMIELABORADO' && (
        <TextField select label="Unidad de medida *" value={d.unidadId ?? ''} onChange={(e) => setDatos({ unidadId: Number(e.target.value) })}
          error={!!errores.unidadId} helperText={errores.unidadId || 'El costo se calcula por esta unidad (por ejemplo, por kg de pulpa).'}
          sx={{ gridColumn: { md: 'span 3' } }}>
          {unidades.map((u) => <MenuItem key={u.id} value={u.id}>{u.nombre} ({u.simbolo})</MenuItem>)}
        </TextField>
      )}
      {d.tipo === 'TERMINADO' && (
        <TextField select label="Tipo de producto del sector" value={d.productoTipoId ?? ''}
          onChange={(e) => setDatos({ productoTipoId: e.target.value === '' ? null : Number(e.target.value) })}
          error={!!errores.productoTipoId}
          helperText={errores.productoTipoId || 'Opcional. Sirve para comparar tu merma con otras empresas en la Comparativa, sin identificarte.'}
          sx={{ gridColumn: { md: 'span 6' } }}>
          <MenuItem value=""><em>Sin elegir</em></MenuItem>
          {tiposSector.map((t) => <MenuItem key={t.id} value={t.id}>{t.nombre}{t.rubro ? ` · ${t.rubro}` : ''}</MenuItem>)}
        </TextField>
      )}
      <TextField label="Descripción / observaciones" value={d.descripcion ?? ''} onChange={(e) => setDatos({ descripcion: e.target.value })}
        multiline minRows={2} sx={{ gridColumn: '1 / -1' }} />
    </Box>
  )
}

// ======================= Paso 2: Ingredientes (#18) =======================

function PasoIngredientes({ ficha, setFicha, costeo, unidades, insumos, semis }: {
  ficha: Ficha; setFicha: (f: Ficha) => void; costeo: Costeo | null; unidades: Unidad[]; insumos: Insumo[]; semis: ProductoFila[]
}) {
  const [opcion, setOpcion] = useState<Opcion | null>(null)
  const [cantidad, setCantidad] = useState<number | null>(null)
  const [unidadId, setUnidadId] = useState<number | ''>('')
  const [aviso, setAviso] = useState<string | null>(null)

  const opciones: Opcion[] = useMemo(() => [
    ...insumos.map((i) => ({ clave: `i${i.id}`, tipo: 'insumo' as const, id: i.id, nombre: i.nombre, unidadId: i.unidadId, detalle: `Insumo · $ ${pesos(i.precioUnitario)}/${i.unidadSimbolo}` })),
    ...semis.filter((s) => s.unidadId).map((s) => ({ clave: `s${s.id}`, tipo: 'semi' as const, id: s.id, nombre: s.nombre, unidadId: s.unidadId!, detalle: `Semielaborado · $ ${pesos(s.costoUnitario)}/${s.unidadSimbolo}` })),
  ], [insumos, semis])

  const unidad = (id: number) => unidades.find((u) => u.id === id)
  // Criterio 2: se puede cargar en una unidad equivalente (g en lugar de kg)
  const equivalentes = (unidadBase: number) => unidades.filter((u) => u.magnitud === unidad(unidadBase)?.magnitud)
  const unidadDe = (i: IngredienteFicha) => opciones.find((o) => (i.insumoId ? o.clave === `i${i.insumoId}` : o.clave === `s${i.semielaboradoId}`))

  const agregar = () => {
    if (!opcion || !cantidad || cantidad <= 0 || !unidadId) { setAviso('Elegí un ingrediente y una cantidad mayor a cero.'); return }
    const repetido = ficha.ingredientes.some((i) => (opcion.tipo === 'insumo' ? i.insumoId === opcion.id : i.semielaboradoId === opcion.id))
    if (repetido) { setAviso(`"${opcion.nombre}" ya está en la receta: modificá su cantidad en la tabla.`); return }
    setFicha({
      ...ficha,
      ingredientes: [...ficha.ingredientes, {
        insumoId: opcion.tipo === 'insumo' ? opcion.id : null, semielaboradoId: opcion.tipo === 'semi' ? opcion.id : null, cantidad, unidadId,
      }],
    })
    setOpcion(null); setCantidad(null); setUnidadId(''); setAviso(null)
  }

  const cambiar = (idx: number, c: Partial<IngredienteFicha>) =>
    setFicha({ ...ficha, ingredientes: ficha.ingredientes.map((i, k) => (k === idx ? { ...i, ...c } : i)) })

  const lineas = costeo && costeo.ingredientes.length === ficha.ingredientes.length ? costeo.ingredientes : null

  return (
    <>
      <Box sx={{ display: 'grid', gap: 1.5, gridTemplateColumns: { xs: '1fr', md: '3fr 1fr 1fr auto' }, alignItems: 'start', mb: 2 }}>
        <Autocomplete
          options={opciones} value={opcion} groupBy={(o) => (o.tipo === 'insumo' ? 'Insumos' : 'Semielaborados')}
          getOptionLabel={(o) => o.nombre} isOptionEqualToValue={(a, b) => a.clave === b.clave}
          onChange={(_, o) => { setOpcion(o); setUnidadId(o ? o.unidadId : '') }}
          renderOption={(props, o) => (
            <li {...props} key={o.clave}>
              <Box><Typography>{o.nombre}</Typography><Typography variant="caption" color="text.secondary">{o.detalle}</Typography></Box>
            </li>
          )}
          renderInput={(p) => <TextField {...p} label="Agregar insumo o semielaborado…" />}
          noOptionsText="No hay coincidencias"
        />
        <CampoNumero label="Cantidad" value={cantidad} onChange={setCantidad}
          onKeyDown={(e) => { if (e.key === 'Enter') agregar() }} />
        <TextField select label="Unidad" value={unidadId} onChange={(e) => setUnidadId(Number(e.target.value))} disabled={!opcion}>
          {opcion && equivalentes(opcion.unidadId).map((u) => <MenuItem key={u.id} value={u.id}>{u.simbolo}</MenuItem>)}
        </TextField>
        <Button variant="outlined" onClick={agregar} sx={{ height: 40 }}>+ Agregar</Button>
      </Box>
      {aviso && <Alert severity="info" sx={{ mb: 2 }} onClose={() => setAviso(null)}>{aviso}</Alert>}

      <Table size="small">
        <TableHead>
          <TableRow>
            <TableCell>Insumo</TableCell>
            <TableCell sx={{ width: 220 }}>Cantidad por lote</TableCell>
            <TableCell align="right">Precio unit. ($)</TableCell>
            <TableCell align="right">Merma</TableCell>
            <TableCell align="right">Costo ($)</TableCell>
            <TableCell align="center">Acciones</TableCell>
          </TableRow>
        </TableHead>
        <TableBody>
          {ficha.ingredientes.map((i, idx) => {
            const o = unidadDe(i)
            const l = lineas?.[idx]
            return (
              <TableRow key={`${i.insumoId ?? 's' + i.semielaboradoId}`}>
                <TableCell sx={{ fontWeight: 600 }}>
                  {o?.nombre ?? l?.nombre ?? '…'}
                  {i.semielaboradoId && <Typography component="span" variant="caption" color="info.main"> · semielaborado</Typography>}
                </TableCell>
                <TableCell>
                  <Box sx={{ display: 'flex', gap: 1 }}>
                    <CampoNumero size="small" value={i.cantidad} onChange={(v) => cambiar(idx, { cantidad: v ?? 0 })} sx={{ width: 110 }} />
                    <TextField select size="small" value={i.unidadId} onChange={(e) => cambiar(idx, { unidadId: Number(e.target.value) })} sx={{ width: 90 }}>
                      {o && equivalentes(o.unidadId).map((u) => <MenuItem key={u.id} value={u.id}>{u.simbolo}</MenuItem>)}
                    </TextField>
                  </Box>
                  {l && unidad(i.unidadId)?.simbolo !== l.unidad && (
                    <Typography variant="caption" color="text.secondary">= {numero(l.cantidad)} {l.unidad}</Typography>
                  )}
                </TableCell>
                <TableCell align="right">{l ? `${pesos(l.precioUnitario)}/${l.unidad}` : '—'}</TableCell>
                <TableCell align="right">{l ? `${numero(l.merma)} %` : '—'}</TableCell>
                <TableCell align="right">{l ? pesos(l.costo) : '—'}</TableCell>
                <TableCell align="center">
                  <Tooltip title="Quitar">
                    <IconButton size="small" onClick={() => setFicha({ ...ficha, ingredientes: ficha.ingredientes.filter((_, k) => k !== idx) })}>
                      <DeleteIcon fontSize="small" />
                    </IconButton>
                  </Tooltip>
                </TableCell>
              </TableRow>
            )
          })}
          {!ficha.ingredientes.length && (
            <TableRow><TableCell colSpan={6} align="center" sx={{ py: 4, color: 'text.secondary' }}>Todavía no agregaste ingredientes.</TableCell></TableRow>
          )}
        </TableBody>
      </Table>
      <Typography sx={{ textAlign: 'right', mt: 2 }}>
        Costo de materia prima por lote <b style={{ fontSize: 18, marginLeft: 8 }}>$ {pesos(costeo?.materiaPrima ?? 0)}</b>
      </Typography>
      <Typography variant="caption" color="text.secondary" component="p" sx={{ textAlign: 'right' }}>
        Costo = cantidad × precio unitario ÷ (1 − merma)
      </Typography>
    </>
  )
}

// ======================= Paso 3: Proceso (#19) =======================

function PasoProceso({ ficha, setFicha, costeo, puestos }: { ficha: Ficha; setFicha: (f: Ficha) => void; costeo: Costeo | null; puestos: Puesto[] }) {
  const lineas = costeo && costeo.manoObra.length === ficha.manoObra.length ? costeo.manoObra : null
  const avisos = (costeo?.avisos ?? []).filter((a) => a.includes('subestimado'))
  return (
    <>
      <Box sx={{ display: 'grid', gap: 3, gridTemplateColumns: { xs: '1fr', md: '3fr 2fr' } }}>
        <Box>
          <Typography variant="subtitle1" sx={{ fontWeight: 600, mb: 1 }}>Mano de obra</Typography>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Puesto</TableCell><TableCell sx={{ width: 110 }}>Horas/lote</TableCell>
                <TableCell align="right">Costo ($)</TableCell><TableCell />
              </TableRow>
            </TableHead>
            <TableBody>
              {ficha.manoObra.map((m, idx) => (
                <TableRow key={idx}>
                  <TableCell>
                    <TextField select size="small" fullWidth value={m.puestoId}
                      onChange={(e) => setFicha({ ...ficha, manoObra: ficha.manoObra.map((x, k) => (k === idx ? { ...x, puestoId: Number(e.target.value) } : x)) })}>
                      {puestos.map((p) => <MenuItem key={p.id} value={p.id}>{p.nombre} · $ {pesos(p.costoHora)}/h</MenuItem>)}
                    </TextField>
                  </TableCell>
                  <TableCell>
                    <CampoNumero size="small" value={m.horas}
                      onChange={(v) => setFicha({ ...ficha, manoObra: ficha.manoObra.map((x, k) => (k === idx ? { ...x, horas: v ?? 0 } : x)) })} />
                  </TableCell>
                  <TableCell align="right">{lineas ? pesos(lineas[idx].costo) : '—'}</TableCell>
                  <TableCell align="center">
                    <IconButton size="small" onClick={() => setFicha({ ...ficha, manoObra: ficha.manoObra.filter((_, k) => k !== idx) })}>
                      <DeleteIcon fontSize="small" />
                    </IconButton>
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
          <Button sx={{ mt: 1 }} disabled={!puestos.length}
            onClick={() => setFicha({ ...ficha, manoObra: [...ficha.manoObra, { puestoId: puestos[0].id, horas: 1 }] })}>
            + Agregar puesto
          </Button>
          {!puestos.length && <Typography variant="caption" color="text.secondary" component="p">Cargá puestos en "Mano de obra" para poder agregarlos.</Typography>}
        </Box>
        <Box>
          <Typography variant="subtitle1" sx={{ fontWeight: 600, mb: 1 }}>Energía por lote</Typography>
          <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: '1fr 1fr' }}>
            <CampoNumero label="Electricidad" value={ficha.kwh} onChange={(v) => setFicha({ ...ficha, kwh: v ?? 0 })}
              slotProps={{ input: { endAdornment: <InputAdornment position="end">kWh</InputAdornment> } }} />
            <CampoNumero label="Gas natural" value={ficha.gasM3} onChange={(v) => setFicha({ ...ficha, gasM3: v ?? 0 })}
              slotProps={{ input: { endAdornment: <InputAdornment position="end">m³</InputAdornment> } }} />
          </Box>
          <Typography variant="body2" color="text.secondary" sx={{ mt: 1.5 }}>
            Costo de energía: <b>$ {pesos(costeo?.energia ?? 0)}</b> (según precios de Mi empresa)
          </Typography>
        </Box>
      </Box>

      {avisos.map((a) => <Alert key={a} severity="warning" sx={{ mt: 2 }}>{a}</Alert>)}

      <Typography variant="subtitle1" sx={{ fontWeight: 600, mt: 3, mb: 1 }}>Resumen del lote</Typography>
      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr 1fr', md: 'repeat(4, 1fr)' } }}>
        <Resumen titulo="Materia prima" valor={costeo?.materiaPrima} />
        <Resumen titulo="Mano de obra" valor={costeo?.manoObraTotal} />
        <Resumen titulo="Energía" valor={costeo?.energia} />
        <Resumen titulo="Costo directo del lote" valor={costeo?.costoDirectoLote} destacado />
      </Box>
      {ficha.datos.tipo === 'SEMIELABORADO' && costeo?.costoUnitario != null && (
        <Alert severity="info" sx={{ mt: 2 }}>
          Costo por unidad de rendimiento (con gastos indirectos): <b>$ {pesos(costeo.costoUnitario)}</b> · {costeo.unidadesUtiles} unidades útiles por lote.
          Los semielaborados no tienen presentaciones: al guardar, el producto queda activo.
        </Alert>
      )}
    </>
  )
}

function Resumen({ titulo, valor, destacado }: { titulo: string; valor: number | null | undefined; destacado?: boolean }) {
  return (
    <Box sx={{ p: 2, borderRadius: 2, bgcolor: destacado ? 'primary.main' : 'action.hover', color: destacado ? 'primary.contrastText' : 'inherit' }}>
      <Typography variant="body2" sx={{ opacity: 0.8 }}>{titulo}</Typography>
      <Typography variant="h6">$ {pesos(valor ?? 0)}</Typography>
    </Box>
  )
}

// ======================= Paso 4: Presentaciones (#20) =======================

function PasoPresentaciones({ ficha, setFicha, costeo, envases }: { ficha: Ficha; setFicha: (f: Ficha) => void; costeo: Costeo | null; envases: Insumo[] }) {
  const cambiar = (idx: number, c: Partial<Ficha['presentaciones'][number]>) =>
    setFicha({ ...ficha, presentaciones: ficha.presentaciones.map((p, k) => (k === idx ? { ...p, ...c } : p)) })
  const envase = (id: number) => envases.find((e) => e.id === id)
  const resultados = costeo && costeo.presentaciones.length === ficha.presentaciones.length ? costeo.presentaciones : null

  return (
    <>
      {ficha.presentaciones.map((p, idx) => {
        const r = resultados?.[idx]
        return (
          <Box key={p.id ?? `n${idx}`} sx={{ display: 'grid', gap: 3, gridTemplateColumns: { xs: '1fr', lg: '3fr 2fr' }, mb: 3 }}>
            <Box>
              <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: '2fr 1fr auto', alignItems: 'start', mb: 1 }}>
                <TextField label="Presentación" value={p.nombre} onChange={(e) => cambiar(idx, { nombre: e.target.value })} />
                <CampoNumero label="Contiene" value={p.factor} onChange={(v) => cambiar(idx, { factor: v ?? 0 })}
                  helperText={`unidades de "${ficha.datos.unidadRendimiento}"`} />
                <Tooltip title={ficha.presentaciones.length > 1 ? 'Quitar presentación' : 'Tiene que haber al menos una'}>
                  <span>
                    <IconButton disabled={ficha.presentaciones.length <= 1} sx={{ mt: 1 }}
                      onClick={() => setFicha({ ...ficha, presentaciones: ficha.presentaciones.filter((_, k) => k !== idx) })}>
                      <DeleteIcon />
                    </IconButton>
                  </span>
                </Tooltip>
              </Box>
              <Table size="small">
                <TableHead>
                  <TableRow><TableCell>Envase</TableCell><TableCell sx={{ width: 100 }}>Cant.</TableCell><TableCell align="right">Costo ($)</TableCell><TableCell /></TableRow>
                </TableHead>
                <TableBody>
                  {p.envases.map((e, k) => (
                    <TableRow key={k}>
                      <TableCell>
                        <TextField select size="small" fullWidth value={e.envaseId}
                          onChange={(ev) => cambiar(idx, { envases: p.envases.map((x, j) => (j === k ? { ...x, envaseId: Number(ev.target.value) } : x)) })}>
                          {envases.map((en) => <MenuItem key={en.id} value={en.id}>{en.nombre}</MenuItem>)}
                        </TextField>
                      </TableCell>
                      <TableCell>
                        <CampoNumero size="small" value={e.cantidad}
                          onChange={(v) => cambiar(idx, { envases: p.envases.map((x, j) => (j === k ? { ...x, cantidad: v ?? 0 } : x)) })} />
                      </TableCell>
                      <TableCell align="right">{pesos((envase(e.envaseId)?.precioUnitario ?? 0) * e.cantidad)}</TableCell>
                      <TableCell align="center">
                        <IconButton size="small" onClick={() => cambiar(idx, { envases: p.envases.filter((_, j) => j !== k) })}><DeleteIcon fontSize="small" /></IconButton>
                      </TableCell>
                    </TableRow>
                  ))}
                  {!p.envases.length && (
                    <TableRow><TableCell colSpan={4} sx={{ color: 'text.secondary' }}>Sin envases (por ejemplo, venta a granel).</TableCell></TableRow>
                  )}
                </TableBody>
              </Table>
              <Button sx={{ mt: 1 }} disabled={!envases.length}
                onClick={() => cambiar(idx, { envases: [...p.envases, { envaseId: envases[0].id, cantidad: 1 }] })}>
                + Agregar envase
              </Button>
            </Box>

            <Box sx={{ p: 2, borderRadius: 2, bgcolor: 'action.hover', alignSelf: 'start' }}>
              <Typography variant="subtitle2" sx={{ mb: 1 }}>Costo unitario estimado · {p.nombre || 'presentación'}</Typography>
              <Fila texto="Costo directo" valor={r?.costoDirecto} />
              <Fila texto="Envase" valor={r?.costoEnvase} />
              <Fila texto="Gastos indirectos" valor={r?.costoIndirecto} />
              <Divider sx={{ my: 1 }} />
              <Fila texto="Costo total" valor={r?.costoTotal} fuerte />
              <Fila texto="Precio sugerido s/IVA" valor={r?.precioSugerido} fuerte color="primary.main" />
              <Fila texto="Precio sugerido c/IVA" valor={r?.precioSugeridoConIva} />
            </Box>
          </Box>
        )
      })}
      <Button variant="outlined" onClick={() => setFicha({ ...ficha, presentaciones: [...ficha.presentaciones, { id: null, nombre: '', factor: 1, envases: [] }] })}>
        + Nueva presentación
      </Button>

      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr 1fr', md: '200px 200px' }, mt: 3 }}>
        <CampoNumero label="Margen deseado" value={ficha.margen ?? costeo?.margen ?? null} onChange={(v) => setFicha({ ...ficha, margen: v })}
          helperText={costeo ? `Mínimo de la empresa: ${numero(costeo.margenMinimo)} %` : ' '}
          slotProps={{ input: { endAdornment: <InputAdornment position="end">%</InputAdornment> } }} />
        <CampoNumero label="Alícuota IVA" value={ficha.iva ?? costeo?.iva ?? null} onChange={(v) => setFicha({ ...ficha, iva: v })}
          slotProps={{ input: { endAdornment: <InputAdornment position="end">%</InputAdornment> } }} />
      </Box>
      {ficha.margen != null && costeo && ficha.margen < costeo.margenMinimo && (
        <Alert severity="warning" sx={{ mt: 2 }}>El margen deseado está por debajo del mínimo de la empresa: el producto va a figurar como "Bajo mínimo".</Alert>
      )}
    </>
  )
}

function Fila({ texto, valor, fuerte, color }: { texto: string; valor: number | null | undefined; fuerte?: boolean; color?: string }) {
  return (
    <Box sx={{ display: 'flex', justifyContent: 'space-between', py: 0.25, fontWeight: fuerte ? 700 : 400, color }}>
      <span>{texto}</span><span style={{ whiteSpace: 'nowrap', marginLeft: 12 }}>$ {pesos(valor)}</span>
    </Box>
  )
}

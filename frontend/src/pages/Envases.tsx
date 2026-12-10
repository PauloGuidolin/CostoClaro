import {
  Alert, Box, Button, Card, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, IconButton,
  InputAdornment, ListItemIcon, Menu, MenuItem, Snackbar, Table, TableBody, TableCell, TableHead, TablePagination,
  TableRow, TableSortLabel, TextField, ToggleButton, ToggleButtonGroup, Typography,
} from '@mui/material'
import MoreIcon from '@mui/icons-material/MoreVert'
import EditIcon from '@mui/icons-material/EditOutlined'
import HistoryIcon from '@mui/icons-material/TimelineOutlined'
import DeleteIcon from '@mui/icons-material/DeleteOutlined'
import SearchIcon from '@mui/icons-material/Search'
import { useEffect, useMemo, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type { Insumo, Opcion, TipoEnvase } from '../api/tipos'
import { useAuth } from '../auth/AuthContext'
import HistorialPrecios from '../components/HistorialPrecios'
import Titulo from '../components/Titulo'
import { useTabla } from '../components/useTabla'
import { fecha, hoyIso, normalizar, pesos } from '../utils/formato'

interface Formulario {
  id?: number
  nombre: string
  tipoEnvase: TipoEnvase | ''
  /** Cómo se compra: suelto (por unidad) o en pack/caja de varias unidades. */
  compra: 'UNIDAD' | 'PACK'
  /** Precio por unidad o precio del pack, según {@code compra}. */
  precio: string
  unidadesPorEmpaque: string
  proveedor: string
  fechaPrecio: string
}

type Columna = 'nombre' | 'tipo' | 'unidad' | 'precio' | 'proveedor' | 'fecha'
const COLUMNAS: [Columna, string, 'left' | 'right'][] = [
  ['nombre', 'Envase', 'left'], ['tipo', 'Tipo', 'left'], ['unidad', 'Se compra', 'left'],
  ['precio', 'Precio unitario ($)', 'right'], ['proveedor', 'Proveedor', 'left'], ['fecha', 'Últ. actualización', 'left'],
]

/** Historia #12: envases y embalajes. */
export default function Envases() {
  const { usuario } = useAuth()
  const puedeEditar = usuario?.rol === 'ADMIN_EMPRESA' || usuario?.rol === 'ENCARGADO_PRODUCCION'

  const navegar = useNavigate()
  const [lista, setLista] = useState<Insumo[]>([])
  const [tipos, setTipos] = useState<Opcion[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [params] = useSearchParams()
  const [busqueda, setBusqueda] = useState(params.get('buscar') ?? '')
  const [filtroTipo, setFiltroTipo] = useState('')

  const [menu, setMenu] = useState<{ ancla: HTMLElement; envase: Insumo } | null>(null)
  const [historial, setHistorial] = useState<Insumo | null>(null)
  const [baja, setBaja] = useState<Insumo | null>(null)
  const [form, setForm] = useState<Formulario | null>(null)
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [errorForm, setErrorForm] = useState<string | null>(null)

  const cargar = () => api.get<Insumo[]>('/envases').then(setLista).catch((e: ApiError) => setError(e.message))
  useEffect(() => {
    cargar()
    api.get<Opcion[]>('/envases/tipos').then(setTipos).catch(() => {})
  }, [])

  const filtradas = useMemo(() => lista.filter((e) =>
    normalizar(e.nombre + ' ' + (e.proveedor ?? '')).includes(normalizar(busqueda))
    && (!filtroTipo || e.tipoEnvase === filtroTipo),
  ), [lista, busqueda, filtroTipo])

  const tabla = useTabla<Insumo, Columna>(filtradas, {
    nombre: (e) => e.nombre, tipo: (e) => e.tipoEnvaseDescripcion, unidad: (e) => e.cantidadPorCompra,
    precio: (e) => e.precioUnitario, proveedor: (e) => e.proveedor, fecha: (e) => e.fechaPrecio,
  }, 'nombre', 8)

  const abrirNuevo = () => {
    setErrores({}); setErrorForm(null)
    setForm({ nombre: '', tipoEnvase: '', compra: 'PACK', precio: '', unidadesPorEmpaque: '', proveedor: '', fechaPrecio: hoyIso() })
  }

  const abrirEdicion = (e: Insumo) => {
    setErrores({}); setErrorForm(null)
    setForm({
      id: e.id, nombre: e.nombre, tipoEnvase: e.tipoEnvase ?? '',
      ...(e.cantidadPorCompra > 1
        ? { compra: 'PACK' as const, precio: String(e.precioCompra), unidadesPorEmpaque: String(e.cantidadPorCompra) }
        : { compra: 'UNIDAD' as const, precio: String(e.precioUnitario), unidadesPorEmpaque: '1' }),
      proveedor: e.proveedor ?? '', fechaPrecio: e.fechaPrecio,
    })
  }

  const guardar = async () => {
    if (!form) return
    const e: Record<string, string> = {}
    if (!form.nombre.trim()) e.nombre = 'Este campo es obligatorio'
    if (!form.tipoEnvase) e.tipoEnvase = 'Este campo es obligatorio'
    if (!(Number(form.precio) > 0)) e.precio = 'El precio debe ser mayor a cero'
    if (form.compra === 'PACK' && !(Number(form.unidadesPorEmpaque) >= 2)) e.unidadesPorEmpaque = 'Un pack tiene al menos 2 unidades'
    if (!form.fechaPrecio) e.fechaPrecio = 'Este campo es obligatorio'
    else if (form.fechaPrecio > hoyIso()) e.fechaPrecio = 'La fecha no puede ser futura'
    setErrores(e); setErrorForm(null)
    if (Object.keys(e).length) return

    const pack = form.compra === 'PACK'
    const cuerpo = {
      nombre: form.nombre, tipoEnvase: form.tipoEnvase, proveedor: form.proveedor, fechaPrecio: form.fechaPrecio,
      unidadesPorEmpaque: pack ? Number(form.unidadesPorEmpaque) : 1,
      precioEmpaque: pack ? Number(form.precio) : null,
      precioUnitario: pack ? null : Number(form.precio),
    }
    try {
      if (form.id) await api.put(`/envases/${form.id}`, cuerpo)
      else await api.post('/envases', cuerpo)
      setAviso(form.id ? 'Envase actualizado' : 'Envase creado')
      setForm(null); cargar()
    } catch (err) {
      if (err instanceof ApiError) {
        const campos = { ...err.campos }
        if (campos.precioUnitario || campos.precioEmpaque) campos.precio = campos.precioUnitario || campos.precioEmpaque
        setErrores(err.estado === 409 ? { ...campos, nombre: err.message } : campos)
        setErrorForm(err.message)
      }
    }
  }

  const darDeBaja = async () => {
    if (!baja) return
    try {
      await api.delete(`/envases/${baja.id}`)
      setAviso(`"${baja.nombre}" se dio de baja`)
      setBaja(null); cargar()
    } catch (e) {
      if (e instanceof ApiError) { setError(e.message); setBaja(null) }
    }
  }

  const exportar = () =>
    api.descargar('/envases/excel', 'envases.xlsx', { ids: tabla.ordenadas.map((e) => e.id) })
      .catch((e: ApiError) => setError(e.message))

  // Precio por unidad que resulta del pack (ej. 50 u a $ 7.000 → $ 140 c/u), para mostrarlo mientras se carga.
  const porUnidad = form && form.compra === 'PACK' && Number(form.precio) > 0 && Number(form.unidadesPorEmpaque) >= 1
    ? Number(form.precio) / Number(form.unidadesPorEmpaque) : null

  return (
    <>
      <Titulo
        titulo="Envases y embalajes"
        subtitulo="Frascos, tapas, etiquetas, bolsas y cajas"
        acciones={puedeEditar && (
          <Box sx={{ display: 'flex', gap: 1 }}>
            <Button variant="outlined" onClick={() => navegar('/app/envases/actualizar')} disabled={!lista.length}>Actualizar precios</Button>
            <Button variant="contained" onClick={abrirNuevo}>+ Nuevo envase</Button>
          </Box>
        )}
      />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Card sx={{ p: 2, mb: 2, display: 'grid', gridTemplateColumns: { xs: '1fr', md: '2fr 1fr auto' }, gap: 2, alignItems: 'center' }}>
        <TextField
          placeholder="Buscar envase o proveedor" value={busqueda} onChange={(e) => { setBusqueda(e.target.value); tabla.setPagina(0) }}
          slotProps={{ input: { startAdornment: <InputAdornment position="start"><SearchIcon fontSize="small" /></InputAdornment> } }}
        />
        <TextField select label="Tipo" value={filtroTipo} onChange={(e) => { setFiltroTipo(e.target.value); tabla.setPagina(0) }}>
          <MenuItem value="">Todos</MenuItem>
          {tipos.map((t) => <MenuItem key={t.valor} value={t.valor}>{t.descripcion}</MenuItem>)}
        </TextField>
        <Button variant="outlined" onClick={exportar} disabled={!filtradas.length}>Exportar Excel</Button>
      </Card>

      <Card>
        <Table size="small">
          <TableHead>
            <TableRow>
              {COLUMNAS.map(([c, texto, alinear]) => (
                <TableCell key={c} align={alinear}>
                  <TableSortLabel active={tabla.orden === c} direction={tabla.orden === c ? tabla.direccion : 'asc'} onClick={() => tabla.ordenarPor(c)}>
                    {texto}
                  </TableSortLabel>
                </TableCell>
              ))}
              <TableCell align="center">Acciones</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {tabla.visibles.map((e) => (
              <TableRow key={e.id} hover>
                <TableCell sx={{ fontWeight: 600 }}>{e.nombre}</TableCell>
                <TableCell>{e.tipoEnvaseDescripcion}</TableCell>
                <TableCell>{e.cantidadPorCompra > 1 ? `Pack x ${e.cantidadPorCompra.toLocaleString('es-AR')} · $ ${pesos(e.precioCompra)}` : 'Por unidad'}</TableCell>
                <TableCell align="right">{pesos(e.precioUnitario)}</TableCell>
                <TableCell>{e.proveedor ?? '—'}</TableCell>
                <TableCell sx={{ color: e.desactualizado ? 'warning.main' : undefined }}>{fecha(e.fechaPrecio)}</TableCell>
                <TableCell align="center">
                  <IconButton size="small" aria-label={`Acciones de ${e.nombre}`} onClick={(ev) => setMenu({ ancla: ev.currentTarget, envase: e })}>
                    <MoreIcon fontSize="small" />
                  </IconButton>
                </TableCell>
              </TableRow>
            ))}
            {!filtradas.length && (
              <TableRow>
                <TableCell colSpan={7} align="center" sx={{ py: 4, color: 'text.secondary' }}>
                  {lista.length ? 'Ningún envase coincide con los filtros.' : 'Todavía no cargaste envases.'}
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
        <TablePagination
          component="div" count={filtradas.length} page={tabla.pagina} rowsPerPage={tabla.porPagina} rowsPerPageOptions={[]}
          onPageChange={(_, p) => tabla.setPagina(p)}
          labelDisplayedRows={({ from, to, count }) => `Mostrando ${from}-${to} de ${count}`}
        />
      </Card>

      <Menu anchorEl={menu?.ancla} open={!!menu} onClose={() => setMenu(null)}>
        {puedeEditar && (
          <MenuItem onClick={() => { if (menu) abrirEdicion(menu.envase); setMenu(null) }}>
            <ListItemIcon><EditIcon fontSize="small" /></ListItemIcon>Editar
          </MenuItem>
        )}
        <MenuItem onClick={() => { setHistorial(menu?.envase ?? null); setMenu(null) }}>
          <ListItemIcon><HistoryIcon fontSize="small" /></ListItemIcon>Ver historial
        </MenuItem>
        {puedeEditar && (
          <MenuItem onClick={() => { setBaja(menu?.envase ?? null); setMenu(null) }} sx={{ color: 'error.main' }}>
            <ListItemIcon><DeleteIcon fontSize="small" color="error" /></ListItemIcon>Dar de baja
          </MenuItem>
        )}
      </Menu>

      <HistorialPrecios base="envases" item={historial} onClose={() => setHistorial(null)} />

      <Dialog open={!!baja} onClose={() => setBaja(null)}>
        <DialogTitle>¿Dar de baja "{baja?.nombre}"?</DialogTitle>
        <DialogContent>
          <DialogContentText>El envase deja de aparecer en la lista. Su historial de precios se conserva.</DialogContentText>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setBaja(null)}>Cancelar</Button>
          <Button color="error" variant="contained" onClick={darDeBaja}>Dar de baja</Button>
        </DialogActions>
      </Dialog>

      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="sm">
        <DialogTitle>{form?.id ? 'Editar envase' : 'Nuevo envase'}</DialogTitle>
        {form && (
          <DialogContent sx={{ pt: '8px !important' }}>
            <TextField label="Nombre *" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })}
              error={!!errores.nombre} helperText={errores.nombre || ' '} />
            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, columnGap: 2 }}>
              <TextField select label="Tipo *" value={form.tipoEnvase} onChange={(e) => setForm({ ...form, tipoEnvase: e.target.value as TipoEnvase })}
                error={!!errores.tipoEnvase} helperText={errores.tipoEnvase || ' '}>
                {tipos.map((t) => <MenuItem key={t.valor} value={t.valor}>{t.descripcion}</MenuItem>)}
              </TextField>
              <TextField label="Fecha del precio *" type="date" value={form.fechaPrecio}
                onChange={(e) => setForm({ ...form, fechaPrecio: e.target.value })}
                error={!!errores.fechaPrecio} helperText={errores.fechaPrecio || ' '}
                slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: hoyIso() } }} />
            </Box>
            <Typography variant="body2" sx={{ fontWeight: 600, mb: 1 }}>¿Cómo lo comprás?</Typography>
            <ToggleButtonGroup exclusive size="small" color="primary" value={form.compra} sx={{ mb: 2 }}
              onChange={(_, v) => v && setForm({ ...form, compra: v, precio: '', unidadesPorEmpaque: v === 'PACK' ? '' : '1' })}>
              <ToggleButton value="PACK" sx={{ px: 2 }}>En pack o caja</ToggleButton>
              <ToggleButton value="UNIDAD" sx={{ px: 2 }}>Por unidad</ToggleButton>
            </ToggleButtonGroup>
            {form.compra === 'PACK' ? (
              <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr' }, columnGap: 2 }}>
                <TextField label="Unidades por pack *" type="number" value={form.unidadesPorEmpaque} placeholder="Ej.: 50"
                  onChange={(e) => setForm({ ...form, unidadesPorEmpaque: e.target.value })}
                  error={!!errores.unidadesPorEmpaque} helperText={errores.unidadesPorEmpaque || ' '}
                  slotProps={{ input: { endAdornment: <InputAdornment position="end">u</InputAdornment> }, htmlInput: { min: 2, step: 1 } }} />
                <TextField label="Precio del pack *" type="number" value={form.precio}
                  onChange={(e) => setForm({ ...form, precio: e.target.value })}
                  error={!!errores.precio}
                  helperText={errores.precio || (porUnidad !== null ? `= $ ${pesos(porUnidad)} por unidad` : ' ')}
                  slotProps={{ input: { startAdornment: <InputAdornment position="start">$</InputAdornment> }, htmlInput: { min: 0, step: 'any' } }} />
              </Box>
            ) : (
              <TextField label="Precio por unidad *" type="number" value={form.precio}
                onChange={(e) => setForm({ ...form, precio: e.target.value })}
                error={!!errores.precio} helperText={errores.precio || ' '}
                slotProps={{ input: { startAdornment: <InputAdornment position="start">$</InputAdornment> }, htmlInput: { min: 0, step: 'any' } }} />
            )}
            <TextField label="Proveedor" value={form.proveedor} onChange={(e) => setForm({ ...form, proveedor: e.target.value })} helperText=" " />
            {form.id && (
              <Typography sx={{ fontSize: 13, color: 'text.secondary', mb: 1 }}>
                Si cambiás el precio o la fecha, se agrega un registro nuevo al historial.
              </Typography>
            )}
            {errorForm && <Alert severity="error">{errorForm}</Alert>}
          </DialogContent>
        )}
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={guardar}>Guardar envase</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={3000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

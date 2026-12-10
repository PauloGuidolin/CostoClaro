import {
  Alert, Autocomplete, Box, Button, Card, Chip, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle,
  IconButton, InputAdornment, ListItemIcon, Menu, MenuItem, Snackbar, Table, TableBody, TableCell, TableHead,
  TablePagination, TableRow, TableSortLabel, TextField, Typography,
} from '@mui/material'
import MoreIcon from '@mui/icons-material/MoreVert'
import EditIcon from '@mui/icons-material/EditOutlined'
import HistoryIcon from '@mui/icons-material/TimelineOutlined'
import DeleteIcon from '@mui/icons-material/DeleteOutlined'
import SearchIcon from '@mui/icons-material/Search'
import { useEffect, useMemo, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type { Insumo, Unidad } from '../api/tipos'
import { useAuth } from '../auth/AuthContext'
import HistorialPrecios from '../components/HistorialPrecios'
import Titulo from '../components/Titulo'
import { useTabla } from '../components/useTabla'
import { fecha, hoyIso, normalizar, numero, pesos } from '../utils/formato'

interface Formulario {
  id?: number
  nombre: string
  categoria: string
  unidadId: number | ''
  unidadCompra: string
  precioCompra: string
  cantidadPorCompra: string
  merma: string
  proveedor: string
  fechaPrecio: string
}

type Columna = 'nombre' | 'categoria' | 'unidad' | 'precio' | 'merma' | 'fecha' | 'estado'
const COLUMNAS: [Columna, string, 'left' | 'right'][] = [
  ['nombre', 'Insumo', 'left'], ['categoria', 'Categoría', 'left'], ['unidad', 'Unidad', 'left'],
  ['precio', 'Precio ($)', 'right'], ['merma', 'Merma', 'right'], ['fecha', 'Últ. actualización', 'left'], ['estado', 'Estado', 'left'],
]

/** Historias #8 (página de insumos), #9 (alta y edición) y #10 (historial). */
export default function Insumos() {
  const { usuario } = useAuth()
  const navegar = useNavigate()
  const puedeEditar = usuario?.rol === 'ADMIN_EMPRESA' || usuario?.rol === 'ENCARGADO_PRODUCCION'

  const [lista, setLista] = useState<Insumo[]>([])
  const [unidades, setUnidades] = useState<Unidad[]>([])
  const [categorias, setCategorias] = useState<string[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)

  const [params] = useSearchParams()
  const [busqueda, setBusqueda] = useState(params.get('buscar') ?? '')
  const [filtroCategoria, setFiltroCategoria] = useState('')
  const [filtroEstado, setFiltroEstado] = useState<'' | 'AL_DIA' | 'DESACTUALIZADO'>((params.get('estado') as 'DESACTUALIZADO' | null) ?? '')

  const [menu, setMenu] = useState<{ ancla: HTMLElement; insumo: Insumo } | null>(null)
  const [historial, setHistorial] = useState<Insumo | null>(null)
  const [baja, setBaja] = useState<Insumo | null>(null)
  const [form, setForm] = useState<Formulario | null>(null)
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [errorForm, setErrorForm] = useState<string | null>(null)

  const cargar = () => {
    api.get<Insumo[]>('/insumos').then(setLista).catch((e: ApiError) => setError(e.message))
    api.get<string[]>('/insumos/categorias').then(setCategorias).catch(() => {})
  }
  useEffect(() => {
    cargar()
    api.get<Unidad[]>('/unidades').then(setUnidades).catch((e: ApiError) => setError(e.message))
  }, [])

  // Filtros en tiempo real (criterio 3)
  const filtradas = useMemo(() => lista.filter((i) =>
    normalizar(i.nombre + ' ' + (i.proveedor ?? '')).includes(normalizar(busqueda))
    && (!filtroCategoria || i.categoria === filtroCategoria)
    && (!filtroEstado || (filtroEstado === 'DESACTUALIZADO') === i.desactualizado),
  ), [lista, busqueda, filtroCategoria, filtroEstado])

  const tabla = useTabla<Insumo, Columna>(filtradas, {
    nombre: (i) => i.nombre, categoria: (i) => i.categoria, unidad: (i) => i.unidadSimbolo,
    precio: (i) => i.precioUnitario, merma: (i) => i.merma, fecha: (i) => i.fechaPrecio, estado: (i) => i.desactualizado,
  }, 'nombre', 8)

  // ---------- Alta / edición ----------

  const abrirNuevo = () => {
    setErrores({}); setErrorForm(null)
    setForm({
      nombre: '', categoria: '', unidadId: unidades.find((u) => u.simbolo === 'kg')?.id ?? '', unidadCompra: '',
      precioCompra: '', cantidadPorCompra: '1', merma: '0', proveedor: '', fechaPrecio: hoyIso(),
    })
  }

  const abrirEdicion = (i: Insumo) => {
    setErrores({}); setErrorForm(null)
    setForm({
      id: i.id, nombre: i.nombre, categoria: i.categoria ?? '', unidadId: i.unidadId, unidadCompra: i.unidadCompra ?? '',
      precioCompra: String(i.precioCompra), cantidadPorCompra: String(i.cantidadPorCompra), merma: String(i.merma),
      proveedor: i.proveedor ?? '', fechaPrecio: i.fechaPrecio,
    })
  }

  const validar = (f: Formulario) => {
    const e: Record<string, string> = {}
    if (!f.nombre.trim()) e.nombre = 'Este campo es obligatorio'
    if (!f.categoria.trim()) e.categoria = 'Este campo es obligatorio'
    if (!f.unidadCompra.trim()) e.unidadCompra = 'Este campo es obligatorio'
    if (f.unidadId === '') e.unidadId = 'Este campo es obligatorio'
    if (!(Number(f.precioCompra) > 0)) e.precioCompra = 'El precio debe ser mayor a cero'
    if (!(Number(f.cantidadPorCompra) > 0)) e.cantidadPorCompra = 'Debe ser mayor a cero'
    const merma = Number(f.merma)
    if (f.merma === '' || Number.isNaN(merma) || merma < 0 || merma > 99) e.merma = 'La merma debe estar entre 0 % y 99 %'
    if (!f.fechaPrecio) e.fechaPrecio = 'Este campo es obligatorio'
    else if (f.fechaPrecio > hoyIso()) e.fechaPrecio = 'La fecha no puede ser futura'
    return e
  }

  const guardar = async () => {
    if (!form) return
    const e = validar(form)
    setErrores(e); setErrorForm(null)
    if (Object.keys(e).length) return
    const cuerpo = {
      ...form,
      precioCompra: Number(form.precioCompra),
      cantidadPorCompra: Number(form.cantidadPorCompra),
      merma: Number(form.merma),
    }
    try {
      if (form.id) await api.put(`/insumos/${form.id}`, cuerpo)
      else await api.post('/insumos', cuerpo)
      setAviso(form.id ? 'Insumo actualizado' : 'Insumo creado')
      setForm(null); cargar()
    } catch (err) {
      if (err instanceof ApiError) {
        setErrores(err.campos)
        if (err.estado === 409) setErrores({ ...err.campos, nombre: err.message })
        setErrorForm(err.message)
      }
    }
  }

  const darDeBaja = async () => {
    if (!baja) return
    try {
      await api.delete(`/insumos/${baja.id}`)
      setAviso(`"${baja.nombre}" se dio de baja`)
      setBaja(null); cargar()
    } catch (e) {
      if (e instanceof ApiError) { setError(e.message); setBaja(null) }
    }
  }

  const exportar = () =>
    api.descargar('/insumos/excel', 'insumos.xlsx', { ids: tabla.ordenadas.map((i) => i.id) })
      .catch((e: ApiError) => setError(e.message))

  const unidadUso = unidades.find((u) => u.id === form?.unidadId)
  const precioPorUnidad = form && Number(form.precioCompra) > 0 && Number(form.cantidadPorCompra) > 0
    ? Number(form.precioCompra) / Number(form.cantidadPorCompra) : null

  return (
    <>
      <Titulo
        titulo="Insumos"
        subtitulo="Materias primas e insumos que usás en tus recetas"
        acciones={puedeEditar && (
          <Box sx={{ display: 'flex', gap: 1 }}>
            <Button variant="outlined" onClick={() => navegar('/app/insumos/actualizar')} disabled={!lista.length}>Actualizar precios</Button>
            <Button variant="contained" onClick={abrirNuevo}>+ Nuevo insumo</Button>
          </Box>
        )}
      />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Card sx={{ p: 2, mb: 2, display: 'grid', gridTemplateColumns: { xs: '1fr', md: '2fr 1fr 1fr auto' }, gap: 2, alignItems: 'center' }}>
        <TextField
          placeholder="Buscar insumo o proveedor" value={busqueda} onChange={(e) => { setBusqueda(e.target.value); tabla.setPagina(0) }}
          slotProps={{ input: { startAdornment: <InputAdornment position="start"><SearchIcon fontSize="small" /></InputAdornment> } }}
        />
        <TextField select label="Categoría" value={filtroCategoria} onChange={(e) => { setFiltroCategoria(e.target.value); tabla.setPagina(0) }}>
          <MenuItem value="">Todas</MenuItem>
          {categorias.map((c) => <MenuItem key={c} value={c}>{c}</MenuItem>)}
        </TextField>
        <TextField select label="Estado del precio" value={filtroEstado} onChange={(e) => { setFiltroEstado(e.target.value as typeof filtroEstado); tabla.setPagina(0) }}>
          <MenuItem value="">Todos</MenuItem>
          <MenuItem value="AL_DIA">Al día</MenuItem>
          <MenuItem value="DESACTUALIZADO">Desactualizado</MenuItem>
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
            {tabla.visibles.map((i) => (
              <TableRow key={i.id} hover>
                <TableCell sx={{ fontWeight: 600 }}>{i.nombre}</TableCell>
                <TableCell>{i.categoria}</TableCell>
                <TableCell>{i.unidadSimbolo}</TableCell>
                <TableCell align="right">{pesos(i.precioUnitario)}</TableCell>
                <TableCell align="right">{numero(i.merma)} %</TableCell>
                <TableCell>{fecha(i.fechaPrecio)}</TableCell>
                <TableCell>
                  <Chip size="small" variant="outlined" label={i.desactualizado ? 'Desactualizado' : 'Al día'} color={i.desactualizado ? 'warning' : 'success'} />
                </TableCell>
                <TableCell align="center">
                  <IconButton size="small" aria-label={`Acciones de ${i.nombre}`} onClick={(e) => setMenu({ ancla: e.currentTarget, insumo: i })}>
                    <MoreIcon fontSize="small" />
                  </IconButton>
                </TableCell>
              </TableRow>
            ))}
            {!filtradas.length && (
              <TableRow>
                <TableCell colSpan={8} align="center" sx={{ py: 4, color: 'text.secondary' }}>
                  {lista.length ? 'Ningún insumo coincide con los filtros.' : 'Todavía no cargaste insumos.'}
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

      {/* Acciones por fila (criterio 5) */}
      <Menu anchorEl={menu?.ancla} open={!!menu} onClose={() => setMenu(null)}>
        {puedeEditar && (
          <MenuItem onClick={() => { if (menu) abrirEdicion(menu.insumo); setMenu(null) }}>
            <ListItemIcon><EditIcon fontSize="small" /></ListItemIcon>Editar
          </MenuItem>
        )}
        <MenuItem onClick={() => { setHistorial(menu?.insumo ?? null); setMenu(null) }}>
          <ListItemIcon><HistoryIcon fontSize="small" /></ListItemIcon>Ver historial
        </MenuItem>
        {puedeEditar && (
          <MenuItem onClick={() => { setBaja(menu?.insumo ?? null); setMenu(null) }} sx={{ color: 'error.main' }}>
            <ListItemIcon><DeleteIcon fontSize="small" color="error" /></ListItemIcon>Dar de baja
          </MenuItem>
        )}
      </Menu>

      <HistorialPrecios base="insumos" item={historial} onClose={() => setHistorial(null)} />

      <Dialog open={!!baja} onClose={() => setBaja(null)}>
        <DialogTitle>¿Dar de baja "{baja?.nombre}"?</DialogTitle>
        <DialogContent>
          <DialogContentText>El insumo deja de aparecer en la lista. Su historial de precios se conserva.</DialogContentText>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setBaja(null)}>Cancelar</Button>
          <Button color="error" variant="contained" onClick={darDeBaja}>Dar de baja</Button>
        </DialogActions>
      </Dialog>

      {/* Alta y edición (historia #9) */}
      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="sm">
        <DialogTitle>{form?.id ? 'Editar insumo' : 'Nuevo insumo'}</DialogTitle>
        {form && (
          <DialogContent sx={{ pt: '8px !important' }}>
            <TextField label="Nombre *" value={form.nombre} onChange={(e) => setForm({ ...form, nombre: e.target.value })}
              error={!!errores.nombre} helperText={errores.nombre || ' '} />
            <Autocomplete
              freeSolo options={categorias} value={form.categoria}
              onInputChange={(_, v) => setForm({ ...form, categoria: v })}
              renderInput={(p) => <TextField {...p} label="Categoría *" error={!!errores.categoria} helperText={errores.categoria || 'Elegí una existente o escribí una nueva'} />}
            />
            <Box sx={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 2, mt: 1 }}>
              <TextField label="Unidad de compra *" placeholder="Ej.: Cajón (20 kg)" value={form.unidadCompra}
                onChange={(e) => setForm({ ...form, unidadCompra: e.target.value })}
                error={!!errores.unidadCompra} helperText={errores.unidadCompra || ' '} />
              <TextField label="Precio de compra *" type="number" value={form.precioCompra}
                onChange={(e) => setForm({ ...form, precioCompra: e.target.value })}
                error={!!errores.precioCompra} helperText={errores.precioCompra || ' '}
                slotProps={{ input: { startAdornment: <InputAdornment position="start">$</InputAdornment> }, htmlInput: { min: 0, step: 'any' } }} />
              <TextField label="Equivale a *" type="number" value={form.cantidadPorCompra}
                onChange={(e) => setForm({ ...form, cantidadPorCompra: e.target.value })}
                error={!!errores.cantidadPorCompra} helperText={errores.cantidadPorCompra || 'Cantidad en unidad de uso'}
                slotProps={{ htmlInput: { min: 0, step: 'any' } }} />
              <TextField select label="Unidad de uso *" value={form.unidadId}
                onChange={(e) => setForm({ ...form, unidadId: Number(e.target.value) })}
                error={!!errores.unidadId} helperText={errores.unidadId || 'La que usás en las recetas'}>
                {unidades.map((u) => <MenuItem key={u.id} value={u.id}>{u.nombre} ({u.simbolo})</MenuItem>)}
              </TextField>
            </Box>
            <Box sx={{ bgcolor: '#eef7f4', borderRadius: 2, px: 2, py: 1.5, my: 1.5 }}>
              <Typography sx={{ fontSize: 13, color: 'text.secondary' }}>Precio por unidad de uso</Typography>
              <Typography sx={{ fontSize: 20, fontWeight: 700, color: 'primary.dark' }}>
                {precioPorUnidad !== null ? `$ ${pesos(precioPorUnidad)}/${unidadUso?.simbolo ?? ''}` : '—'}
              </Typography>
            </Box>
            <Box sx={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 2 }}>
              <TextField label="Merma *" type="number" value={form.merma}
                onChange={(e) => setForm({ ...form, merma: e.target.value })}
                error={!!errores.merma} helperText={errores.merma || ' '}
                slotProps={{ input: { endAdornment: <InputAdornment position="end">%</InputAdornment> }, htmlInput: { min: 0, max: 99, step: 'any' } }} />
              <TextField label="Fecha del precio *" type="date" value={form.fechaPrecio}
                onChange={(e) => setForm({ ...form, fechaPrecio: e.target.value })}
                error={!!errores.fechaPrecio} helperText={errores.fechaPrecio || ' '}
                slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: hoyIso() } }} />
            </Box>
            <TextField label="Proveedor" value={form.proveedor} onChange={(e) => setForm({ ...form, proveedor: e.target.value })}
              helperText={errores.proveedor || ' '} />
            <Typography sx={{ fontSize: 13, color: 'text.secondary', mb: 1 }}>
              La merma representa la parte del insumo que se pierde (carozo, cáscara, descarte). Se usa para calcular la cantidad real a comprar.
              {form.id && ' Si cambiás el precio o la fecha, se agrega un registro nuevo al historial.'}
            </Typography>
            {errorForm && <Alert severity="error">{errorForm}</Alert>}
          </DialogContent>
        )}
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={guardar}>Guardar insumo</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={3000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

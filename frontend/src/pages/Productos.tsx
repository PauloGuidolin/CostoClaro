import {
  Alert, Box, Button, Card, Chip, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, IconButton,
  InputAdornment, Link, ListItemIcon, Menu, MenuItem, Snackbar, Table, TableBody, TableCell, TableHead, TablePagination,
  TableRow, TableSortLabel, TextField,
} from '@mui/material'
import MoreIcon from '@mui/icons-material/MoreVert'
import EditIcon from '@mui/icons-material/EditOutlined'
import CopyIcon from '@mui/icons-material/ContentCopyOutlined'
import DeleteIcon from '@mui/icons-material/DeleteOutlined'
import SearchIcon from '@mui/icons-material/Search'
import { useEffect, useMemo, useState } from 'react'
import { Link as RouterLink, useNavigate, useSearchParams } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type { Categoria, EstadoMargen, Ficha, ProductoFila, TipoProducto } from '../api/tipos'
import { useAuth } from '../auth/AuthContext'
import Titulo from '../components/Titulo'
import { useTabla } from '../components/useTabla'
import { normalizar, pesos } from '../utils/formato'

type Columna = 'nombre' | 'categoria' | 'costo' | 'precio' | 'margen'

const ESTADOS: Record<EstadoMargen, { texto: string; color: 'success' | 'error' | 'default' | 'info' | 'warning' }> = {
  EN_MARGEN: { texto: 'En margen', color: 'success' },
  BAJO_MINIMO: { texto: 'Bajo mínimo', color: 'error' },
  SEMIELABORADO: { texto: 'Semielaborado', color: 'info' },
  BORRADOR: { texto: 'Borrador', color: 'warning' },
  SIN_COSTO: { texto: 'Sin costo', color: 'default' },
}

/** Historia #16: productos con su costo, precio y margen. */
export default function Productos() {
  const { usuario } = useAuth()
  const navegar = useNavigate()
  const puedeEditar = usuario?.rol === 'ADMIN_EMPRESA' || usuario?.rol === 'ENCARGADO_PRODUCCION'

  const [lista, setLista] = useState<ProductoFila[]>([])
  const [categorias, setCategorias] = useState<Categoria[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [buscar, setBuscar] = useState('')
  const [categoria, setCategoria] = useState<number | ''>('')
  const [tipo, setTipo] = useState<TipoProducto | ''>('')
  const [params] = useSearchParams()
  const [estado, setEstado] = useState<EstadoMargen | ''>((params.get('estado') as EstadoMargen | null) ?? '')
  const [menu, setMenu] = useState<{ ancla: HTMLElement; producto: ProductoFila } | null>(null)
  const [baja, setBaja] = useState<ProductoFila | null>(null)

  const cargar = () => api.get<ProductoFila[]>('/productos').then(setLista).catch((e: ApiError) => setError(e.message))
  useEffect(() => {
    cargar()
    api.get<Categoria[]>('/categorias').then(setCategorias).catch(() => {})
  }, [])

  // Criterio 4: los filtros se aplican en tiempo real
  const filtradas = useMemo(() => lista.filter((p) =>
    (!buscar || normalizar(p.nombre).includes(normalizar(buscar)) || normalizar(p.codigo).includes(normalizar(buscar)))
    && (categoria === '' || p.categoriaId === categoria)
    && (tipo === '' || p.tipo === tipo)
    && (estado === '' || p.estadoMargen === estado)), [lista, buscar, categoria, tipo, estado])

  const tabla = useTabla<ProductoFila, Columna>(filtradas, {
    nombre: (p) => p.nombre, categoria: (p) => p.categoria, costo: (p) => p.costoUnitario,
    precio: (p) => p.precioVenta, margen: (p) => p.margenReal,
  }, 'nombre')

  const duplicar = async (p: ProductoFila) => {
    setMenu(null)
    try {
      const copia = await api.post<Ficha>(`/productos/${p.id}/duplicar`)
      setAviso(`Se creó "${copia.datos.nombre}"`)
      cargar()
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
  }

  const confirmarBaja = async () => {
    if (!baja) return
    try {
      await api.delete(`/productos/${baja.id}`)
      setAviso(baja.estado === 'BORRADOR' ? 'Borrador descartado' : 'Producto dado de baja')
      cargar()
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
    setBaja(null)
  }

  const encabezado = (c: Columna, texto: string, derecha = false) => (
    <TableCell align={derecha ? 'right' : 'left'} sortDirection={tabla.orden === c ? tabla.direccion : false}>
      <TableSortLabel active={tabla.orden === c} direction={tabla.orden === c ? tabla.direccion : 'asc'} onClick={() => tabla.ordenarPor(c)}>
        {texto}
      </TableSortLabel>
    </TableCell>
  )

  return (
    <>
      <Titulo titulo="Productos" subtitulo="Costo, precio y margen de cada producto"
        acciones={puedeEditar && <Button variant="contained" onClick={() => navegar('/app/productos/nuevo')}>+ Nuevo producto</Button>} />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Card>
        <Box sx={{ p: 2, display: 'grid', gap: 1.5, gridTemplateColumns: { xs: '1fr', md: '2fr 1fr 1fr 1fr' } }}>
          <TextField placeholder="Buscar producto" value={buscar} onChange={(e) => setBuscar(e.target.value)}
            slotProps={{ input: { startAdornment: <InputAdornment position="start"><SearchIcon fontSize="small" /></InputAdornment> } }} />
          <TextField select label="Categoría" value={categoria} onChange={(e) => setCategoria(e.target.value === '' ? '' : Number(e.target.value))}>
            <MenuItem value="">Todas</MenuItem>
            {categorias.map((c) => <MenuItem key={c.id} value={c.id}>{c.nombre}</MenuItem>)}
          </TextField>
          <TextField select label="Tipo" value={tipo} onChange={(e) => setTipo(e.target.value as TipoProducto | '')}>
            <MenuItem value="">Todos</MenuItem>
            <MenuItem value="TERMINADO">Producto terminado</MenuItem>
            <MenuItem value="SEMIELABORADO">Semielaborado</MenuItem>
          </TextField>
          <TextField select label="Estado de margen" value={estado} onChange={(e) => setEstado(e.target.value as EstadoMargen | '')}>
            <MenuItem value="">Todos</MenuItem>
            {(Object.keys(ESTADOS) as EstadoMargen[]).map((k) => <MenuItem key={k} value={k}>{ESTADOS[k].texto}</MenuItem>)}
          </TextField>
        </Box>

        <Table size="small">
          <TableHead>
            <TableRow>
              {encabezado('nombre', 'Producto')}
              {encabezado('categoria', 'Categoría')}
              {encabezado('costo', 'Costo unit. ($)', true)}
              {encabezado('precio', 'Precio s/IVA ($)', true)}
              {encabezado('margen', 'Margen', true)}
              <TableCell>Estado</TableCell>
              {puedeEditar && <TableCell align="center">Acciones</TableCell>}
            </TableRow>
          </TableHead>
          <TableBody>
            {tabla.visibles.map((p) => (
              <TableRow key={p.id} hover>
                <TableCell>
                  {/* Criterio 5: el nombre abre la hoja de costos (los borradores abren la ficha) */}
                  <Link component={RouterLink} underline="hover" sx={{ fontWeight: 600 }}
                    to={p.estado === 'BORRADOR' && puedeEditar ? `/app/productos/${p.id}/editar` : `/app/productos/${p.id}`}>
                    {p.nombre}
                  </Link>
                  {p.presentacion && p.cantidadPresentaciones > 1 && (
                    <Box component="span" sx={{ color: 'text.secondary', fontSize: 12, ml: 1 }}>
                      {p.presentacion} (+{p.cantidadPresentaciones - 1})
                    </Box>
                  )}
                </TableCell>
                <TableCell>{p.categoria}</TableCell>
                <TableCell align="right">
                  {pesos(p.costoUnitario)}
                  {p.tipo === 'SEMIELABORADO' && p.unidadSimbolo && <Box component="span" sx={{ color: 'text.secondary' }}> /{p.unidadSimbolo}</Box>}
                </TableCell>
                <TableCell align="right">{p.tipo === 'SEMIELABORADO' ? '—' : pesos(p.precioVenta)}</TableCell>
                <TableCell align="right">{p.margenReal == null ? '—' : `${p.margenReal.toLocaleString('es-AR', { maximumFractionDigits: 1 })} %`}</TableCell>
                <TableCell>
                  <Chip size="small" variant="outlined" label={ESTADOS[p.estadoMargen].texto} color={ESTADOS[p.estadoMargen].color} />
                </TableCell>
                {puedeEditar && (
                  <TableCell align="center">
                    <IconButton size="small" onClick={(e) => setMenu({ ancla: e.currentTarget, producto: p })}><MoreIcon fontSize="small" /></IconButton>
                  </TableCell>
                )}
              </TableRow>
            ))}
            {!tabla.visibles.length && (
              <TableRow>
                <TableCell colSpan={7} align="center" sx={{ py: 4, color: 'text.secondary' }}>
                  {lista.length ? 'Ningún producto coincide con los filtros.' : 'Todavía no cargaste productos.'}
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
        <MenuItem onClick={() => menu && navegar(`/app/productos/${menu.producto.id}/editar`)}>
          <ListItemIcon><EditIcon fontSize="small" /></ListItemIcon>Editar ficha técnica
        </MenuItem>
        <MenuItem onClick={() => menu && duplicar(menu.producto)}>
          <ListItemIcon><CopyIcon fontSize="small" /></ListItemIcon>Duplicar
        </MenuItem>
        <MenuItem onClick={() => { setBaja(menu?.producto ?? null); setMenu(null) }} sx={{ color: 'error.main' }}>
          <ListItemIcon><DeleteIcon fontSize="small" color="error" /></ListItemIcon>
          {menu?.producto.estado === 'BORRADOR' ? 'Descartar borrador' : 'Dar de baja'}
        </MenuItem>
      </Menu>

      <Dialog open={!!baja} onClose={() => setBaja(null)}>
        <DialogTitle>{baja?.estado === 'BORRADOR' ? '¿Descartar el borrador' : '¿Dar de baja'} "{baja?.nombre}"?</DialogTitle>
        <DialogContent>
          <DialogContentText>
            {baja?.estado === 'BORRADOR'
              ? 'Se borran los datos cargados en la ficha técnica.'
              : 'El producto deja de aparecer en la tabla y en los reportes. Su historial se conserva.'}
          </DialogContentText>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setBaja(null)}>Cancelar</Button>
          <Button color="error" variant="contained" onClick={confirmarBaja}>{baja?.estado === 'BORRADOR' ? 'Descartar' : 'Dar de baja'}</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={3000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

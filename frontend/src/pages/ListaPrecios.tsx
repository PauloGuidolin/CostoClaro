import {
  Alert, Box, Button, Card, InputAdornment, MenuItem, Table, TableBody, TableCell, TableHead, TableRow, TextField,
  ToggleButton, ToggleButtonGroup, Tooltip, Typography,
} from '@mui/material'
import SearchIcon from '@mui/icons-material/Search'
import WarningIcon from '@mui/icons-material/WarningAmberRounded'
import ExcelIcon from '@mui/icons-material/TableViewOutlined'
import PdfIcon from '@mui/icons-material/PictureAsPdfOutlined'
import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type { Categoria, FilaLista, TipoLista } from '../api/tipos'
import Titulo from '../components/Titulo'
import { fecha, normalizar, numero, pesos } from '../utils/formato'

/** Historia #23: lista de precios vigentes minorista o mayorista, con exportación a Excel y PDF. */
export default function ListaPrecios() {
  const navegar = useNavigate()
  const [tipo, setTipo] = useState<TipoLista>('MINORISTA')
  const [filas, setFilas] = useState<FilaLista[] | null>(null)
  const [categorias, setCategorias] = useState<Categoria[]>([])
  const [categoriaId, setCategoriaId] = useState<number | ''>('')
  const [buscar, setBuscar] = useState('')
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api.get<Categoria[]>('/categorias').then(setCategorias).catch(() => {})
  }, [])

  useEffect(() => {
    setFilas(null)
    api.get<FilaLista[]>(`/precios/lista?tipo=${tipo}`).then(setFilas).catch((e: ApiError) => setError(e.message))
  }, [tipo])

  const visibles = useMemo(() => (filas ?? []).filter((f) =>
    (categoriaId === '' || f.categoriaId === categoriaId) &&
    (!buscar || normalizar(`${f.producto} ${f.codigo ?? ''}`).includes(normalizar(buscar)))), [filas, categoriaId, buscar])

  const descargar = (formato: 'excel' | 'pdf') => {
    const q = new URLSearchParams({ tipo })
    if (categoriaId !== '') q.set('categoriaId', String(categoriaId))
    if (buscar.trim()) q.set('buscar', buscar.trim())
    api.descargar(`/precios/lista/${formato}?${q}`, `lista-de-precios-${tipo.toLowerCase()}.${formato === 'excel' ? 'xlsx' : 'pdf'}`)
      .catch((e: ApiError) => setError(e.message))
  }

  const bajos = visibles.filter((f) => f.bajoMinimo).length

  return (
    <>
      <Titulo titulo="Lista de precios" subtitulo="Precios de venta vigentes de los productos activos"
        acciones={
          <Box sx={{ display: 'flex', gap: 1 }}>
            <Button variant="outlined" startIcon={<ExcelIcon />} onClick={() => descargar('excel')} disabled={!visibles.length}>Excel</Button>
            <Button variant="outlined" startIcon={<PdfIcon />} onClick={() => descargar('pdf')} disabled={!visibles.length}>PDF</Button>
          </Box>
        } />
      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Box sx={{ display: 'flex', gap: 2, mb: 2, flexWrap: 'wrap', alignItems: 'center' }}>
        <ToggleButtonGroup exclusive size="small" color="primary" value={tipo} onChange={(_, v) => v && setTipo(v)}>
          <ToggleButton value="MINORISTA">Minorista</ToggleButton>
          <ToggleButton value="MAYORISTA">Mayorista</ToggleButton>
        </ToggleButtonGroup>
        <TextField size="small" fullWidth={false} placeholder="Buscar por producto o código" value={buscar} onChange={(e) => setBuscar(e.target.value)}
          sx={{ minWidth: 260 }}
          slotProps={{ input: { startAdornment: <InputAdornment position="start"><SearchIcon fontSize="small" /></InputAdornment> } }} />
        <TextField select size="small" fullWidth={false} label="Categoría" value={categoriaId} sx={{ minWidth: 200 }}
          onChange={(e) => setCategoriaId(e.target.value === '' ? '' : Number(e.target.value))}>
          <MenuItem value="">Todas</MenuItem>
          {categorias.map((c) => <MenuItem key={c.id} value={c.id}>{c.nombre}</MenuItem>)}
        </TextField>
      </Box>

      {bajos > 0 && (
        <Alert severity="warning" sx={{ mb: 2 }}>
          {bajos === 1 ? 'Un precio quedó' : `${bajos} precios quedaron`} por debajo del margen mínimo (marcados con ⚠).
          Este aviso no aparece en los archivos exportados.
        </Alert>
      )}

      <Card>
        <Box sx={{ overflowX: 'auto' }}>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Código</TableCell><TableCell>Producto</TableCell><TableCell>Presentación</TableCell>
                <TableCell align="right">Precio s/IVA ($)</TableCell><TableCell align="right">Precio c/IVA ($)</TableCell>
                <TableCell align="right">Vigente desde</TableCell><TableCell align="right">Margen real</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {visibles.map((f) => (
                <TableRow key={f.presentacionId} hover sx={{ cursor: 'pointer' }} onClick={() => navegar(`/app/productos/${f.productoId}/precio`)}>
                  <TableCell sx={{ whiteSpace: 'nowrap' }}>{f.codigo ?? '—'}</TableCell>
                  <TableCell>{f.producto}<Typography variant="body2" color="text.secondary">{f.categoria}</Typography></TableCell>
                  <TableCell>{f.presentacion}</TableCell>
                  <TableCell align="right" sx={{ fontWeight: 600, whiteSpace: 'nowrap' }}>{pesos(f.precioSinIva)}</TableCell>
                  <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{pesos(f.precioConIva)}</TableCell>
                  <TableCell align="right">{fecha(f.vigenteDesde)}</TableCell>
                  <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>
                    {f.bajoMinimo ? (
                      <Tooltip title="Por debajo del margen mínimo de la empresa">
                        <Box component="span" sx={{ display: 'inline-flex', alignItems: 'center', gap: 0.5, color: 'error.main', fontWeight: 600 }}>
                          <WarningIcon fontSize="small" />{numero(f.margenReal)} %
                        </Box>
                      </Tooltip>
                    ) : `${numero(f.margenReal)} %`}
                  </TableCell>
                </TableRow>
              ))}
              {filas && !visibles.length && (
                <TableRow><TableCell colSpan={7} align="center" sx={{ py: 4, color: 'text.secondary' }}>
                  {filas.length ? 'Ningún producto coincide con los filtros.' : 'Todavía no hay productos con precio vigente.'}
                </TableCell></TableRow>
              )}
            </TableBody>
          </Table>
        </Box>
      </Card>
      <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
        Hacé clic en un producto para cambiar su precio en "Formación de precio".
      </Typography>
    </>
  )
}

import {
  Alert, Box, Button, Card, Chip, InputAdornment, MenuItem, Table, TableBody, TableCell, TableHead, TablePagination, TableRow,
  TextField, Typography,
} from '@mui/material'
import SearchIcon from '@mui/icons-material/Search'
import OpenIcon from '@mui/icons-material/OpenInNew'
import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type { Alerta, EstadoAlerta, TipoAlerta } from '../api/tipos'
import { ALERTAS_CAMBIARON } from '../components/Layout'
import Titulo from '../components/Titulo'
import { fecha, normalizar } from '../utils/formato'

const TIPOS: Record<TipoAlerta, string> = { MARGEN: 'Margen', PRECIO_DESACTUALIZADO: 'Precio desactualizado', ASESORAMIENTO: 'Asesoramiento' }
const ESTADOS: Record<EstadoAlerta, { texto: string; color: 'error' | 'default' | 'success' }> = {
  NUEVA: { texto: 'Nueva', color: 'error' },
  LEIDA: { texto: 'Leída', color: 'default' },
  RESUELTA: { texto: 'Resuelta', color: 'success' },
}

/** Historia #26: alertas de margen, precios desactualizados y asesoramiento. */
export default function Alertas() {
  const navegar = useNavigate()
  const [lista, setLista] = useState<Alerta[] | null>(null)
  const [buscar, setBuscar] = useState('')
  const [tipo, setTipo] = useState<TipoAlerta | ''>('')
  const [estado, setEstado] = useState<EstadoAlerta | ''>('')
  const [pagina, setPagina] = useState(0)
  const [error, setError] = useState<string | null>(null)

  const cargar = () => api.get<Alerta[]>('/alertas').then(setLista).catch((e: ApiError) => setError(e.message))
  useEffect(() => { cargar() }, [])

  const visibles = useMemo(() => (lista ?? []).filter((a) =>
    (!tipo || a.tipo === tipo) && (!estado || a.estado === estado) && (!buscar || normalizar(a.mensaje).includes(normalizar(buscar)))),
  [lista, tipo, estado, buscar])
  const nuevas = (lista ?? []).filter((a) => a.estado === 'NUEVA').length

  // Criterios 5 y 6: al abrir una alerta nueva pasa a "Leída" y se va al producto o insumo
  const abrir = async (a: Alerta) => {
    if (a.estado === 'NUEVA') {
      await api.post(`/alertas/${a.id}/leer`).catch(() => {})
      window.dispatchEvent(new Event(ALERTAS_CAMBIARON))
    }
    if (a.ruta) navegar(a.ruta)
    else cargar()
  }

  const leerTodas = async () => {
    try {
      await api.post('/alertas/leer-todas')
      window.dispatchEvent(new Event(ALERTAS_CAMBIARON))
      cargar()
    } catch (e) {
      if (e instanceof ApiError) setError(e.message)
    }
  }

  return (
    <>
      <Titulo titulo="Alertas" subtitulo="Avisos sobre márgenes y precios"
        acciones={<Button variant="outlined" onClick={leerTodas} disabled={nuevas === 0}>Marcar todas como leídas</Button>} />
      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Box sx={{ display: 'flex', gap: 2, mb: 2, flexWrap: 'wrap' }}>
        <TextField size="small" fullWidth={false} placeholder="Buscar" value={buscar} onChange={(e) => { setBuscar(e.target.value); setPagina(0) }} sx={{ minWidth: 240 }}
          slotProps={{ input: { startAdornment: <InputAdornment position="start"><SearchIcon fontSize="small" /></InputAdornment> } }} />
        <TextField select size="small" fullWidth={false} label="Tipo" value={tipo} onChange={(e) => { setTipo(e.target.value as TipoAlerta | ''); setPagina(0) }} sx={{ minWidth: 200 }}>
          <MenuItem value="">Todos</MenuItem>
          {Object.entries(TIPOS).map(([v, t]) => <MenuItem key={v} value={v}>{t}</MenuItem>)}
        </TextField>
        <TextField select size="small" fullWidth={false} label="Estado" value={estado} onChange={(e) => { setEstado(e.target.value as EstadoAlerta | ''); setPagina(0) }} sx={{ minWidth: 160 }}>
          <MenuItem value="">Todos</MenuItem>
          {Object.entries(ESTADOS).map(([v, e]) => <MenuItem key={v} value={v}>{e.texto}</MenuItem>)}
        </TextField>
      </Box>

      <Card>
        <Box sx={{ overflowX: 'auto' }}>
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>Alerta</TableCell><TableCell>Tipo</TableCell><TableCell>Fecha</TableCell><TableCell>Estado</TableCell>
                <TableCell align="center">Ir</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {visibles.slice(pagina * 10, pagina * 10 + 10).map((a) => (
                <TableRow key={a.id} hover sx={{ cursor: 'pointer' }} onClick={() => abrir(a)}>
                  <TableCell sx={{ fontWeight: a.estado === 'NUEVA' ? 600 : 400, color: a.estado === 'RESUELTA' ? 'text.secondary' : 'text.primary' }}>
                    {a.mensaje}
                  </TableCell>
                  <TableCell sx={{ whiteSpace: 'nowrap' }}>{a.tipoDescripcion}</TableCell>
                  <TableCell sx={{ whiteSpace: 'nowrap' }}>{fecha(a.fecha)}</TableCell>
                  <TableCell><Chip size="small" variant="outlined" color={ESTADOS[a.estado].color} label={ESTADOS[a.estado].texto} /></TableCell>
                  <TableCell align="center">{a.ruta && <OpenIcon fontSize="small" color="action" />}</TableCell>
                </TableRow>
              ))}
              {lista && visibles.length === 0 && (
                <TableRow><TableCell colSpan={5} align="center" sx={{ py: 4, color: 'text.secondary' }}>
                  {lista.length ? 'Ninguna alerta coincide con los filtros.' : 'No hay alertas. ¡Todo en orden!'}
                </TableCell></TableRow>
              )}
            </TableBody>
          </Table>
        </Box>
        <TablePagination component="div" count={visibles.length} page={pagina} onPageChange={(_, p) => setPagina(p)}
          rowsPerPage={10} rowsPerPageOptions={[10]}
          labelDisplayedRows={({ from, to, count }) => `Mostrando ${from}-${to} de ${count}`} />
      </Card>
      <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
        Las alertas se resuelven solas cuando desaparece la causa (por ejemplo, al actualizar el precio). Se revisan todos los días a las 6.
      </Typography>
    </>
  )
}

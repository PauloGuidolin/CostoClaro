import { Alert, Box, Card, MenuItem, Table, TableBody, TableCell, TableHead, TablePagination, TableRow, TextField, Typography } from '@mui/material'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'

interface Registro {
  id: number
  fecha: string
  usuario: string
  entidad: 'PARAMETROS' | 'RECETA'
  referencia: string
  accion: string
  valorAnterior: string | null
  valorNuevo: string | null
}

interface Pagina { registros: Registro[]; pagina: number; totalPaginas: number; total: number }

const ENTIDADES: Record<string, string> = { PARAMETROS: 'Parámetro', RECETA: 'Receta' }

const fecha = (iso: string) => new Date(iso).toLocaleString('es-AR', { dateStyle: 'short', timeStyle: 'short' })

/** Auditoría de la empresa (historia #6, criterio 5): cambios de parámetros de costeo y de recetas. */
export default function RegistroCambios({ recargar }: { recargar: number }) {
  const [entidad, setEntidad] = useState('')
  const [pagina, setPagina] = useState(0)
  const [datos, setDatos] = useState<Pagina | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    const q = new URLSearchParams({ pagina: String(pagina) })
    if (entidad) q.set('entidad', entidad)
    api.get<Pagina>(`/auditoria?${q}`).then(setDatos).catch((e: ApiError) => setError(e.message))
  }, [entidad, pagina, recargar])

  return (
    <Card sx={{ p: 2.5, mt: 2 }}>
      <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, flexWrap: 'wrap', mb: 1 }}>
        <Box sx={{ flex: 1, minWidth: 220 }}>
          <Typography variant="h6">Registro de cambios</Typography>
          <Typography variant="body2" color="text.secondary">
            Quién cambió los parámetros de costeo o las recetas, cuándo, y los valores anterior y nuevo.
          </Typography>
        </Box>
        <TextField select size="small" label="Mostrar" value={entidad} sx={{ width: 180, m: 0 }}
          onChange={(e) => { setEntidad(e.target.value); setPagina(0) }}>
          <MenuItem value="">Todos los cambios</MenuItem>
          <MenuItem value="PARAMETROS">Parámetros</MenuItem>
          <MenuItem value="RECETA">Recetas</MenuItem>
        </TextField>
      </Box>
      {error && <Alert severity="error">{error}</Alert>}
      {datos && datos.total === 0 && (
        <Typography color="text.secondary" sx={{ py: 3, textAlign: 'center' }}>Todavía no hay cambios registrados.</Typography>
      )}
      {datos && datos.total > 0 && (
        <>
          <Box sx={{ overflowX: 'auto' }}>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Fecha</TableCell>
                  <TableCell>Usuario</TableCell>
                  <TableCell>Qué cambió</TableCell>
                  <TableCell>Valor anterior</TableCell>
                  <TableCell>Valor nuevo</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {datos.registros.map((r) => (
                  <TableRow key={r.id}>
                    <TableCell sx={{ whiteSpace: 'nowrap' }}>{fecha(r.fecha)}</TableCell>
                    <TableCell>{r.usuario}</TableCell>
                    <TableCell>
                      <Typography variant="body2">{r.referencia}</Typography>
                      <Typography variant="caption" color="text.secondary">{ENTIDADES[r.entidad] ?? r.entidad} · {r.accion}</Typography>
                    </TableCell>
                    <TableCell sx={{ color: 'text.secondary', maxWidth: 320 }}>{r.valorAnterior ?? '—'}</TableCell>
                    <TableCell sx={{ maxWidth: 320 }}>{r.valorNuevo ?? '—'}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </Box>
          <TablePagination component="div" count={datos.total} page={datos.pagina} rowsPerPage={25}
            rowsPerPageOptions={[25]} onPageChange={(_, p) => setPagina(p)}
            labelDisplayedRows={({ from, to, count }) => `${from}–${to} de ${count}`} />
        </>
      )}
    </Card>
  )
}

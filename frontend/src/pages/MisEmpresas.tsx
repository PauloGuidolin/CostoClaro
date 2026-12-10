import { Alert, Box, Card, CardContent, Table, TableBody, TableCell, TableHead, TableRow, Typography } from '@mui/material'
import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type { MisEmpresas as Datos } from '../api/tipos'
import Titulo from '../components/Titulo'
import { fecha } from '../utils/formato'

/** Historia #29, criterio 1: empresas que le compartieron sus costos al asesor. */
export default function MisEmpresas() {
  const navegar = useNavigate()
  const [datos, setDatos] = useState<Datos | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => { api.get<Datos>('/asesor/empresas').then(setDatos).catch((e: ApiError) => setError(e.message)) }, [])

  const indicadores: [string, number | undefined][] = [
    ['Empresas asignadas', datos?.empresas],
    ['Productos bajo el margen mínimo', datos?.bajoMinimo],
    ['Observaciones abiertas', datos?.observacionesAbiertas],
  ]

  return (
    <>
      <Titulo titulo="Mis empresas" subtitulo="Empresas que compartieron sus costos con vos" />
      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(3, 1fr)' }, gap: 2, mb: 2.5 }}>
        {indicadores.map(([t, v]) => (
          <Card key={t}>
            <CardContent>
              <Typography variant="body2" color="text.secondary">{t}</Typography>
              <Typography variant="h5" sx={{ fontWeight: 700 }}>{v ?? '—'}</Typography>
            </CardContent>
          </Card>
        ))}
      </Box>

      <Card>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Empresa</TableCell><TableCell>Rubro</TableCell><TableCell>Alcance</TableCell>
              <TableCell align="right">Productos</TableCell><TableCell align="right">Bajo mínimo</TableCell>
              <TableCell align="right">Margen prom.</TableCell><TableCell>Acceso hasta</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {datos?.lista.map((e) => (
              <TableRow key={e.empresaId} hover sx={{ cursor: 'pointer' }} onClick={() => navegar(`/asesor/empresas/${e.empresaId}`)}>
                <TableCell>
                  <Typography variant="body2" sx={{ fontWeight: 600 }}>{e.razonSocial}</Typography>
                  {e.localidad && <Typography variant="caption" color="text.secondary">{e.localidad}</Typography>}
                </TableCell>
                <TableCell>{e.rubro}</TableCell>
                <TableCell>{e.alcance}</TableCell>
                <TableCell align="right">{e.productos}</TableCell>
                <TableCell align="right" sx={{ color: e.bajoMinimo > 0 ? 'error.main' : undefined, fontWeight: e.bajoMinimo > 0 ? 600 : 400 }}>
                  {e.bajoMinimo}
                </TableCell>
                <TableCell align="right">{e.margenPromedio == null ? '—' : `${e.margenPromedio.toLocaleString('es-AR')} %`}</TableCell>
                <TableCell>{fecha(e.vigencia)}</TableCell>
              </TableRow>
            ))}
            {datos && !datos.lista.length && (
              <TableRow>
                <TableCell colSpan={7} align="center" sx={{ py: 4, color: 'text.secondary' }}>
                  Todavía ninguna empresa te compartió sus costos. Cuando lo hagan, van a aparecer acá.
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </Card>
    </>
  )
}

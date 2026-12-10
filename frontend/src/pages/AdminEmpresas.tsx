import {
  Alert, Box, Button, Card, CardContent, Chip, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle,
  Snackbar, Table, TableBody, TableCell, TableHead, TableRow, TextField, Typography,
} from '@mui/material'
import { useEffect, useMemo, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { EmpresaAdmin, ResumenAdmin } from '../api/tipos'
import Titulo from '../components/Titulo'

const fecha = (iso: string) => new Date(iso).toLocaleDateString('es-AR')

/** Historia #33, criterios 1 a 3: empresas registradas (sin ver costos ni recetas) y suspensión. */
export default function AdminEmpresas() {
  const [resumen, setResumen] = useState<ResumenAdmin | null>(null)
  const [lista, setLista] = useState<EmpresaAdmin[]>([])
  const [buscar, setBuscar] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [confirmar, setConfirmar] = useState<EmpresaAdmin | null>(null)

  const cargar = () => {
    api.get<ResumenAdmin>('/admin/resumen').then(setResumen).catch((e: ApiError) => setError(e.message))
    api.get<EmpresaAdmin[]>('/admin/empresas').then(setLista).catch((e: ApiError) => setError(e.message))
  }
  useEffect(() => { cargar() }, [])

  const visibles = useMemo(() => {
    const b = buscar.trim().toLowerCase()
    return lista.filter((e) => !b || e.razonSocial.toLowerCase().includes(b) || e.cuit.includes(b) || e.rubro.toLowerCase().includes(b))
  }, [lista, buscar])

  const cambiarEstado = async () => {
    if (!confirmar) return
    const accion = confirmar.activa ? 'suspender' : 'reactivar'
    try {
      await api.post(`/admin/empresas/${confirmar.id}/${accion}`)
      setAviso(confirmar.activa ? `${confirmar.razonSocial} quedó suspendida` : `${confirmar.razonSocial} fue reactivada`)
      cargar()
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
    setConfirmar(null)
  }

  const indicadores: [string, number | undefined][] = [
    ['Empresas activas', resumen?.empresasActivas],
    ['Suspendidas', resumen?.empresasSuspendidas],
    ['Usuarios de empresas', resumen?.usuarios],
    ['Asesores activos', resumen?.asesores],
    ['Altas este mes', resumen?.altasDelMes],
  ]

  return (
    <>
      <Titulo titulo="Empresas" subtitulo="Empresas registradas en CostoClaro" />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr 1fr', md: 'repeat(5, 1fr)' }, gap: 2, mb: 2.5 }}>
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
        <Box sx={{ p: 2, display: 'flex', gap: 2, alignItems: 'center', flexWrap: 'wrap' }}>
          <TextField size="small" fullWidth={false} sx={{ width: 320 }} placeholder="Buscar por razón social, CUIT o rubro"
            value={buscar} onChange={(e) => setBuscar(e.target.value)} />
          <Typography variant="body2" color="text.secondary">
            Por privacidad, desde acá no se ven los costos, recetas ni precios de las empresas.
          </Typography>
        </Box>
        <Table size="small">
          <TableHead>
            <TableRow>
              <TableCell>Razón social</TableCell><TableCell>CUIT</TableCell><TableCell>Rubro</TableCell>
              <TableCell>Localidad</TableCell><TableCell align="right">Usuarios</TableCell><TableCell>Alta</TableCell>
              <TableCell>Estado</TableCell><TableCell align="center">Acciones</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {visibles.map((e) => (
              <TableRow key={e.id} hover>
                <TableCell sx={{ fontWeight: 600 }}>{e.razonSocial}</TableCell>
                <TableCell>{e.cuit}</TableCell>
                <TableCell>{e.rubro}</TableCell>
                <TableCell>{e.localidad ?? '—'}</TableCell>
                <TableCell align="right">{e.usuarios}</TableCell>
                <TableCell>{fecha(e.fechaAlta)}</TableCell>
                <TableCell>
                  <Chip size="small" variant="outlined" label={e.activa ? 'Activa' : 'Suspendida'} color={e.activa ? 'success' : 'error'} />
                </TableCell>
                <TableCell align="center">
                  <Button size="small" color={e.activa ? 'error' : 'primary'} onClick={() => setConfirmar(e)}>
                    {e.activa ? 'Suspender' : 'Reactivar'}
                  </Button>
                </TableCell>
              </TableRow>
            ))}
            {!visibles.length && (
              <TableRow><TableCell colSpan={8} align="center" sx={{ py: 4, color: 'text.secondary' }}>No hay empresas para mostrar.</TableCell></TableRow>
            )}
          </TableBody>
        </Table>
      </Card>

      <Dialog open={!!confirmar} onClose={() => setConfirmar(null)}>
        <DialogTitle>{confirmar?.activa ? `¿Suspender ${confirmar?.razonSocial}?` : `¿Reactivar ${confirmar?.razonSocial}?`}</DialogTitle>
        <DialogContent>
          <DialogContentText>
            {confirmar?.activa
              ? 'Sus usuarios no van a poder ingresar y las sesiones abiertas se cierran en el momento. Los datos de la empresa se conservan y podés reactivarla cuando quieras.'
              : 'Sus usuarios van a poder volver a ingresar con sus datos de siempre.'}
          </DialogContentText>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setConfirmar(null)}>Cancelar</Button>
          <Button variant="contained" color={confirmar?.activa ? 'error' : 'primary'} onClick={cambiarEstado}>
            {confirmar?.activa ? 'Suspender' : 'Reactivar'}
          </Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={3000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

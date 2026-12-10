import {
  Alert, Box, Button, Card, CardContent, Chip, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle,
  FormControlLabel, MenuItem, Snackbar, Switch, Table, TableBody, TableCell, TableHead, TableRow, TextField, Typography,
} from '@mui/material'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { AccesoAsesor, AsesorOpcion, Categoria, Observacion } from '../api/tipos'
import { ALERTAS_CAMBIARON } from '../components/Layout'
import ListaObservaciones from '../components/ListaObservaciones'
import Titulo from '../components/Titulo'
import { fecha, hoyIso } from '../utils/formato'

const ESTADOS: Record<AccesoAsesor['estado'], { texto: string; color: 'success' | 'default' | 'warning' }> = {
  ACTIVO: { texto: 'Activo', color: 'success' },
  VENCIDO: { texto: 'Vencido', color: 'warning' },
  REVOCADO: { texto: 'Revocado', color: 'default' },
}

const enTresMeses = () => {
  const d = new Date()
  d.setMonth(d.getMonth() + 3)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

/** Historia #28: compartir los costos con un asesor técnico del INTI y ver sus observaciones. */
export default function Asesoramiento() {
  const [asesores, setAsesores] = useState<AsesorOpcion[]>([])
  const [categorias, setCategorias] = useState<Categoria[]>([])
  const [accesos, setAccesos] = useState<AccesoAsesor[]>([])
  const [observaciones, setObservaciones] = useState<Observacion[]>([])
  const [asesorId, setAsesorId] = useState<number | ''>('')
  const [categoriaId, setCategoriaId] = useState<number | ''>('')
  const [vigencia, setVigencia] = useState(enTresMeses())
  const [incluyeGastos, setIncluyeGastos] = useState(true)
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [revocar, setRevocar] = useState<AccesoAsesor | null>(null)

  const cargar = () => {
    api.get<AccesoAsesor[]>('/asesoramiento/accesos').then(setAccesos).catch((e: ApiError) => setError(e.message))
    api.get<Observacion[]>('/asesoramiento/observaciones').then(setObservaciones).catch(() => {})
  }
  useEffect(() => {
    api.get<AsesorOpcion[]>('/asesoramiento/asesores').then((l) => { setAsesores(l); if (l.length) setAsesorId(l[0].id) }).catch(() => {})
    api.get<Categoria[]>('/categorias').then((l) => setCategorias(l.filter((c) => c.activa))).catch(() => {})
    cargar()
  }, [])

  const compartir = async () => {
    const faltan: Record<string, string> = {}
    if (asesorId === '') faltan.asesorId = 'Elegí un asesor'
    if (!vigencia) faltan.vigencia = 'Este campo es obligatorio'
    if (Object.keys(faltan).length) { setErrores(faltan); return }
    setErrores({}); setError(null)
    try {
      const a = await api.post<AccesoAsesor>('/asesoramiento/accesos', {
        asesorId, categoriaId: categoriaId === '' ? null : categoriaId, vigencia, incluyeGastos,
      })
      setAviso(`Listo: ${a.asesor} ya puede ver tus costos hasta el ${fecha(a.vigencia)}`)
      cargar()
    } catch (e) {
      if (e instanceof ApiError) { setErrores(e.campos); setError(e.message) }
    }
  }

  const confirmarRevocar = async () => {
    if (!revocar) return
    try {
      await api.post(`/asesoramiento/accesos/${revocar.id}/revocar`)
      setAviso(`${revocar.asesor} ya no puede ver tu información`)
      cargar()
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
    setRevocar(null)
  }

  const atender = async (o: Observacion, atendida: boolean) => {
    try {
      await api.post(`/asesoramiento/observaciones/${o.id}/atender?atendida=${atendida}`)
      cargar()
      window.dispatchEvent(new Event(ALERTAS_CAMBIARON))
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
  }

  return (
    <>
      <Titulo titulo="Asesoramiento" subtitulo="Compartí tus costos con un asesor técnico del INTI" />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: '340px 1fr' }, gap: 2, alignItems: 'start' }}>
        <Card>
          <CardContent>
            <Typography variant="subtitle1" sx={{ fontWeight: 600, mb: 1.5 }}>Invitar a un asesor</Typography>
            {!asesores.length ? (
              <Typography color="text.secondary">Todavía no hay asesores habilitados en el sistema.</Typography>
            ) : (
              <>
                <TextField select label="Asesor" value={asesorId} onChange={(e) => setAsesorId(Number(e.target.value))}
                  error={!!errores.asesorId} helperText={errores.asesorId || ' '}>
                  {asesores.map((a) => (
                    <MenuItem key={a.id} value={a.id}>
                      {a.nombre}{a.organismo ? ` — ${a.organismo}` : ''}{a.especialidad ? ` (${a.especialidad})` : ''}
                    </MenuItem>
                  ))}
                </TextField>
                <TextField select label="Acceso a" value={categoriaId}
                  onChange={(e) => setCategoriaId(e.target.value === '' ? '' : Number(e.target.value))}
                  slotProps={{ inputLabel: { shrink: true }, select: { displayEmpty: true } }}
                  error={!!errores.categoriaId} helperText={errores.categoriaId || ' '}>
                  <MenuItem value="">Todos los productos</MenuItem>
                  {categorias.map((c) => <MenuItem key={c.id} value={c.id}>Solo la categoría {c.nombre}</MenuItem>)}
                </TextField>
                <TextField type="date" label="Vigencia (hasta el)" value={vigencia} onChange={(e) => setVigencia(e.target.value)}
                  slotProps={{ inputLabel: { shrink: true }, htmlInput: { min: hoyIso() } }}
                  error={!!errores.vigencia} helperText={errores.vigencia || 'Ese día se desactiva solo'} />
                <FormControlLabel sx={{ mt: 1 }}
                  control={<Switch checked={incluyeGastos} onChange={(e) => setIncluyeGastos(e.target.checked)} />}
                  label="Incluir gastos fijos y mano de obra" />
                <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
                  El asesor solo puede mirar: no puede modificar ningún dato.
                </Typography>
                <Button variant="contained" fullWidth onClick={compartir}>Compartir acceso</Button>
              </>
            )}
          </CardContent>
        </Card>

        <Box sx={{ display: 'grid', gap: 2 }}>
          <Card>
            <CardContent sx={{ pb: 1 }}>
              <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>Accesos</Typography>
            </CardContent>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Asesor</TableCell><TableCell>Alcance</TableCell><TableCell>Vigencia</TableCell>
                  <TableCell>Estado</TableCell><TableCell align="center">Acciones</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {accesos.map((a) => (
                  <TableRow key={a.id} hover>
                    <TableCell>
                      <Typography variant="body2" sx={{ fontWeight: 600 }}>{a.asesor}</Typography>
                      <Typography variant="caption" color="text.secondary">{a.organismo}</Typography>
                    </TableCell>
                    <TableCell>
                      {a.alcance}
                      {!a.incluyeGastos && <Typography variant="caption" color="text.secondary" sx={{ display: 'block' }}>Sin gastos fijos ni mano de obra</Typography>}
                    </TableCell>
                    <TableCell>{fecha(a.vigencia)}</TableCell>
                    <TableCell><Chip size="small" variant="outlined" label={ESTADOS[a.estado].texto} color={ESTADOS[a.estado].color} /></TableCell>
                    <TableCell align="center">
                      {a.estado === 'ACTIVO' && <Button size="small" color="error" onClick={() => setRevocar(a)}>Revocar acceso</Button>}
                    </TableCell>
                  </TableRow>
                ))}
                {!accesos.length && (
                  <TableRow><TableCell colSpan={5} align="center" sx={{ py: 3, color: 'text.secondary' }}>Todavía no compartiste tus costos con ningún asesor.</TableCell></TableRow>
                )}
              </TableBody>
            </Table>
          </Card>

          <Card>
            <CardContent>
              <Typography variant="subtitle1" sx={{ fontWeight: 600, mb: 1.5 }}>Observaciones de los asesores</Typography>
              <ListaObservaciones lista={observaciones} alAtender={atender} />
            </CardContent>
          </Card>
        </Box>
      </Box>

      <Dialog open={!!revocar} onClose={() => setRevocar(null)}>
        <DialogTitle>¿Revocar el acceso de {revocar?.asesor}?</DialogTitle>
        <DialogContent>
          <DialogContentText>Deja de ver tu información en el momento. Sus observaciones anteriores se conservan.</DialogContentText>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setRevocar(null)}>Cancelar</Button>
          <Button variant="contained" color="error" onClick={confirmarRevocar}>Revocar acceso</Button>
        </DialogActions>
      </Dialog>

      <Snackbar open={!!aviso} autoHideDuration={4000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

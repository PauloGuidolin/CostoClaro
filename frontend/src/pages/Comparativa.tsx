import {
  Alert, Box, Button, Card, CardContent, Chip, Dialog, DialogActions, DialogContent, DialogTitle, Snackbar, Table, TableBody,
  TableCell, TableHead, TableRow, TextField, Typography,
} from '@mui/material'
import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, ApiError } from '../api/cliente'
import type { Comparativa as Datos, FilaComparativa, PosicionComparativa, SolicitudAsistencia } from '../api/tipos'
import { useAuth } from '../auth/AuthContext'
import Titulo from '../components/Titulo'
import { fecha, pesos } from '../utils/formato'

const POSICION: Record<PosicionComparativa, { texto: (f: FilaComparativa) => string; color: 'success' | 'default' | 'error' }> = {
  MEJOR: { texto: () => 'Mejor que el promedio', color: 'success' },
  PROMEDIO: { texto: () => 'En el promedio', color: 'default' },
  PEOR: { texto: (f) => (f.mayorEsMejor ? 'Por debajo del promedio' : 'Por encima del promedio'), color: 'error' },
  SIN_DATOS: { texto: () => 'Datos insuficientes', color: 'default' },
}

const valor = (f: FilaComparativa, v: number | null) =>
  v == null ? '—' : f.pesos ? `$ ${pesos(v)}` : `${v.toLocaleString('es-AR', { maximumFractionDigits: 1 })} %`

/** Historia #31: comparación de la empresa con el promedio anónimo de su rubro y pedido de asistencia al INTI. */
export default function Comparativa() {
  const { tieneRol } = useAuth()
  const navegar = useNavigate()
  const [datos, setDatos] = useState<Datos | null>(null)
  const [solicitudes, setSolicitudes] = useState<SolicitudAsistencia[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [form, setForm] = useState<{ tema: string; mensaje: string } | null>(null)
  const [errores, setErrores] = useState<Record<string, string>>({})

  const cargarSolicitudes = () => api.get<SolicitudAsistencia[]>('/comparativa/solicitudes').then(setSolicitudes).catch(() => {})
  useEffect(() => {
    api.get<Datos>('/comparativa').then(setDatos).catch((e: ApiError) => setError(e.message))
    cargarSolicitudes()
  }, [])

  const abrir = (tema = '') => { setErrores({}); setForm({ tema, mensaje: '' }) }

  const enviar = async () => {
    if (!form) return
    const e: Record<string, string> = {}
    if (!form.tema.trim()) e.tema = 'Este campo es obligatorio'
    if (!form.mensaje.trim()) e.mensaje = 'Contanos en qué necesitás ayuda'
    setErrores(e)
    if (Object.keys(e).length) return
    try {
      await api.post('/comparativa/solicitudes', form)
      setAviso('Solicitud enviada: la reciben los asesores del INTI Mendoza'); setForm(null); cargarSolicitudes()
    } catch (err) { if (err instanceof ApiError) { setErrores(err.campos); setError(err.message) } }
  }

  const peores = datos?.filas.filter((f) => f.interpretacion) ?? []

  return (
    <>
      <Titulo titulo="Comparativa con tu rubro"
        subtitulo={datos?.participa ? `${datos.rubro} · ${datos.empresas} ${datos.empresas === 1 ? 'empresa participante' : 'empresas participantes'} · ${datos.periodoTexto}` : 'Compará tus indicadores con el promedio de tu rubro'}
        acciones={<Button variant="contained" onClick={() => abrir()}>Solicitar asistencia al INTI</Button>} />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}

      {datos && !datos.participa && (
        <Card sx={{ mb: 2 }}><CardContent>
          <Typography variant="h6" sx={{ mb: 1 }}>Sumate a los indicadores sectoriales</Typography>
          <Typography color="text.secondary" sx={{ mb: 1.5 }}>
            Si tu empresa participa, sus costos, mermas y consumos se suman de forma <strong>anónima</strong> a los promedios de tu rubro. A cambio:
          </Typography>
          <Box component="ul" sx={{ mt: 0, mb: 2, pl: 3, color: 'text.secondary' }}>
            <li>Ves en qué estás mejor o peor que el promedio del sector (merma, energía, envase, mano de obra y margen).</li>
            <li>Sabés cuánto bajaría tu costo si llegaras al promedio.</li>
            <li>El INTI Mendoza puede orientar la asistencia técnica donde más se necesita.</li>
          </Box>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
            Nadie ve los datos de tu empresa: los indicadores solo se muestran cuando el grupo tiene {datos.minimo} empresas o más.
          </Typography>
          {tieneRol('ADMIN_EMPRESA') ? (
            <Button variant="contained" onClick={() => navegar('/app/empresa')}>Activar la participación en Mi empresa</Button>
          ) : (
            <Alert severity="info">Pedile al administrador de la empresa que active la participación desde "Mi empresa".</Alert>
          )}
        </CardContent></Card>
      )}

      {datos?.participa && (
        <>
          {!datos.suficiente && (
            <Alert severity="info" sx={{ mb: 2 }}>
              <strong>Datos insuficientes para preservar el anonimato.</strong> Tu rubro tiene {datos.empresas}{' '}
              {datos.empresas === 1 ? 'empresa participante' : 'empresas participantes'}; la comparación aparece cuando haya {datos.minimo} o más.
              Mientras tanto ves tus propios valores.
            </Alert>
          )}
          {!datos.filas.length ? (
            <Alert severity="info" sx={{ mb: 2 }}>Todavía no tenés productos terminados activos con su costo calculado.</Alert>
          ) : (
            <Card sx={{ mb: 2 }}>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Indicador</TableCell><TableCell align="right">Mi empresa</TableCell>
                    <TableCell align="right">Promedio del rubro</TableCell><TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>Rango típico (P25–P75)</TableCell>
                    <TableCell>Posición</TableCell><TableCell />
                  </TableRow>
                </TableHead>
                <TableBody>
                  {datos.filas.map((f) => {
                    const p = POSICION[f.posicion]
                    return (
                      <TableRow key={f.clave}>
                        <TableCell sx={{ fontWeight: 600 }}>{f.indicador}</TableCell>
                        <TableCell align="right" sx={{ whiteSpace: 'nowrap', fontWeight: 600 }}>{valor(f, f.miValor)}</TableCell>
                        <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{valor(f, f.promedio)}</TableCell>
                        <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{f.p25 == null ? '—' : `${valor(f, f.p25)} – ${valor(f, f.p75)}`}</TableCell>
                        <TableCell><Chip size="small" variant="outlined" color={p.color} label={p.texto(f)} /></TableCell>
                        <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>
                          {f.posicion === 'PEOR' && <Button size="small" onClick={() => abrir(f.tema)}>Pedir ayuda</Button>}
                        </TableCell>
                      </TableRow>
                    )
                  })}
                </TableBody>
              </Table>
            </Card>
          )}

          {peores.length > 0 && (
            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, gap: 2, mb: 2 }}>
              {peores.map((f) => (
                <Card key={f.clave}><CardContent>
                  <Typography variant="subtitle2" sx={{ mb: 0.5 }}>¿Qué significa? · {f.indicador}</Typography>
                  <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>{f.interpretacion}</Typography>
                  <Button size="small" variant="outlined" onClick={() => abrir(f.tema)}>Solicitar asistencia sobre esto</Button>
                </CardContent></Card>
              ))}
            </Box>
          )}
          {datos.notas.map((n) => <Typography key={n} variant="caption" color="text.secondary" sx={{ display: 'block' }}>{n}</Typography>)}
        </>
      )}

      {solicitudes.length > 0 && (
        <Card sx={{ mt: 2 }}>
          <CardContent sx={{ pb: 0 }}><Typography variant="subtitle1" sx={{ fontWeight: 700 }}>Mis solicitudes al INTI</Typography></CardContent>
          <Table size="small">
            <TableHead><TableRow><TableCell>Fecha</TableCell><TableCell>Tema</TableCell><TableCell>Estado</TableCell></TableRow></TableHead>
            <TableBody>
              {solicitudes.map((s) => (
                <TableRow key={s.id}>
                  <TableCell>{fecha(s.fecha.slice(0, 10))}</TableCell>
                  <TableCell>{s.tema}</TableCell>
                  <TableCell>
                    <Chip size="small" variant="outlined" color={s.estado === 'ATENDIDA' ? 'success' : 'warning'}
                      label={s.estado === 'ATENDIDA' ? `Atendida${s.asesor ? ` por ${s.asesor}` : ''}` : 'Pendiente'} />
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </Card>
      )}

      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="sm">
        <DialogTitle>Solicitar asistencia al INTI</DialogTitle>
        {form && (
          <DialogContent sx={{ pt: '8px !important' }}>
            <TextField label="Tema *" value={form.tema} onChange={(e) => setForm({ ...form, tema: e.target.value })}
              placeholder="Ej.: Reducir la merma de proceso" error={!!errores.tema} helperText={errores.tema || ' '} />
            <TextField label="¿En qué necesitás ayuda? *" multiline minRows={4} value={form.mensaje}
              onChange={(e) => setForm({ ...form, mensaje: e.target.value })} error={!!errores.mensaje}
              helperText={errores.mensaje || 'La solicitud llega a los asesores del INTI Mendoza con tu nombre y el de tu empresa, para que puedan contactarte.'} />
          </DialogContent>
        )}
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={enviar}>Enviar solicitud</Button>
        </DialogActions>
      </Dialog>
      <Snackbar open={!!aviso} autoHideDuration={4000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

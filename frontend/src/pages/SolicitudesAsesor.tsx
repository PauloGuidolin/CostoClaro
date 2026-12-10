import { Alert, Box, Button, Card, CardContent, Chip, Snackbar, Typography } from '@mui/material'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { SolicitudAsistencia } from '../api/tipos'
import Titulo from '../components/Titulo'
import { fecha } from '../utils/formato'

/** Historia #31, criterio 6: pedidos de asistencia que las empresas le hacen al INTI Mendoza. */
export default function SolicitudesAsesor() {
  const [lista, setLista] = useState<SolicitudAsistencia[]>([])
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)

  const cargar = () => api.get<SolicitudAsistencia[]>('/asesor/solicitudes').then(setLista).catch((e: ApiError) => setError(e.message))
  useEffect(() => { cargar() }, [])

  const atender = async (s: SolicitudAsistencia) => {
    try {
      await api.post(`/asesor/solicitudes/${s.id}/atender`)
      setAviso(`Marcaste como atendida la solicitud de ${s.empresa}`); cargar()
    } catch (e) { if (e instanceof ApiError) setError(e.message) }
  }

  const pendientes = lista.filter((s) => s.estado === 'PENDIENTE').length

  return (
    <>
      <Titulo titulo="Solicitudes de asistencia"
        subtitulo={pendientes ? `${pendientes} ${pendientes === 1 ? 'pendiente' : 'pendientes'} · pedidos que las empresas le hacen al INTI` : 'Pedidos que las empresas le hacen al INTI'} />
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}
      {!lista.length && <Card sx={{ p: 4, textAlign: 'center', color: 'text.secondary' }}>Todavía no hay solicitudes de asistencia.</Card>}
      <Box sx={{ display: 'grid', gap: 1.5 }}>
        {lista.map((s) => (
          <Card key={s.id} sx={{ opacity: s.estado === 'ATENDIDA' ? 0.75 : 1 }}>
            <CardContent>
              <Box sx={{ display: 'flex', gap: 1, alignItems: 'flex-start', flexWrap: 'wrap' }}>
                <Box sx={{ flex: '1 1 260px', minWidth: 0 }}>
                  <Typography variant="subtitle1" sx={{ fontWeight: 700 }}>{s.tema}</Typography>
                  <Typography variant="body2" color="text.secondary">
                    {s.empresa}{s.rubro ? ` · ${s.rubro}` : ''}{s.localidad ? ` · ${s.localidad}` : ''} · {fecha(s.fecha.slice(0, 10))}
                  </Typography>
                </Box>
                <Chip size="small" variant="outlined" color={s.estado === 'ATENDIDA' ? 'success' : 'warning'}
                  label={s.estado === 'ATENDIDA' ? `Atendida${s.asesor ? ` por ${s.asesor}` : ''}` : 'Pendiente'} />
                {s.estado === 'PENDIENTE' && <Button size="small" variant="contained" onClick={() => atender(s)}>Marcar atendida</Button>}
              </Box>
              <Typography variant="body2" sx={{ mt: 1.5, whiteSpace: 'pre-line' }}>{s.mensaje}</Typography>
              <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 1 }}>
                Contacto: {s.contacto}{s.email ? ` · ${s.email}` : ''}{s.telefono ? ` · ${s.telefono}` : ''}
              </Typography>
            </CardContent>
          </Card>
        ))}
      </Box>
      <Snackbar open={!!aviso} autoHideDuration={3500} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

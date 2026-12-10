import { Box, Button, Chip, Typography } from '@mui/material'
import type { Observacion } from '../api/tipos'
import { fecha } from '../utils/formato'

/**
 * Observaciones de los asesores, de la más reciente a la más antigua (historias #28 y #29). La empresa puede marcarlas
 * como atendidas ({@code alAtender}); el asesor solo ve su estado.
 */
export default function ListaObservaciones({ lista, mostrarEmpresa = false, alAtender }: {
  lista: Observacion[]
  mostrarEmpresa?: boolean
  alAtender?: (o: Observacion, atendida: boolean) => void
}) {
  if (!lista.length) {
    return <Typography color="text.secondary" sx={{ py: 2 }}>Todavía no hay observaciones.</Typography>
  }
  return (
    <Box sx={{ display: 'grid', gap: 1.5 }}>
      {lista.map((o) => (
        <Box key={o.id} sx={{ border: 1, borderColor: 'divider', borderRadius: 1.5, p: 1.5, opacity: o.estado === 'ATENDIDA' ? 0.75 : 1 }}>
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, flexWrap: 'wrap', mb: 0.5 }}>
            <Typography variant="body2" sx={{ fontWeight: 700 }}>
              {mostrarEmpresa ? o.empresa : o.asesor}
            </Typography>
            <Typography variant="body2" color="text.secondary">· {fecha(o.fecha)}</Typography>
            <Chip size="small" label={o.temaDescripcion} />
            {o.producto && <Chip size="small" variant="outlined" label={o.producto} />}
            <Box sx={{ flex: 1 }} />
            <Chip size="small" variant="outlined" color={o.estado === 'ATENDIDA' ? 'success' : 'warning'}
              label={o.estado === 'ATENDIDA' ? `Atendida el ${fecha(o.fechaAtencion)}` : 'Abierta'} />
          </Box>
          <Typography variant="body2" sx={{ whiteSpace: 'pre-line' }}>{o.texto}</Typography>
          {alAtender && (
            <Box sx={{ mt: 1, textAlign: 'right' }}>
              <Button size="small" onClick={() => alAtender(o, o.estado !== 'ATENDIDA')}>
                {o.estado === 'ATENDIDA' ? 'Volver a abrir' : 'Marcar como atendida'}
              </Button>
            </Box>
          )}
        </Box>
      ))}
    </Box>
  )
}

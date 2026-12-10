import { Box, Typography } from '@mui/material'
import type { ReactNode } from 'react'

/** Encabezado de página; en pantallas chicas los botones bajan debajo del título. */
export default function Titulo({ titulo, subtitulo, acciones }: { titulo: string; subtitulo?: string; acciones?: ReactNode }) {
  return (
    <Box sx={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'flex-end', mb: 2.5, gap: { xs: 1.5, sm: 2 } }}>
      <Box sx={{ minWidth: 0, flex: '1 1 240px' }}>
        <Typography variant="h5">{titulo}</Typography>
        {subtitulo && <Typography color="text.secondary">{subtitulo}</Typography>}
      </Box>
      {acciones && <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1 }}>{acciones}</Box>}
    </Box>
  )
}

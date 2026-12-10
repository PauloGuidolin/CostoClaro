import { Box, Typography } from '@mui/material'
import type { ReactNode } from 'react'

export default function Titulo({ titulo, subtitulo, acciones }: { titulo: string; subtitulo?: string; acciones?: ReactNode }) {
  return (
    <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-end', mb: 2.5, gap: 2 }}>
      <Box>
        <Typography variant="h5">{titulo}</Typography>
        {subtitulo && <Typography color="text.secondary">{subtitulo}</Typography>}
      </Box>
      <Box>{acciones}</Box>
    </Box>
  )
}

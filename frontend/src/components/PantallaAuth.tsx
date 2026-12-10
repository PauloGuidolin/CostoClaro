import { Box, Card } from '@mui/material'
import type { ReactNode } from 'react'
import Logo from './Logo'

export default function PantallaAuth({ ancho = 420, children }: { ancho?: number; children: ReactNode }) {
  return (
    <Box sx={{ minHeight: '100vh', display: 'grid', placeItems: 'center', background: 'linear-gradient(160deg, #EEF6F3, #dcece6)', p: 2 }}>
      <Card variant="elevation" elevation={3} sx={{ width: '100%', maxWidth: ancho, p: { xs: 3, sm: 4 }, borderRadius: 3 }}>
        <Box sx={{ display: 'flex', justifyContent: 'center', mb: 2 }}>
          <Logo tamano={22} />
        </Box>
        {children}
      </Card>
    </Box>
  )
}

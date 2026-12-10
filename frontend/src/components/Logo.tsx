import { Box, Typography } from '@mui/material'

export default function Logo({ claro = false, tamano = 18 }: { claro?: boolean; tamano?: number }) {
  return (
    <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
      <Box component="img" src="/logo.svg" alt="" sx={{ width: tamano + 6, height: tamano + 6 }} />
      <Typography sx={{ fontWeight: 800, fontSize: tamano, color: claro ? '#fff' : 'primary.dark' }}>
        CostoClaro
      </Typography>
    </Box>
  )
}

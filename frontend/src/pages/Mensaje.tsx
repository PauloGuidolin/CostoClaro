import { Box, Button, Typography } from '@mui/material'
import { useNavigate } from 'react-router-dom'

export default function Mensaje({ titulo, texto }: { titulo: string; texto: string }) {
  const navegar = useNavigate()
  return (
    <Box sx={{ minHeight: '70vh', display: 'grid', placeItems: 'center', textAlign: 'center' }}>
      <Box>
        <Typography variant="h4">{titulo}</Typography>
        <Typography color="text.secondary" sx={{ my: 2 }}>{texto}</Typography>
        <Button variant="contained" onClick={() => navegar('/')}>Volver al inicio</Button>
      </Box>
    </Box>
  )
}

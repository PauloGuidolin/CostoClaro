import { Card, Typography } from '@mui/material'
import ConstructionIcon from '@mui/icons-material/ConstructionOutlined'

/** Marcador para las secciones que se programan en los próximos sprints. */
export default function Proximamente({ titulo, sprint }: { titulo: string; sprint: string }) {
  return (
    <Card sx={{ p: 5, textAlign: 'center' }}>
      <ConstructionIcon sx={{ fontSize: 48, color: 'secondary.main' }} />
      <Typography variant="h5" sx={{ mt: 1 }}>{titulo}</Typography>
      <Typography color="text.secondary">Esta sección se desarrolla en el {sprint} del plan del proyecto.</Typography>
    </Card>
  )
}

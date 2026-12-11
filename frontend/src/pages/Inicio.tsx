import { Box, Button, Card, Container, Stack, Typography } from '@mui/material'
import { Link as RouterLink, Navigate } from 'react-router-dom'
import { inicioDeRol, useAuth } from '../auth/AuthContext'
import Logo from '../components/Logo'

const BENEFICIOS = [
  ['Costos al día', 'Historial de precios y actualización masiva cuando sube la inflación.'],
  ['Precio con fundamento', 'Precio sugerido con y sin IVA según el margen que necesitás.'],
  ['Simulá antes de decidir', '¿Qué pasa con tus márgenes si el azúcar sube un 20 %?'],
  ['Acompañamiento INTI', 'Compartí tus costos con un asesor técnico del INTI Mendoza.'],
]

const PASOS = [
  ['1. Cargá tus datos', 'Insumos con sus precios, envases, puestos de mano de obra y los gastos fijos del mes.'],
  ['2. Armá la ficha técnica', 'Receta, proceso y presentaciones de cada producto en un asistente de cuatro pasos.'],
  ['3. Conocé tu costo y tu precio', 'El costo unitario y el precio sugerido se calculan solos y se recalculan con cada aumento.'],
]

// Criterio 4: enlaces de la barra superior que llevan a cada sección de la página
const SECCIONES = [['como-funciona', 'Cómo funciona'], ['beneficios', 'Beneficios'], ['inti', 'INTI Mendoza'], ['contacto', 'Contacto']]
const irA = (id: string) => document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' })

/** Historia #1: página de inicio pública. */
export default function Inicio() {
  const { usuario } = useAuth()
  if (usuario) return <Navigate to={inicioDeRol(usuario.rol)} replace />
  return (
    <Box sx={{ bgcolor: '#fff', minHeight: '100vh', display: 'flex', flexDirection: 'column' }}>
      <Container sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 1, py: 2 }}>
        <Logo />
        <Stack direction="row" spacing={0.5} sx={{ display: { xs: 'none', md: 'flex' } }}>
          {SECCIONES.map(([id, texto]) => (
            <Button key={id} color="inherit" onClick={() => irA(id)} sx={{ color: 'text.secondary' }}>{texto}</Button>
          ))}
        </Stack>
        <Stack direction="row" spacing={1}>
          <Button component={RouterLink} to="/ingresar" variant="outlined">Ingresar</Button>
          {/* En el celular el botón de registro ya está en el bloque principal: arriba queda solo "Ingresar". */}
          <Button component={RouterLink} to="/registro" variant="contained" sx={{ display: { xs: 'none', sm: 'inline-flex' } }}>Registrar mi empresa</Button>
        </Stack>
      </Container>
      {/* El bloque principal se estira para que el footer quede siempre al fondo de la pantalla. */}
      <Box sx={{ background: 'linear-gradient(160deg, #EEF6F3, #fff)', py: { xs: 6, md: 10 }, flex: 1, display: 'flex', alignItems: 'center' }}>
        <Container>
          <Typography variant="h3" sx={{ fontWeight: 800, color: 'primary.dark', maxWidth: 680, fontSize: { xs: 32, md: 46 } }}>
            Sabé cuánto te cuesta cada producto que elaborás
          </Typography>
          <Typography sx={{ fontSize: 18, color: 'text.secondary', maxWidth: 620, mt: 2, mb: 4 }}>
            Cargá tus recetas, materias primas, mano de obra y gastos. CostoClaro calcula el costo real y el precio de
            venta que necesitás para ganar.
          </Typography>
          <Button component={RouterLink} to="/registro" variant="contained" size="large">Registrar mi empresa</Button>
        </Container>
      </Box>
      <Container id="como-funciona" sx={{ py: { xs: 4, md: 6 }, scrollMarginTop: 16 }}>
        <Typography variant="h5" sx={{ fontWeight: 700, color: 'primary.dark', mb: 2 }}>Cómo funciona</Typography>
        <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', md: 'repeat(3, 1fr)' } }}>
          {PASOS.map(([t, d]) => (
            <Box key={t}>
              <Typography sx={{ fontWeight: 700, mb: 0.5 }}>{t}</Typography>
              <Typography color="text.secondary" sx={{ fontSize: 14 }}>{d}</Typography>
            </Box>
          ))}
        </Box>
      </Container>
      <Container id="beneficios" sx={{ pb: { xs: 4, md: 6 }, scrollMarginTop: 16 }}>
        <Typography variant="h5" sx={{ fontWeight: 700, color: 'primary.dark', mb: 2 }}>Beneficios</Typography>
        <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', md: 'repeat(4, 1fr)' } }}>
          {BENEFICIOS.map(([t, d]) => (
            <Card key={t} sx={{ p: 2.5 }}>
              <Typography sx={{ fontWeight: 700, color: 'primary.dark', mb: 0.5 }}>{t}</Typography>
              <Typography color="text.secondary" sx={{ fontSize: 14 }}>{d}</Typography>
            </Card>
          ))}
        </Box>
      </Container>
      <Box id="inti" sx={{ bgcolor: '#EEF6F3', py: { xs: 4, md: 6 }, scrollMarginTop: 16 }}>
        <Container>
          <Typography variant="h5" sx={{ fontWeight: 700, color: 'primary.dark', mb: 1 }}>Con el acompañamiento del INTI Mendoza</Typography>
          <Typography color="text.secondary" sx={{ maxWidth: 760 }}>
            Podés compartir tus costos, en modo lectura y por el tiempo que elijas, con un asesor técnico del INTI Mendoza.
            El asesor te deja observaciones para mejorar procesos, mermas y consumo de energía, y mide el impacto de cada
            asistencia. Si participás de forma anónima, también podés comparar tus indicadores con los de tu rubro.
          </Typography>
        </Container>
      </Box>
      <Container id="contacto" sx={{ py: { xs: 4, md: 6 }, scrollMarginTop: 16 }}>
        <Typography variant="h5" sx={{ fontWeight: 700, color: 'primary.dark', mb: 1 }}>Contacto</Typography>
        <Typography color="text.secondary">
          ¿Tenés dudas o querés que te ayudemos a empezar? Escribinos a{' '}
          <Box component="a" href="mailto:costoclarom@gmail.com" sx={{ color: 'primary.main' }}>costoclarom@gmail.com</Box>.
        </Typography>
      </Container>
      <Box sx={{ bgcolor: 'primary.dark', color: '#9fc9bc', py: 2, px: 2, textAlign: 'center', fontSize: 13 }}>
        CostoClaro · Sistema de costeo para pymes alimenticias · Prácticas Profesionales TUP
      </Box>
    </Box>
  )
}

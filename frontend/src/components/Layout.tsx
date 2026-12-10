import {
  Avatar, Badge, Box, Divider, Drawer, IconButton, List, ListItemButton, ListItemIcon, ListItemText, Menu, MenuItem, Tooltip,
  Typography,
} from '@mui/material'
import DashboardIcon from '@mui/icons-material/SpaceDashboardOutlined'
import InventoryIcon from '@mui/icons-material/Inventory2Outlined'
import LocalDrinkIcon from '@mui/icons-material/LocalDrinkOutlined'
import EngineeringIcon from '@mui/icons-material/EngineeringOutlined'
import ReceiptIcon from '@mui/icons-material/ReceiptLongOutlined'
import CategoryIcon from '@mui/icons-material/CategoryOutlined'
import FactoryIcon from '@mui/icons-material/FactoryOutlined'
import SellIcon from '@mui/icons-material/SellOutlined'
import ScienceIcon from '@mui/icons-material/ScienceOutlined'
import NotificationsIcon from '@mui/icons-material/NotificationsOutlined'
import AssessmentIcon from '@mui/icons-material/AssessmentOutlined'
import CompareIcon from '@mui/icons-material/CompareArrowsOutlined'
import HandshakeIcon from '@mui/icons-material/HandshakeOutlined'
import BusinessIcon from '@mui/icons-material/BusinessOutlined'
import GroupIcon from '@mui/icons-material/GroupOutlined'
import PersonIcon from '@mui/icons-material/PersonOutlined'
import LogoutIcon from '@mui/icons-material/Logout'
import SupportAgentIcon from '@mui/icons-material/SupportAgentOutlined'
import LabelIcon from '@mui/icons-material/LabelOutlined'
import InboxIcon from '@mui/icons-material/MoveToInboxOutlined'
import TiposProductoIcon from '@mui/icons-material/WidgetsOutlined'
import CommentIcon from '@mui/icons-material/CommentOutlined'
import MenuIcon from '@mui/icons-material/Menu'
import BuildIcon from '@mui/icons-material/BuildOutlined'
import StraightenIcon from '@mui/icons-material/StraightenOutlined'
import InsightsIcon from '@mui/icons-material/InsightsOutlined'
import { useEffect, useState, type ReactNode } from 'react'
import { api } from '../api/cliente'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import type { Rol } from '../api/tipos'
import { useAuth } from '../auth/AuthContext'
import Logo from './Logo'

interface Item {
  texto: string
  ruta: string
  icono: ReactNode
  roles: Rol[]
  disponible?: boolean // false = se programa en un sprint posterior
}

const E: Rol[] = ['ADMIN_EMPRESA', 'ENCARGADO_PRODUCCION', 'RESPONSABLE_COMERCIAL']
const ITEMS: Item[] = [
  { texto: 'Panel', ruta: '/app/panel', icono: <DashboardIcon />, roles: E, disponible: true },
  { texto: 'Insumos', ruta: '/app/insumos', icono: <InventoryIcon />, roles: E, disponible: true },
  { texto: 'Envases', ruta: '/app/envases', icono: <LocalDrinkIcon />, roles: E, disponible: true },
  { texto: 'Mano de obra', ruta: '/app/mano-de-obra', icono: <EngineeringIcon />, roles: ['ADMIN_EMPRESA', 'ENCARGADO_PRODUCCION'], disponible: true },
  { texto: 'Gastos fijos', ruta: '/app/gastos', icono: <ReceiptIcon />, roles: ['ADMIN_EMPRESA'], disponible: true },
  { texto: 'Categorías', ruta: '/app/categorias', icono: <CategoryIcon />, roles: E, disponible: true },
  { texto: 'Productos', ruta: '/app/productos', icono: <FactoryIcon />, roles: E, disponible: true },
  { texto: 'Lista de precios', ruta: '/app/precios', icono: <SellIcon />, roles: E, disponible: true },
  { texto: 'Simulador', ruta: '/app/simulador', icono: <ScienceIcon />, roles: ['ADMIN_EMPRESA', 'RESPONSABLE_COMERCIAL'], disponible: true },
  { texto: 'Alertas', ruta: '/app/alertas', icono: <NotificationsIcon />, roles: E, disponible: true },
  { texto: 'Reportes', ruta: '/app/reportes', icono: <AssessmentIcon />, roles: ['ADMIN_EMPRESA', 'RESPONSABLE_COMERCIAL'], disponible: true },
  { texto: 'Comparativa', ruta: '/app/comparativa', icono: <CompareIcon />, roles: ['ADMIN_EMPRESA', 'RESPONSABLE_COMERCIAL'], disponible: true },
  { texto: 'Asesoramiento', ruta: '/app/asesoramiento', icono: <HandshakeIcon />, roles: ['ADMIN_EMPRESA'], disponible: true },
  { texto: 'Intervenciones', ruta: '/app/intervenciones', icono: <BuildIcon />, roles: ['ADMIN_EMPRESA'], disponible: true },
  { texto: 'Mi empresa', ruta: '/app/empresa', icono: <BusinessIcon />, roles: ['ADMIN_EMPRESA'], disponible: true },
  { texto: 'Usuarios', ruta: '/app/usuarios', icono: <GroupIcon />, roles: ['ADMIN_EMPRESA'], disponible: true },
  { texto: 'Mis empresas', ruta: '/asesor/empresas', icono: <BusinessIcon />, roles: ['ASESOR'], disponible: true },
  { texto: 'Observaciones', ruta: '/asesor/observaciones', icono: <CommentIcon />, roles: ['ASESOR'], disponible: true },
  { texto: 'Intervenciones', ruta: '/asesor/intervenciones', icono: <BuildIcon />, roles: ['ASESOR'], disponible: true },
  { texto: 'Indicadores sectoriales', ruta: '/asesor/indicadores', icono: <InsightsIcon />, roles: ['ASESOR'], disponible: true },
  { texto: 'Solicitudes', ruta: '/asesor/solicitudes', icono: <InboxIcon />, roles: ['ASESOR'], disponible: true },
  { texto: 'Empresas', ruta: '/admin/empresas', icono: <BusinessIcon />, roles: ['ADMIN_SISTEMA'], disponible: true },
  { texto: 'Asesores', ruta: '/admin/asesores', icono: <SupportAgentIcon />, roles: ['ADMIN_SISTEMA'], disponible: true },
  { texto: 'Rubros', ruta: '/admin/rubros', icono: <LabelIcon />, roles: ['ADMIN_SISTEMA'], disponible: true },
  { texto: 'Tipos de producto', ruta: '/admin/productos-tipo', icono: <TiposProductoIcon />, roles: ['ADMIN_SISTEMA'], disponible: true },
  { texto: 'Unidades de medida', ruta: '/admin/unidades', icono: <StraightenIcon />, roles: ['ADMIN_SISTEMA'], disponible: true },
]

const ANCHO = 230

export default function Layout() {
  const { usuario, salir } = useAuth()
  const navegar = useNavigate()
  const { pathname } = useLocation()
  const [ancla, setAncla] = useState<HTMLElement | null>(null)
  const [menuAbierto, setMenuAbierto] = useState(false)
  const noLeidas = useAlertasNoLeidas(usuario ? E.includes(usuario.rol) : false, pathname)
  if (!usuario) return null
  const items = ITEMS.filter((i) => i.roles.includes(usuario.rol))

  // En pantallas chicas el menú se esconde y se abre con el botón ☰; en la PC queda fijo.
  const menu = (
    <>
      <Box sx={{ p: 2, pb: 1 }}>
        <Logo claro />
      </Box>
      <List dense sx={{ px: 1 }}>
        {items.map((i) => {
          const activo = pathname.startsWith(i.ruta)
          return (
            <ListItemButton
              key={i.ruta}
              onClick={() => { navegar(i.ruta); setMenuAbierto(false) }}
              sx={{
                borderRadius: 1.5, mb: 0.25, opacity: i.disponible ? 1 : 0.55,
                bgcolor: activo ? 'primary.main' : 'transparent',
                '&:hover': { bgcolor: activo ? 'primary.main' : 'rgba(255,255,255,.08)' },
              }}
            >
              <ListItemIcon sx={{ minWidth: 34, color: activo ? '#fff' : '#8fc4b5' }}>{i.icono}</ListItemIcon>
              <ListItemText primary={i.texto} slotProps={{ primary: { sx: { fontSize: 14, color: activo ? '#fff' : 'inherit', fontWeight: activo ? 600 : 400 } } }} />
            </ListItemButton>
          )
        })}
      </List>
    </>
  )
  const papel = { width: ANCHO, bgcolor: 'primary.dark', color: '#cfe9e1', border: 0 }

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh' }}>
      <Drawer variant="temporary" open={menuAbierto} onClose={() => setMenuAbierto(false)}
        slotProps={{ root: { keepMounted: true } }}
        sx={{ display: { xs: 'block', md: 'none' }, '& .MuiDrawer-paper': papel }}>
        {menu}
      </Drawer>
      <Drawer variant="permanent" sx={{ display: { xs: 'none', md: 'block' }, width: ANCHO, flexShrink: 0, '& .MuiDrawer-paper': papel }}>
        {menu}
      </Drawer>

      <Box sx={{ flex: 1, minWidth: 0 }}>
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 1, px: { xs: 1, sm: 3 }, py: { xs: 1, sm: 1.5 },
          bgcolor: '#fff', borderBottom: '1px solid #e3e8e6', position: 'sticky', top: 0, zIndex: 10 }}>
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 0.5, minWidth: 0 }}>
            <IconButton onClick={() => setMenuAbierto(true)} aria-label="Abrir menú" sx={{ display: { md: 'none' } }}>
              <MenuIcon />
            </IconButton>
            <Typography noWrap sx={{ fontWeight: 600, color: 'text.secondary' }}>{usuario.empresaNombre ?? ''}</Typography>
          </Box>
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 1 }}>
          {E.includes(usuario.rol) && (
            <Tooltip title={noLeidas ? `${noLeidas} ${noLeidas === 1 ? 'alerta nueva' : 'alertas nuevas'}` : 'Alertas'}>
              <IconButton onClick={() => navegar('/app/alertas')} aria-label="Alertas">
                <Badge badgeContent={noLeidas} color="error" max={99}><NotificationsIcon /></Badge>
              </IconButton>
            </Tooltip>
          )}
          <Box
            onClick={(e) => setAncla(e.currentTarget)}
            sx={{ display: 'flex', alignItems: 'center', gap: 1, cursor: 'pointer', borderRadius: 2, px: 1, py: 0.5, '&:hover': { bgcolor: '#f3f6f5' } }}
          >
            <Avatar sx={{ width: 32, height: 32, bgcolor: 'primary.light', fontSize: 14 }}>
              {usuario.nombre.slice(0, 1).toUpperCase()}
            </Avatar>
            <Box sx={{ lineHeight: 1.2, display: { xs: 'none', sm: 'block' } }}>
              <Typography sx={{ fontSize: 14, fontWeight: 600 }}>{usuario.nombre}</Typography>
              <Typography sx={{ fontSize: 12, color: 'text.secondary' }}>{usuario.rolDescripcion}</Typography>
            </Box>
          </Box>
          </Box>
          <Menu anchorEl={ancla} open={!!ancla} onClose={() => setAncla(null)}>
            <MenuItem onClick={() => { setAncla(null); navegar('/perfil') }}>
              <ListItemIcon><PersonIcon fontSize="small" /></ListItemIcon>Mi perfil
            </MenuItem>
            {usuario.rol === 'ADMIN_EMPRESA' && (
              <MenuItem onClick={() => { setAncla(null); navegar('/app/empresa') }}>
                <ListItemIcon><BusinessIcon fontSize="small" /></ListItemIcon>Mi empresa
              </MenuItem>
            )}
            <Divider />
            <MenuItem onClick={() => { setAncla(null); salir() }}>
              <ListItemIcon><LogoutIcon fontSize="small" /></ListItemIcon>Cerrar sesión
            </MenuItem>
          </Menu>
        </Box>
        <Box sx={{ p: { xs: 1.5, sm: 2, md: 3 }, maxWidth: 1200 }}>
          <Outlet />
        </Box>
      </Box>
    </Box>
  )
}

/** Evento que disparan las páginas al leer alertas, para que la campana se actualice enseguida. */
export const ALERTAS_CAMBIARON = 'costoclaro:alertas'

/** Historia #26, criterio 4: cantidad de alertas sin leer; se actualiza al navegar, al leer alertas y cada minuto. */
function useAlertasNoLeidas(activo: boolean, ruta: string) {
  const [n, setN] = useState(0)
  useEffect(() => {
    if (!activo) return
    const cargar = () => api.get<{ noLeidas: number }>('/alertas/no-leidas').then((r) => setN(r.noLeidas)).catch(() => {})
    cargar()
    const t = setInterval(cargar, 60000)
    window.addEventListener(ALERTAS_CAMBIARON, cargar)
    return () => { clearInterval(t); window.removeEventListener(ALERTAS_CAMBIARON, cargar) }
  }, [activo, ruta])
  return n
}

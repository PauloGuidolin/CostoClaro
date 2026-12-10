import { Box, CircularProgress } from '@mui/material'
import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import type { Rol } from '../api/tipos'
import { useAuth } from './AuthContext'

/** Exige sesión activa y, opcionalmente, alguno de los roles indicados (historia #4). */
export default function Protegida({ roles, children }: { roles?: Rol[]; children: ReactNode }) {
  const { usuario, cargando, salioVoluntariamente } = useAuth()
  const ubicacion = useLocation()
  if (cargando)
    return (
      <Box sx={{ display: 'grid', placeItems: 'center', height: '100vh' }}>
        <CircularProgress />
      </Box>
    )
  // Al cerrar sesión desde el menú se vuelve al inicio; si la sesión venció o no había sesión, a "Ingresar".
  if (!usuario && salioVoluntariamente) return <Navigate to="/" replace />
  if (!usuario) return <Navigate to="/ingresar" state={{ desde: ubicacion.pathname }} replace />
  if (roles && !roles.includes(usuario.rol)) return <Navigate to="/sin-permiso" replace />
  return <>{children}</>
}

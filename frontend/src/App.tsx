import { Navigate, Route, Routes, useParams } from 'react-router-dom'
import type { Rol } from './api/tipos'
import Protegida from './auth/Protegida'
import Layout from './components/Layout'
import Ingresar from './pages/Ingresar'
import ActualizarPrecios from './pages/ActualizarPrecios'
import Asesoramiento from './pages/Asesoramiento'
import Intervenciones from './pages/Intervenciones'
import Comparativa from './pages/Comparativa'
import IndicadoresSectoriales from './pages/IndicadoresSectoriales'
import SolicitudesAsesor from './pages/SolicitudesAsesor'
import AdminProductosTipo from './pages/AdminProductosTipo'
import EmpresaAsesorada from './pages/EmpresaAsesorada'
import MisEmpresas from './pages/MisEmpresas'
import ObservacionesAsesor from './pages/ObservacionesAsesor'
import AdminAsesores from './pages/AdminAsesores'
import AdminEmpresas from './pages/AdminEmpresas'
import AdminRubros from './pages/AdminRubros'
import Alertas from './pages/Alertas'
import Categorias from './pages/Categorias'
import Envases from './pages/Envases'
import FichaTecnica from './pages/FichaTecnica'
import FormacionPrecio from './pages/FormacionPrecio'
import HojaCostos from './pages/HojaCostos'
import GastosFijos from './pages/GastosFijos'
import Inicio from './pages/Inicio'
import Insumos from './pages/Insumos'
import ListaPrecios from './pages/ListaPrecios'
import Mensaje from './pages/Mensaje'
import ManoObra from './pages/ManoObra'
import MiEmpresa from './pages/MiEmpresa'
import Panel from './pages/Panel'
import Perfil from './pages/Perfil'
import Productos from './pages/Productos'
import Proximamente from './pages/Proximamente'
import Registro from './pages/Registro'
import Reportes from './pages/Reportes'
import Simulador from './pages/Simulador'
import Unidades from './pages/Unidades'
import Usuarios from './pages/Usuarios'
import Recuperar from './pages/Recuperar'
import Restablecer from './pages/Restablecer'

const EMPRESA: Rol[] = ['ADMIN_EMPRESA', 'ENCARGADO_PRODUCCION', 'RESPONSABLE_COMERCIAL']

// Secciones planificadas (ver punto 11 de la propuesta) que todavía muestran "Próximamente".
// Desde el Sprint 8 no queda ninguna: todas las secciones del menú están implementadas.
const PENDIENTES: [string, string, string][] = []

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Inicio />} />
      <Route path="/ingresar" element={<Ingresar />} />
      <Route path="/registro" element={<Registro />} />
      <Route path="/recuperar" element={<Recuperar />} />
      <Route path="/restablecer" element={<Restablecer />} />

      <Route element={<Protegida><Layout /></Protegida>}>
        <Route path="/perfil" element={<Perfil />} />
        <Route path="/app/panel" element={<Protegida roles={EMPRESA}><Panel /></Protegida>} />
        <Route path="/app/empresa" element={<Protegida roles={['ADMIN_EMPRESA']}><MiEmpresa /></Protegida>} />
        <Route path="/app/usuarios" element={<Protegida roles={['ADMIN_EMPRESA']}><Usuarios /></Protegida>} />
        <Route path="/app/insumos" element={<Protegida roles={EMPRESA}><Insumos /></Protegida>} />
        <Route path="/app/envases" element={<Protegida roles={EMPRESA}><Envases /></Protegida>} />
        <Route path="/app/insumos/actualizar" element={<Protegida roles={['ADMIN_EMPRESA', 'ENCARGADO_PRODUCCION']}><ActualizarPrecios /></Protegida>} />
        <Route path="/app/envases/actualizar" element={<Protegida roles={['ADMIN_EMPRESA', 'ENCARGADO_PRODUCCION']}><ActualizarPrecios key="envases" tipo="envases" /></Protegida>} />
        <Route path="/app/mano-de-obra" element={<Protegida roles={['ADMIN_EMPRESA', 'ENCARGADO_PRODUCCION']}><ManoObra /></Protegida>} />
        <Route path="/app/gastos" element={<Protegida roles={['ADMIN_EMPRESA']}><GastosFijos /></Protegida>} />
        <Route path="/app/categorias" element={<Protegida roles={EMPRESA}><Categorias /></Protegida>} />
        <Route path="/app/productos" element={<Protegida roles={EMPRESA}><Productos /></Protegida>} />
        <Route path="/app/productos/nuevo" element={<Protegida roles={['ADMIN_EMPRESA', 'ENCARGADO_PRODUCCION']}><FichaTecnica /></Protegida>} />
        <Route path="/app/productos/:id/editar" element={<Protegida roles={['ADMIN_EMPRESA', 'ENCARGADO_PRODUCCION']}><FichaTecnica /></Protegida>} />
        <Route path="/app/productos/:id" element={<Protegida roles={EMPRESA}><HojaCostos /></Protegida>} />
        <Route path="/app/productos/:id/precio" element={<Protegida roles={EMPRESA}><FormacionPrecio /></Protegida>} />
        <Route path="/app/precios" element={<Protegida roles={EMPRESA}><ListaPrecios /></Protegida>} />
        <Route path="/app/simulador" element={<Protegida roles={['ADMIN_EMPRESA', 'RESPONSABLE_COMERCIAL']}><Simulador /></Protegida>} />
        <Route path="/app/reportes" element={<Protegida roles={['ADMIN_EMPRESA', 'RESPONSABLE_COMERCIAL']}><Reportes /></Protegida>} />
        <Route path="/app/asesoramiento" element={<Protegida roles={['ADMIN_EMPRESA']}><Asesoramiento /></Protegida>} />
        <Route path="/app/intervenciones" element={<Protegida roles={['ADMIN_EMPRESA']}><Intervenciones modo="empresa" /></Protegida>} />
        <Route path="/app/comparativa" element={<Protegida roles={['ADMIN_EMPRESA', 'RESPONSABLE_COMERCIAL']}><Comparativa /></Protegida>} />
        <Route path="/app/alertas" element={<Protegida roles={EMPRESA}><Alertas /></Protegida>} />
        {PENDIENTES.map(([ruta, titulo, sprint]) => (
          <Route key={ruta} path={`/app/${ruta}`} element={<Protegida roles={EMPRESA}><Proximamente titulo={titulo} sprint={sprint} /></Protegida>} />
        ))}
        <Route path="/asesor/empresas" element={<Protegida roles={['ASESOR']}><MisEmpresas /></Protegida>} />
        <Route path="/asesor/empresas/:empresaId" element={<Protegida roles={['ASESOR']}><EmpresaAsesorada /></Protegida>} />
        <Route path="/asesor/empresas/:empresaId/productos/:id" element={<Protegida roles={['ASESOR']}><HojaAsesor /></Protegida>} />
        <Route path="/asesor/intervenciones" element={<Protegida roles={['ASESOR']}><Intervenciones modo="asesor" /></Protegida>} />
        <Route path="/asesor/observaciones" element={<Protegida roles={['ASESOR']}><ObservacionesAsesor /></Protegida>} />
        <Route path="/asesor/indicadores" element={<Protegida roles={['ASESOR']}><IndicadoresSectoriales /></Protegida>} />
        <Route path="/asesor/solicitudes" element={<Protegida roles={['ASESOR']}><SolicitudesAsesor /></Protegida>} />
        <Route path="/admin/empresas" element={<Protegida roles={['ADMIN_SISTEMA']}><AdminEmpresas /></Protegida>} />
        <Route path="/admin/asesores" element={<Protegida roles={['ADMIN_SISTEMA']}><AdminAsesores /></Protegida>} />
        <Route path="/admin/rubros" element={<Protegida roles={['ADMIN_SISTEMA']}><AdminRubros /></Protegida>} />
        <Route path="/admin/productos-tipo" element={<Protegida roles={['ADMIN_SISTEMA']}><AdminProductosTipo /></Protegida>} />
        <Route path="/admin/unidades" element={<Protegida roles={['ADMIN_SISTEMA']}><Unidades /></Protegida>} />
      </Route>

      <Route path="/sin-permiso" element={<Mensaje titulo="No tenés permiso para ver esta sección" texto="Si creés que es un error, consultá con el administrador de tu empresa." />} />
      <Route path="/app" element={<Navigate to="/app/panel" replace />} />
      <Route path="*" element={<Mensaje titulo="Página no encontrada" texto="La dirección que ingresaste no existe." />} />
    </Routes>
  )
}

/** Hoja de costos en modo solo lectura para el asesor (historia #29). */
function HojaAsesor() {
  const { empresaId } = useParams()
  return <HojaCostos base={`/asesor/empresas/${empresaId}`} volver={`/asesor/empresas/${empresaId}`} />
}

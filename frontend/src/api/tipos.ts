export type Rol =
  | 'ADMIN_EMPRESA'
  | 'ENCARGADO_PRODUCCION'
  | 'RESPONSABLE_COMERCIAL'
  | 'ASESOR'
  | 'ADMIN_SISTEMA'

export const ROLES_EMPRESA: { valor: Rol; nombre: string }[] = [
  { valor: 'ADMIN_EMPRESA', nombre: 'Administrador de empresa' },
  { valor: 'ENCARGADO_PRODUCCION', nombre: 'Encargado de producción' },
  { valor: 'RESPONSABLE_COMERCIAL', nombre: 'Responsable comercial' },
]

export interface Usuario {
  id: number
  nombre: string
  email: string
  telefono: string | null
  rol: Rol
  rolDescripcion: string
  activo: boolean
  empresaId: number | null
  empresaNombre: string | null
  resumenAlertas: boolean
}

export interface RespuestaSesion {
  token: string
  usuario: Usuario
}

export interface Empresa {
  id: number
  razonSocial: string
  cuit: string
  rubro: string
  condicionIva: string
  domicilio: string | null
  localidad: string
  participaIndicadores: boolean
  tieneLogo: boolean
}

export interface Parametros {
  precioKwh: number
  precioM3Gas: number
  ivaDefecto: number
  margenMinimo: number
  horasMoMes: number
  diasDesactualizado: number
  criterioProrrateo: 'HORAS_MO' | 'UNIDADES_PRODUCIDAS'
}

export interface ErrorApi {
  estado: number
  mensaje: string
  campos?: Record<string, string> | null
}

// ---------- Sprint 2: unidades, insumos y envases ----------

export type Magnitud = 'MASA' | 'VOLUMEN' | 'CANTIDAD'

export interface Unidad {
  id: number
  nombre: string
  simbolo: string
  magnitud: Magnitud
  magnitudDescripcion: string
  unidadBase: string
  factor: number
}

export type TipoEnvase = 'FRASCO' | 'TAPA' | 'ETIQUETA' | 'LATA' | 'BOLSA' | 'CAJA' | 'OTRO'

export interface Insumo {
  id: number
  tipo: 'INSUMO' | 'ENVASE'
  nombre: string
  categoria: string | null
  tipoEnvase: TipoEnvase | null
  tipoEnvaseDescripcion: string | null
  unidadId: number
  unidadSimbolo: string
  unidadCompra: string | null
  cantidadPorCompra: number
  merma: number
  proveedor: string | null
  precioCompra: number
  precioUnitario: number
  fechaPrecio: string // yyyy-mm-dd
  desactualizado: boolean
}

export interface PrecioHistorial {
  id: number
  fecha: string
  precioCompra: number
  precioUnitario: number
  usuario: string | null
}

export interface Historial {
  insumoId: number
  nombre: string
  unidadSimbolo: string
  precios: PrecioHistorial[]
}

export interface Opcion {
  valor: string
  descripcion: string
}

// ---------- Sprint 3: mano de obra, gastos fijos, categorías y actualización masiva ----------

export interface Puesto {
  id: number
  nombre: string
  costoDirecto: boolean
  sueldoBruto: number | null // null si el usuario no puede ver sueldos
  cargasSociales: number | null
  horasMensuales: number | null
  costoHora: number
}

export type CategoriaGasto =
  | 'EDIFICIO' | 'PERSONAL_INDIRECTO' | 'SERVICIOS' | 'MANTENIMIENTO' | 'SEGUROS' | 'ADMINISTRACION' | 'IMPUESTOS' | 'OTROS'

export interface Gasto {
  id: number
  periodo: string // AAAA-MM
  concepto: string
  categoria: CategoriaGasto
  categoriaDescripcion: string
  monto: number
}

export interface ResumenGastos {
  periodo: string
  gastos: Gasto[]
  total: number
  porCategoria: { categoria: CategoriaGasto; descripcion: string; monto: number; porcentaje: number }[]
  criterio: 'HORAS_MO' | 'UNIDADES_PRODUCIDAS'
  horasMoMes: number
  tasa: number | null
  periodoAnterior: string
  puedeCopiarAnterior: boolean
}

export interface Categoria {
  id: number
  nombre: string
  descripcion: string | null
  activa: boolean
  productos: number
}

export type TipoAjuste = 'PORCENTAJE' | 'MONTO'

export interface FilaAjuste {
  id: number
  nombre: string
  unidadSimbolo: string
  precioActual: number
  precioNuevo: number
  variacion: number
  error: string | null
}

export interface VistaPreviaAjuste {
  filas: FilaAjuste[]
  productosAfectados: number
  productosBajoMargen: number
  valido: boolean
  mensaje: string | null
}

// ---------- Productos y ficha técnica (Sprint 4, historias #16 a #20) ----------

export type TipoProducto = 'TERMINADO' | 'SEMIELABORADO'
export type EstadoProducto = 'BORRADOR' | 'ACTIVO' | 'INACTIVO'
export type EstadoMargen = 'EN_MARGEN' | 'BAJO_MINIMO' | 'SEMIELABORADO' | 'BORRADOR' | 'SIN_COSTO'

export interface ProductoFila {
  id: number
  nombre: string
  categoriaId: number
  categoria: string
  tipo: TipoProducto
  estado: EstadoProducto
  codigo: string | null
  unidadRendimiento: string
  unidadId: number | null
  unidadSimbolo: string | null
  presentacion: string | null
  cantidadPresentaciones: number
  costoUnitario: number | null
  precioVenta: number | null
  margenReal: number | null
  estadoMargen: EstadoMargen
}

export interface DatosGenerales {
  nombre: string
  categoriaId: number | null
  tipo: TipoProducto
  codigo: string | null
  rendimiento: number | null
  unidadRendimiento: string
  unidadId: number | null
  mermaProceso: number | null
  descripcion: string | null
  /** Historias #30 y #31: tipo de producto común al sector (opcional). */
  productoTipoId: number | null
}

export interface IngredienteFicha { insumoId: number | null; semielaboradoId: number | null; cantidad: number; unidadId: number }
export interface ManoObraFicha { puestoId: number; horas: number }
export interface EnvaseFicha { envaseId: number; cantidad: number }
export interface PresentacionFicha { id: number | null; nombre: string; factor: number; envases: EnvaseFicha[] }

export interface Ficha {
  id: number | null
  estado: EstadoProducto | null
  datos: DatosGenerales
  ingredientes: IngredienteFicha[]
  manoObra: ManoObraFicha[]
  kwh: number
  gasM3: number
  margen: number | null
  iva: number | null
  presentaciones: PresentacionFicha[]
}

export interface LineaIngrediente {
  nombre: string
  semielaborado: boolean
  cantidad: number
  unidad: string
  precioUnitario: number
  merma: number
  costo: number
}

export interface LineaManoObra { puesto: string; horas: number; costoHora: number; costo: number }

export interface CosteoPresentacion {
  id: number | null
  nombre: string
  factor: number
  materiaPrima: number | null // parte por unidad del costo directo
  manoObra: number | null
  energia: number | null
  costoDirecto: number | null
  costoEnvase: number
  costoIndirecto: number | null
  costoTotal: number | null
  precioSugerido: number | null
  precioSugeridoConIva: number | null
  precioVenta: number | null
  precioVentaConIva: number | null
  precioMayorista: number | null
  fechaPrecio: string | null
  margenReal: number | null
}

export interface Costeo {
  ingredientes: LineaIngrediente[]
  materiaPrima: number
  manoObra: LineaManoObra[]
  manoObraTotal: number
  energia: number
  costoDirectoLote: number
  unidadesUtiles: number | null
  costoDirectoUnitario: number | null
  tasaIndirectos: number
  costoIndirectoUnitario: number | null
  costoUnitario: number | null
  presentaciones: CosteoPresentacion[]
  margen: number
  iva: number
  margenMinimo: number
  avisos: string[]
}

export interface HojaCostos {
  id: number
  nombre: string
  categoria: string
  tipo: TipoProducto
  estado: EstadoProducto
  codigo: string | null
  rendimiento: number
  unidadRendimiento: string
  mermaProceso: number
  descripcion: string | null
  fechaCalculo: string | null
  costeo: Costeo
  insumosDesactualizados: string[]
  diasDesactualizado: number
  volumenAnual: number | null
}

// ---------- Formación de precio y lista de precios (Sprint 5, historias #22 y #23) ----------

export type Redondeo = 'SIN' | 'DECENA' | 'CENTENA'
export type TipoLista = 'MINORISTA' | 'MAYORISTA'

export interface DefinirPrecio { presentacionId: number; margen: number; descuentoMayorista: number; redondeo: Redondeo }

export interface ResultadoPrecio {
  costoTotal: number
  precioSinRedondeo: number
  minorista: number
  minoristaConIva: number
  mayorista: number
  mayoristaConIva: number
  margenMinorista: number
  margenMayorista: number
  margenMinimo: number
  iva: number
  minoristaBajoMinimo: boolean
  mayoristaBajoMinimo: boolean
}

export interface PrecioVigente {
  minorista: number
  mayorista: number | null
  fecha: string
  margen: number
  descuentoMayorista: number | null
  redondeo: Redondeo | null
  margenRealMinorista: number | null
  margenRealMayorista: number | null
}

export interface PresentacionPrecio { id: number; nombre: string; costoTotal: number | null; vigente: PrecioVigente | null }

export interface FormacionPrecio {
  productoId: number
  producto: string
  codigo: string | null
  margenFicha: number
  iva: number
  margenMinimo: number
  presentaciones: PresentacionPrecio[]
}

export interface PrecioHistorialProducto {
  id: number
  fecha: string
  costoTotal: number
  margen: number
  descuentoMayorista: number
  redondeo: Redondeo
  minorista: number
  mayorista: number
  usuario: string
}

export interface FilaLista {
  productoId: number
  presentacionId: number
  codigo: string | null
  producto: string
  categoriaId: number
  categoria: string
  presentacion: string
  precioSinIva: number
  precioConIva: number
  vigenteDesde: string | null
  margenReal: number | null
  bajoMinimo: boolean
}

// ---------- Panel, alertas y simulador (Sprint 6, historias #24, #25 y #26) ----------

export type TipoAlerta = 'MARGEN' | 'PRECIO_DESACTUALIZADO' | 'ASESORAMIENTO'
export type EstadoAlerta = 'NUEVA' | 'LEIDA' | 'RESUELTA'

export interface Alerta {
  id: number
  tipo: TipoAlerta
  tipoDescripcion: string
  estado: EstadoAlerta
  mensaje: string
  ruta: string | null
  fecha: string
}

export interface MargenProducto { id: number; nombre: string; margen: number; bajoMinimo: boolean }
export interface Aumento { id: number; nombre: string; tipo: 'INSUMO' | 'ENVASE'; precioAnterior: number; precioActual: number; variacion: number }

export interface PanelDatos {
  productosActivos: number
  margenPromedio: number | null
  variacionMargen: number | null
  bajoMinimo: number
  preciosDesactualizados: number
  diasDesactualizado: number
  margenMinimo: number
  margenes: MargenProducto[]
  aumentos: Aumento[]
  alertas: Alerta[]
  alertasNoLeidas: number
  pasos: { insumos: boolean; manoObra: boolean; gastos: boolean; productos: boolean }
}

export type TipoVariable = 'INSUMO' | 'CATEGORIA_INSUMO' | 'PUESTO' | 'ENERGIA_ELECTRICA' | 'GAS' | 'GASTOS_FIJOS'
export type TipoCambio = 'PORCENTAJE' | 'VALOR'

export interface VariableSimulada {
  tipo: TipoVariable
  id: number | null
  categoria: string | null
  cambio: TipoCambio
  valor: number
}

export interface VariableResuelta { descripcion: string; unidad: string; valorActual: number | null; valorSimulado: number }

export interface FilaSimulacion {
  productoId: number
  producto: string
  presentacion: string
  categoria: string
  precioVenta: number | null
  costoActual: number
  costoSimulado: number
  variacionCosto: number | null
  margenActual: number | null
  margenSimulado: number | null
  bajoMinimo: boolean
  precioNecesario: number | null
}

export interface ResultadoSimulacion {
  variables: VariableResuelta[]
  filas: FilaSimulacion[]
  productosAfectados: number
  productosBajoMinimo: number
  margenMinimo: number
  resumen: string
}

export interface OpcionesSimulador {
  insumos: { id: number; nombre: string; tipo: 'INSUMO' | 'ENVASE'; categoria: string | null; unidad: string; precioUnitario: number }[]
  categorias: string[]
  puestos: { id: number; nombre: string; costoHora: number }[]
  precioKwh: number
  precioGas: number
  gastosFijos: number
}

export interface Escenario { id: number; nombre: string; variables: VariableSimulada[]; usuario: string | null; fecha: string }

// ---------- Sprint 7: administración del sistema (#33) ----------

export interface ResumenAdmin { empresasActivas: number; empresasSuspendidas: number; usuarios: number; asesores: number; altasDelMes: number }

export interface EmpresaAdmin {
  id: number; razonSocial: string; cuit: string; rubro: string; localidad: string | null
  usuarios: number; fechaAlta: string; activa: boolean
}

export interface Asesor {
  id: number; nombre: string; email: string; organismo: string | null; especialidad: string | null
  activo: boolean; fechaAlta: string
}

export interface RubroAdmin { id: number; nombre: string; activo: boolean; empresas: number }

// ---------- Sprint 7: reportes (#27) ----------

export type TipoReporte = 'COSTOS' | 'RENTABILIDAD' | 'EVOLUCION' | 'EQUILIBRIO' | 'INSUMOS' | 'GASTOS'
export type TipoColumna = 'TEXTO' | 'PESOS' | 'PORCENTAJE' | 'NUMERO'

export interface Reporte {
  tipo: TipoReporte; titulo: string; subtitulo: string
  indicadores: { titulo: string; valor: string }[]
  grafico: {
    tipo: 'BARRAS' | 'APILADO' | 'LINEA'; titulo: string; unidad: string; etiquetas: string[]
    series: { nombre: string; valores: number[] }[]
    referencia: number | null; referenciaTexto: string | null; destacados: boolean[] | null
  } | null
  columnas: { titulo: string; tipo: TipoColumna }[]
  filas: (string | number | null)[][]
  filasTotal: number[]
  notas: string[]
}

// ---------- Sprint 8: asesoramiento (#28, #29) ----------

export interface AsesorOpcion { id: number; nombre: string; organismo: string | null; especialidad: string | null }

export type EstadoAcceso = 'ACTIVO' | 'REVOCADO' | 'VENCIDO'

export interface AccesoAsesor {
  id: number; asesorId: number; asesor: string; organismo: string | null; alcance: string; categoriaId: number | null
  vigencia: string; incluyeGastos: boolean; estado: EstadoAcceso; fechaAlta: string
}

export type TemaObservacion = 'COSTOS' | 'PROCESO' | 'ENERGIA' | 'CALIDAD' | 'OTRO'

export interface Observacion {
  id: number; empresaId: number; empresa: string; asesor: string; organismo: string | null
  productoId: number | null; producto: string | null; tema: TemaObservacion; temaDescripcion: string; texto: string
  estado: 'ABIERTA' | 'ATENDIDA'; fecha: string; fechaAtencion: string | null
}

export interface EmpresaAsesorada {
  empresaId: number; razonSocial: string; rubro: string; localidad: string | null; productos: number; bajoMinimo: number
  margenPromedio: number | null; vigencia: string; alcance: string; incluyeGastos: boolean; observacionesAbiertas: number
}

export interface MisEmpresas { empresas: number; bajoMinimo: number; observacionesAbiertas: number; lista: EmpresaAsesorada[] }

export interface AccesoEmpresa {
  empresaId: number; razonSocial: string; rubro: string; alcance: string; categoriaId: number | null
  vigencia: string; incluyeGastos: boolean
}

// ---------- Sprint 8: intervenciones (#32) ----------

export type TipoIntervencion = 'PROCESO' | 'ENERGIA' | 'COSTOS' | 'CALIDAD' | 'OTRO'
export type EstadoIntervencion = 'PLANIFICADA' | 'EN_CURSO' | 'FINALIZADA'

export interface IntervencionFila {
  id: number; empresaId: number; empresa: string; asesor: string; titulo: string; tipo: TipoIntervencion
  tipoDescripcion: string; fechaInicio: string; fechaFin: string; estado: EstadoIntervencion; productos: string[]
}

export interface ProductoImpacto {
  productoId: number; producto: string; presentacion: string | null
  costoBase: number | null; costoActual: number | null; variacionCosto: number | null
  mermaBase: number | null; mermaActual: number | null; kwhBase: number | null; kwhActual: number | null
  margenBase: number | null; margenActual: number | null; volumenAnual: number | null; ahorroAnual: number | null
}

export interface DetalleIntervencion {
  intervencion: IntervencionFila
  descripcion: string | null
  productos: ProductoImpacto[]
  resumen: {
    mermaBase: number | null; mermaActual: number | null; variacionCosto: number | null; costoBase: number | null
    costoActual: number | null; margenBase: number | null; margenActual: number | null; ahorroAnual: number | null
    faltaVolumen: boolean
  }
  evolucion: { meses: string[]; series: { nombre: string; valores: (number | null)[] }[]; inicio: number | null; fin: number | null }
  notas: string[]
  editable: boolean
}

// ---------- Sprint 8: indicadores sectoriales (#30) y comparativa (#31) ----------

export interface ProductoTipo { id: number; nombre: string; rubro: string | null; activo: boolean; productos: number }

export interface Composicion { materiaPrima: number; manoObra: number; energia: number; envase: number; indirectos: number }
export interface EnergiaRubro { rubro: string; empresas: number; valor: number | null }
export interface FilaDispersion { tipo: string; empresas: number; promedio: number; minimo: number; maximo: number; oportunidad: 'Alta' | 'Media' | 'Baja' }

export interface IndicadoresSectoriales {
  rubro: string; periodo: string; periodoTexto: string; minimo: number; suficiente: boolean; empresas: number; productos: number
  mermaPromedio: number | null; pesoEnergia: number | null; energiaPorKg: number | null; energiaRubros: EnergiaRubro[]
  composicion: Composicion | null; dispersion: FilaDispersion[]; tiposSinDatos: number; notas: string[]; fechaCalculo: string | null
}
export interface FiltrosIndicadores { rubros: string[]; periodos: { valor: string; texto: string }[] }

export type PosicionComparativa = 'MEJOR' | 'PROMEDIO' | 'PEOR' | 'SIN_DATOS'
export interface FilaComparativa {
  clave: string; indicador: string; pesos: boolean; mayorEsMejor: boolean; miValor: number | null; promedio: number | null
  p25: number | null; p75: number | null; empresas: number; posicion: PosicionComparativa; interpretacion: string | null; tema: string
}
export interface Comparativa {
  participa: boolean; rubro: string; empresas: number; minimo: number; suficiente: boolean; periodoTexto: string
  filas: FilaComparativa[]; productosSinTipo: number; notas: string[]
}

export interface SolicitudAsistencia {
  id: number; empresaId: number; empresa: string; rubro: string | null; localidad: string | null; contacto: string
  email: string | null; telefono: string | null; tema: string; mensaje: string; estado: 'PENDIENTE' | 'ATENDIDA'
  fecha: string; asesor: string | null; fechaAtencion: string | null
}

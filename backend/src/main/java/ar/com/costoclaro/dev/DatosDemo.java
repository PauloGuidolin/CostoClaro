package ar.com.costoclaro.dev;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.categoria.CategoriaProductoDtos.GuardarCategoria;
import ar.com.costoclaro.categoria.CategoriaProductoRepositorio;
import ar.com.costoclaro.categoria.CategoriaProductoServicio;
import ar.com.costoclaro.empresa.Empresa;
import ar.com.costoclaro.empresa.EmpresaRepositorio;
import ar.com.costoclaro.empresa.ParametrosCosteo;
import ar.com.costoclaro.empresa.ParametrosCosteoRepositorio;
import ar.com.costoclaro.gasto.CategoriaGasto;
import ar.com.costoclaro.gasto.GastoFijoDtos.GuardarGasto;
import ar.com.costoclaro.gasto.GastoFijoRepositorio;
import ar.com.costoclaro.gasto.GastoFijoServicio;
import ar.com.costoclaro.insumo.InsumoDtos.GuardarEnvase;
import ar.com.costoclaro.insumo.InsumoDtos.GuardarInsumo;
import ar.com.costoclaro.insumo.InsumoRepositorio;
import ar.com.costoclaro.insumo.InsumoServicio;
import ar.com.costoclaro.insumo.TipoEnvase;
import ar.com.costoclaro.manoobra.PuestoDtos.GuardarPuesto;
import ar.com.costoclaro.manoobra.PuestoRepositorio;
import ar.com.costoclaro.manoobra.PuestoServicio;
import ar.com.costoclaro.insumo.Insumo;
import ar.com.costoclaro.insumo.TipoInsumo;
import ar.com.costoclaro.manoobra.Puesto;
import ar.com.costoclaro.producto.ProductoDtos.DatosGenerales;
import ar.com.costoclaro.producto.ProductoDtos.EnvaseDto;
import ar.com.costoclaro.producto.ProductoDtos.IngredienteDto;
import ar.com.costoclaro.producto.ProductoDtos.Ingredientes;
import ar.com.costoclaro.producto.ProductoDtos.ManoObraDto;
import ar.com.costoclaro.producto.ProductoDtos.PresentacionDto;
import ar.com.costoclaro.producto.ProductoDtos.Presentaciones;
import ar.com.costoclaro.producto.ProductoDtos.Proceso;
import ar.com.costoclaro.producto.ProductoRepositorio;
import ar.com.costoclaro.producto.ProductoServicio;
import ar.com.costoclaro.alerta.AlertaServicio;
import ar.com.costoclaro.alerta.MargenMensual;
import ar.com.costoclaro.alerta.MargenMensualRepositorio;
import ar.com.costoclaro.producto.PrecioDtos.DefinirPrecio;
import ar.com.costoclaro.producto.PrecioProductoRepositorio;
import ar.com.costoclaro.producto.PrecioServicio;
import ar.com.costoclaro.producto.EstadoProducto;
import ar.com.costoclaro.costeo.CalculadoraCostos.Redondeo;
import ar.com.costoclaro.producto.TipoProducto;
import ar.com.costoclaro.categoria.CategoriaProducto;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import ar.com.costoclaro.unidad.UnidadMedida;
import ar.com.costoclaro.unidad.UnidadMedidaRepositorio;
import ar.com.costoclaro.usuario.Rol;
import ar.com.costoclaro.usuario.Usuario;
import ar.com.costoclaro.usuario.UsuarioRepositorio;

/**
 * Carga datos de prueba la primera vez que se inicia con el perfil "dev".
 * Todos los usuarios demo usan la contraseña Demo1234.
 */
@Component
@Profile("dev")
public class DatosDemo implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosDemo.class);
    private static final String PASSWORD = "Demo1234";
    private static final String CUIT_DEMO = "30712345671";

    private final EmpresaRepositorio empresas;
    private final ParametrosCosteoRepositorio parametros;
    private final UsuarioRepositorio usuarios;
    private final PasswordEncoder encoder;
    private final InsumoRepositorio insumos;
    private final InsumoServicio insumoServicio;
    private final UnidadMedidaRepositorio unidades;
    private final PuestoRepositorio puestos;
    private final PuestoServicio puestoServicio;
    private final GastoFijoRepositorio gastos;
    private final GastoFijoServicio gastoServicio;
    private final CategoriaProductoRepositorio categorias;
    private final CategoriaProductoServicio categoriaServicio;
    private final ProductoRepositorio productos;
    private final ProductoServicio productoServicio;
    private final PrecioProductoRepositorio precios;
    private final PrecioServicio precioServicio;
    private final AlertaServicio alertas;
    private final MargenMensualRepositorio margenes;

    public DatosDemo(EmpresaRepositorio empresas, ParametrosCosteoRepositorio parametros,
                     UsuarioRepositorio usuarios, PasswordEncoder encoder, InsumoRepositorio insumos,
                     InsumoServicio insumoServicio, UnidadMedidaRepositorio unidades,
                     PuestoRepositorio puestos, PuestoServicio puestoServicio,
                     GastoFijoRepositorio gastos, GastoFijoServicio gastoServicio,
                     CategoriaProductoRepositorio categorias, CategoriaProductoServicio categoriaServicio,
                     ProductoRepositorio productos, ProductoServicio productoServicio,
                     PrecioProductoRepositorio precios, PrecioServicio precioServicio,
                     AlertaServicio alertas, MargenMensualRepositorio margenes) {
        this.empresas = empresas;
        this.parametros = parametros;
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.insumos = insumos;
        this.insumoServicio = insumoServicio;
        this.unidades = unidades;
        this.puestos = puestos;
        this.puestoServicio = puestoServicio;
        this.gastos = gastos;
        this.gastoServicio = gastoServicio;
        this.categorias = categorias;
        this.categoriaServicio = categoriaServicio;
        this.productos = productos;
        this.productoServicio = productoServicio;
        this.precios = precios;
        this.precioServicio = precioServicio;
        this.alertas = alertas;
        this.margenes = margenes;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarios.count() == 0) {
            cargarEmpresaYUsuarios();
        }
        empresas.findByCuit(CUIT_DEMO).ifPresent(e -> {
            if (insumos.countByEmpresaId(e.getId()) == 0) {
                cargarInsumosYEnvases(e);
            }
            if (puestos.countByEmpresaId(e.getId()) == 0) {
                cargarPuestos(e.getId());
            }
            if (gastos.countByEmpresaId(e.getId()) == 0) {
                cargarGastos(e.getId());
            }
            if (categorias.countByEmpresaId(e.getId()) == 0) {
                cargarCategorias(e.getId());
            }
            if (productos.countByEmpresaId(e.getId()) == 0) {
                cargarProductos(e.getId());
            }
            if (precios.contarCargadosPorUsuarios(e.getId()) == 0) {
                cargarPrecios(e.getId());
            }
            cargarMargenMesAnterior(e.getId());
        });
    }

    private void cargarEmpresaYUsuarios() {
        Empresa e = new Empresa();
        e.setRazonSocial("Conservas del Valle S.R.L.");
        e.setCuit(CUIT_DEMO);
        e.setRubro("Conservas y dulces");
        e.setLocalidad("Luján de Cuyo, Mendoza");
        e.setDomicilio("Ruta 7 km 1050");
        empresas.save(e);

        ParametrosCosteo p = new ParametrosCosteo(e);
        p.setPrecioKwh(new BigDecimal("180"));
        p.setPrecioM3Gas(new BigDecimal("350"));
        p.setHorasMoMes(new BigDecimal("640"));
        parametros.save(p);

        crear(e, "María Gómez", "maria@demo.com", Rol.ADMIN_EMPRESA, null);
        crear(e, "Jorge Díaz", "jorge@demo.com", Rol.ENCARGADO_PRODUCCION, null);
        crear(e, "Lucía Pérez", "lucia@demo.com", Rol.RESPONSABLE_COMERCIAL, null);
        crear(null, "Ing. Pablo Ruiz", "asesor@demo.com", Rol.ASESOR, "INTI Mendoza");
        crear(null, "Admin CostoClaro", "admin@demo.com", Rol.ADMIN_SISTEMA, "CostoClaro");
        log.info("Datos demo cargados. Usuarios: maria@demo.com, jorge@demo.com, lucia@demo.com, asesor@demo.com, admin@demo.com (contraseña {})", PASSWORD);
    }

    /** Insumos y envases del ejemplo de la propuesta (Mermelada de durazno 454 g), con algo de historial. */
    private void cargarInsumosYEnvases(Empresa e) {
        Long empresaId = e.getId();
        Long usuarioId = usuarios.findByEmailIgnoreCase("jorge@demo.com").map(Usuario::getId).orElse(null);
        Long kg = unidades.findBySimbolo("kg").map(UnidadMedida::getId).orElseThrow();
        LocalDate hoy = LocalDate.now();

        var durazno = insumoServicio.crearInsumo(empresaId, usuarioId, insumo("Durazno fresco", "Frutas", kg, "Cajón (20 kg)", "14000", "20", "15", "Finca Los Álamos", hoy.minusMonths(5)));
        insumoServicio.editarInsumo(empresaId, usuarioId, durazno.id(), insumo("Durazno fresco", "Frutas", kg, "Cajón (20 kg)", "16000", "20", "15", "Finca Los Álamos", hoy.minusMonths(2)));
        insumoServicio.editarInsumo(empresaId, usuarioId, durazno.id(), insumo("Durazno fresco", "Frutas", kg, "Cajón (20 kg)", "18000", "20", "15", "Finca Los Álamos", hoy.minusDays(7)));

        var azucar = insumoServicio.crearInsumo(empresaId, usuarioId, insumo("Azúcar común tipo A", "Endulzantes", kg, "Bolsa (50 kg)", "48000", "50", "0", "Distribuidora Cuyo", hoy.minusMonths(4)));
        insumoServicio.editarInsumo(empresaId, usuarioId, azucar.id(), insumo("Azúcar común tipo A", "Endulzantes", kg, "Bolsa (50 kg)", "55000", "50", "0", "Distribuidora Cuyo", hoy.minusDays(11)));

        var pectina = insumoServicio.crearInsumo(empresaId, usuarioId, insumo("Pectina cítrica", "Aditivos", kg, "Bolsa (1 kg)", "16500", "1", "0", null, hoy.minusMonths(8)));
        insumoServicio.editarInsumo(empresaId, usuarioId, pectina.id(), insumo("Pectina cítrica", "Aditivos", kg, "Bolsa (1 kg)", "25100", "1", "0", null, hoy.minusMonths(4)));
        insumoServicio.editarInsumo(empresaId, usuarioId, pectina.id(), insumo("Pectina cítrica", "Aditivos", kg, "Bolsa (1 kg)", "28000", "1", "0", null, hoy.minusDays(85)));

        insumoServicio.crearInsumo(empresaId, usuarioId, insumo("Ácido cítrico", "Aditivos", kg, "Bolsa (1 kg)", "9000", "1", "0", null, hoy.minusDays(19)));
        insumoServicio.crearInsumo(empresaId, usuarioId, insumo("Ciruela D'Agen", "Frutas", kg, "Cajón (20 kg)", "25000", "20", "8", "Finca Los Álamos", hoy.minusDays(8)));
        insumoServicio.crearInsumo(empresaId, usuarioId, insumo("Tomate perita", "Hortalizas", kg, "Cajón (18 kg)", "11700", "18", "12", null, hoy.minusDays(4)));
        insumoServicio.crearInsumo(empresaId, usuarioId, insumo("Aceituna arbequina", "Frutas", kg, "Bin (25 kg)", "37000", "25", "3", null, hoy.minusDays(121)));
        insumoServicio.crearInsumo(empresaId, usuarioId, insumo("Sal fina", "Condimentos", kg, "Bolsa (25 kg)", "13000", "25", "0", null, hoy.minusDays(21)));

        insumoServicio.crearEnvase(empresaId, usuarioId, envase("Frasco de vidrio 454 g", TipoEnvase.FRASCO, "320", "12", "Vidriería Cuyo", hoy.minusDays(14)));
        insumoServicio.crearEnvase(empresaId, usuarioId, envase("Tapa twist-off 70 mm", TipoEnvase.TAPA, "90", "100", "Envases Andinos", hoy.minusDays(14)));
        insumoServicio.crearEnvase(empresaId, usuarioId, envase("Etiqueta autoadhesiva", TipoEnvase.ETIQUETA, "45", "500", "Gráfica Sur", hoy.minusDays(29)));
        insumoServicio.crearEnvase(empresaId, usuarioId, envase("Lata 820 g", TipoEnvase.LATA, "410", "24", "Envases Andinos", hoy.minusDays(7)));
        insumoServicio.crearEnvase(empresaId, usuarioId, envase("Bolsa doypack 500 g", TipoEnvase.BOLSA, "135", "100", "Flexibles SA", hoy.minusDays(9)));
        insumoServicio.crearEnvase(empresaId, usuarioId, envase("Caja corrugada x12", TipoEnvase.CAJA, "780", "25", "Cartonera Mza", hoy.minusDays(24)));
        log.info("Insumos y envases demo cargados para {}", e.getRazonSocial());
    }

    /** Puestos de la maqueta de la historia #13. */
    private void cargarPuestos(Long empresaId) {
        puestoServicio.crear(empresaId, puesto("Operario de elaboración", "780000", "160"));
        puestoServicio.crear(empresaId, puesto("Operario de envasado", "720000", "160"));
        puestoServicio.crear(empresaId, puesto("Supervisor de planta", "1150000", "176"));
        puestoServicio.crear(empresaId, puesto("Ayudante", "640000", "160"));
    }

    private static GuardarPuesto puesto(String nombre, String sueldo, String horas) {
        return new GuardarPuesto(nombre, false, new BigDecimal(sueldo), new BigDecimal("33"), new BigDecimal(horas), null);
    }

    /**
     * Gastos del mes anterior y del actual. Los del mes actual suman $ 2.400.000, como el ejemplo de la propuesta
     * ($ 2.400.000 ÷ 640 h = $ 3.750 por hora de MO). El mes siguiente queda vacío para probar "Copiar mes anterior".
     */
    private void cargarGastos(Long empresaId) {
        String actual = YearMonth.now().toString();
        String anterior = YearMonth.now().minusMonths(1).toString();
        Object[][] filas = {
                {"Alquiler de nave", CategoriaGasto.EDIFICIO, "850000", "800000"},
                {"Sueldos administrativos", CategoriaGasto.PERSONAL_INDIRECTO, "980000", "950000"},
                {"Servicios (agua, internet)", CategoriaGasto.SERVICIOS, "120000", "110000"},
                {"Mantenimiento de equipos", CategoriaGasto.MANTENIMIENTO, "210000", "180000"},
                {"Seguros", CategoriaGasto.SEGUROS, "95000", "95000"},
                {"Honorarios contables", CategoriaGasto.ADMINISTRACION, "145000", "140000"},
        };
        for (Object[] f : filas) {
            gastoServicio.crear(empresaId, new GuardarGasto(actual, (String) f[0], (CategoriaGasto) f[1], new BigDecimal((String) f[2])));
            gastoServicio.crear(empresaId, new GuardarGasto(anterior, (String) f[0], (CategoriaGasto) f[1], new BigDecimal((String) f[3])));
        }
    }

    /** Categorías de la maqueta de la historia #15. */
    private void cargarCategorias(Long empresaId) {
        categoriaServicio.crear(empresaId, new GuardarCategoria("Dulces y mermeladas", "Mermeladas, dulces y jaleas", true));
        categoriaServicio.crear(empresaId, new GuardarCategoria("Conservas", "Frutas en almíbar y hortalizas", true));
        categoriaServicio.crear(empresaId, new GuardarCategoria("Deshidratados", "Frutas y hortalizas desecadas", true));
        categoriaServicio.crear(empresaId, new GuardarCategoria("Aceites", "Aceite de oliva", true));
        categoriaServicio.crear(empresaId, new GuardarCategoria("Semielaborados", "Pulpas y jarabes de uso industrial", true));
        categoriaServicio.crear(empresaId, new GuardarCategoria("Salsas", "Salsas y aderezos", false));
    }

    /**
     * Productos de la maqueta de la historia #16. La Mermelada de durazno usa la receta del ejemplo de la propuesta
     * (el costo hora del operario sale de su sueldo, por eso el costo difiere unos centavos de $ 1.427,51).
     */
    private void cargarProductos(Long empresaId) {
        Map<String, Long> ins = insumos.listarActivos(empresaId, TipoInsumo.INSUMO).stream().collect(Collectors.toMap(Insumo::getNombre, Insumo::getId));
        Map<String, Long> env = insumos.listarActivos(empresaId, TipoInsumo.ENVASE).stream().collect(Collectors.toMap(Insumo::getNombre, Insumo::getId));
        Map<String, Long> pue = puestos.findByEmpresaIdAndActivoTrueOrderByNombre(empresaId).stream().collect(Collectors.toMap(Puesto::getNombre, Puesto::getId));
        Map<String, Long> cat = categorias.findByEmpresaIdOrderByNombre(empresaId).stream().collect(Collectors.toMap(CategoriaProducto::getNombre, CategoriaProducto::getId));
        Long kg = unidades.findBySimbolo("kg").map(UnidadMedida::getId).orElseThrow();
        Long g = unidades.findBySimbolo("g").map(UnidadMedida::getId).orElseThrow();

        // Semielaborado: pulpa de durazno por kg
        var pulpa = productoServicio.crear(empresaId, new DatosGenerales("Pulpa de durazno (kg)", cat.get("Semielaborados"),
                TipoProducto.SEMIELABORADO, "SEM-PUL-01", d("80"), "kg de pulpa", kg, d("0"), "Pulpa tamizada para mermeladas y salsas.", null));
        productoServicio.guardarIngredientes(empresaId, pulpa.id(), new Ingredientes(List.of(
                new IngredienteDto(ins.get("Durazno fresco"), null, d("100"), kg),
                new IngredienteDto(ins.get("Ácido cítrico"), null, d("150"), g))));
        productoServicio.guardarProceso(empresaId, pulpa.id(), new Proceso(List.of(new ManoObraDto(pue.get("Ayudante"), d("3"))), d("10"), d("4")));

        List<EnvaseDto> frasco = List.of(new EnvaseDto(env.get("Frasco de vidrio 454 g"), d("1")),
                new EnvaseDto(env.get("Tapa twist-off 70 mm"), d("1")), new EnvaseDto(env.get("Etiqueta autoadhesiva"), d("1")));

        var mermelada = productoServicio.crear(empresaId, new DatosGenerales("Mermelada de durazno 454 g", cat.get("Dulces y mermeladas"),
                TipoProducto.TERMINADO, "MER-DUR-01", d("210"), "frascos de 454 g", null, d("5"), "Mermelada clásica con 60 % de fruta. Cocción en paila abierta.", null));
        productoServicio.guardarIngredientes(empresaId, mermelada.id(), new Ingredientes(List.of(
                new IngredienteDto(ins.get("Durazno fresco"), null, d("60"), kg),
                new IngredienteDto(ins.get("Azúcar común tipo A"), null, d("40"), kg),
                new IngredienteDto(ins.get("Pectina cítrica"), null, d("500"), g),
                new IngredienteDto(ins.get("Ácido cítrico"), null, d("200"), g))));
        productoServicio.guardarProceso(empresaId, mermelada.id(), new Proceso(List.of(new ManoObraDto(pue.get("Operario de elaboración"), d("6"))), d("25"), d("12")));
        productoServicio.guardarPresentaciones(empresaId, mermelada.id(), new Presentaciones(d("35"), d("21"),
                List.of(new PresentacionDto(null, "Frasco 454 g", d("1"), frasco))));

        var ciruela = productoServicio.crear(empresaId, new DatosGenerales("Mermelada de ciruela 454 g", cat.get("Dulces y mermeladas"),
                TipoProducto.TERMINADO, "MER-CIR-01", d("200"), "frascos de 454 g", null, d("5"), null, null));
        productoServicio.guardarIngredientes(empresaId, ciruela.id(), new Ingredientes(List.of(
                new IngredienteDto(ins.get("Ciruela D'Agen"), null, d("55"), kg),
                new IngredienteDto(ins.get("Azúcar común tipo A"), null, d("40"), kg),
                new IngredienteDto(ins.get("Pectina cítrica"), null, d("400"), g))));
        productoServicio.guardarProceso(empresaId, ciruela.id(), new Proceso(List.of(new ManoObraDto(pue.get("Operario de elaboración"), d("6"))), d("25"), d("12")));
        productoServicio.guardarPresentaciones(empresaId, ciruela.id(), new Presentaciones(d("35"), d("21"),
                List.of(new PresentacionDto(null, "Frasco 454 g", d("1"), frasco))));

        // Usa el semielaborado; se guarda con margen 12 % para que aparezca "Bajo mínimo"
        var salsa = productoServicio.crear(empresaId, new DatosGenerales("Dulce de durazno 500 g", cat.get("Dulces y mermeladas"),
                TipoProducto.TERMINADO, "DUL-DUR-01", d("120"), "bolsas de 500 g", null, d("3"), null, null));
        productoServicio.guardarIngredientes(empresaId, salsa.id(), new Ingredientes(List.of(
                new IngredienteDto(null, pulpa.id(), d("45"), kg),
                new IngredienteDto(ins.get("Azúcar común tipo A"), null, d("30"), kg))));
        productoServicio.guardarProceso(empresaId, salsa.id(), new Proceso(List.of(
                new ManoObraDto(pue.get("Operario de elaboración"), d("4")), new ManoObraDto(pue.get("Operario de envasado"), d("2"))), d("18"), d("9")));
        productoServicio.guardarPresentaciones(empresaId, salsa.id(), new Presentaciones(d("12"), d("21"),
                List.of(new PresentacionDto(null, "Bolsa doypack 500 g", d("1"), List.of(new EnvaseDto(env.get("Bolsa doypack 500 g"), d("1")))))));

        var tomate = productoServicio.crear(empresaId, new DatosGenerales("Tomate triturado 520 g", cat.get("Conservas"),
                TipoProducto.TERMINADO, "CON-TOM-01", d("300"), "bolsas de 520 g", null, d("4"), null, null));
        productoServicio.guardarIngredientes(empresaId, tomate.id(), new Ingredientes(List.of(
                new IngredienteDto(ins.get("Tomate perita"), null, d("170"), kg),
                new IngredienteDto(ins.get("Sal fina"), null, d("1.5"), kg))));
        productoServicio.guardarProceso(empresaId, tomate.id(), new Proceso(List.of(new ManoObraDto(pue.get("Operario de elaboración"), d("5"))), d("30"), d("15")));
        productoServicio.guardarPresentaciones(empresaId, tomate.id(), new Presentaciones(d("30"), d("21"),
                List.of(new PresentacionDto(null, "Bolsa doypack 520 g", d("1"), List.of(new EnvaseDto(env.get("Bolsa doypack 500 g"), d("1")))))));
        log.info("Productos demo cargados");
    }

    /**
     * Precios vigentes de la maqueta de la historia #22: margen de la ficha, 15 % de descuento mayorista y redondeo a la
     * decena. El Dulce de durazno queda "Bajo mínimo" a propósito.
     */
    private void cargarPrecios(Long empresaId) {
        Long lucia = usuarios.findByEmailIgnoreCase("lucia@demo.com").map(Usuario::getId).orElse(null);
        Map<String, BigDecimal> margenes = Map.of("Mermelada de durazno 454 g", d("35"), "Mermelada de ciruela 454 g", d("35"),
                "Dulce de durazno 500 g", d("12"), "Tomate triturado 520 g", d("30"));
        productos.findByEmpresaIdAndEstado(empresaId, EstadoProducto.ACTIVO).stream()
                .filter(p -> margenes.containsKey(p.getNombre()))
                .forEach(p -> p.getPresentaciones().forEach(pr -> precioServicio.guardar(empresaId, lucia, p.getId(),
                        new DefinirPrecio(pr.getId(), margenes.get(p.getNombre()), d("15"), Redondeo.DECENA))));
        log.info("Precios demo cargados");
    }

    /** Margen promedio del mes anterior, para que el panel muestre la variación (historia #24, criterio 1). */
    private void cargarMargenMesAnterior(Long empresaId) {
        String anterior = java.time.YearMonth.now().minusMonths(1).toString();
        BigDecimal actual = alertas.margenPromedio(empresaId);
        if (actual != null && margenes.findByEmpresaIdAndPeriodo(empresaId, anterior).isEmpty()) {
            margenes.save(new MargenMensual(empresaId, anterior, actual.subtract(d("1.2"))));
        }
    }

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    private static GuardarInsumo insumo(String nombre, String categoria, Long unidadId, String unidadCompra, String precio,
                                        String cantidad, String merma, String proveedor, LocalDate fecha) {
        return new GuardarInsumo(nombre, categoria, unidadId, unidadCompra, new BigDecimal(precio), new BigDecimal(cantidad),
                new BigDecimal(merma), proveedor, fecha);
    }

    private static GuardarEnvase envase(String nombre, TipoEnvase tipo, String precio, String unidades, String proveedor, LocalDate fecha) {
        return new GuardarEnvase(nombre, tipo, new BigDecimal(precio), null, new BigDecimal(unidades), proveedor, fecha);
    }

    private void crear(Empresa e, String nombre, String email, Rol rol, String organismo) {
        Usuario u = new Usuario();
        u.setEmpresa(e);
        u.setNombre(nombre);
        u.setEmail(email);
        u.setRol(rol);
        u.setOrganismo(organismo);
        u.setPasswordHash(encoder.encode(PASSWORD));
        usuarios.save(u);
    }
}

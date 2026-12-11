package ar.com.costoclaro.alerta;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.comun.CorreoServicio;
import ar.com.costoclaro.comun.CorreoServicio.Boton;
import ar.com.costoclaro.comun.CorreoServicio.Correo;
import ar.com.costoclaro.usuario.Rol;
import ar.com.costoclaro.usuario.Usuario;
import ar.com.costoclaro.usuario.UsuarioRepositorio;

/**
 * Historia #26, criterio 7: todas las mañanas (después del proceso diario de las 6) cada administrador de empresa que
 * activó la opción en su perfil recibe por email las alertas nuevas de las últimas 24 horas. Si no hay, no se envía nada.
 */
@Component
public class ResumenAlertas {

    private static final Logger log = LoggerFactory.getLogger(ResumenAlertas.class);
    static final int MAXIMO_EN_EMAIL = 15;

    private final UsuarioRepositorio usuarios;
    private final AlertaRepositorio alertas;
    private final CorreoServicio correo;

    public ResumenAlertas(UsuarioRepositorio usuarios, AlertaRepositorio alertas, CorreoServicio correo) {
        this.usuarios = usuarios;
        this.alertas = alertas;
        this.correo = correo;
    }

    @Scheduled(cron = "${costoclaro.resumen-alertas.cron:0 30 7 * * *}")
    public void programado() {
        log.info("Resumen diario de alertas: {} emails", enviar(LocalDateTime.now().minusDays(1)));
    }

    /** Envía el resumen con las alertas abiertas creadas desde la fecha indicada. Devuelve cuántos emails se mandaron. */
    @Transactional(readOnly = true)
    public int enviar(LocalDateTime desde) {
        int enviados = 0;
        for (Usuario u : usuarios.findByRolAndActivoTrueAndResumenAlertasTrue(Rol.ADMIN_EMPRESA)) {
            if (u.getEmpresa() == null || !u.getEmpresa().isActiva()) continue;
            List<Alerta> nuevas = alertas.findByEmpresaIdAndFechaAfterAndEstadoNotOrderByFechaDescIdDesc(
                    u.getEmpresa().getId(), desde, EstadoAlerta.RESUELTA);
            if (nuevas.isEmpty()) continue;
            List<String> parrafos = new ArrayList<>();
            parrafos.add(nuevas.size() == 1 ? "Hay 1 alerta nueva en " + u.getEmpresa().getRazonSocial() + ":"
                    : "Hay " + nuevas.size() + " alertas nuevas en " + u.getEmpresa().getRazonSocial() + ":");
            StringBuilder lista = new StringBuilder();
            nuevas.stream().limit(MAXIMO_EN_EMAIL).forEach(a ->
                    lista.append("• ").append(a.getTipo().getDescripcion()).append(": ").append(a.getMensaje()).append("\n"));
            if (nuevas.size() > MAXIMO_EN_EMAIL) {
                lista.append("… y ").append(nuevas.size() - MAXIMO_EN_EMAIL).append(" más.");
            }
            parrafos.add(lista.toString().trim());
            correo.enviar(new Correo(u.getEmail(), "Resumen de alertas de CostoClaro (" + nuevas.size() + ")",
                    "Hola, " + u.getNombre() + ":", parrafos, new Boton("Ver las alertas", correo.enlace("/app/alertas")),
                    "Recibís este email porque activaste el resumen diario de alertas en \"Mi perfil\". Podés desactivarlo desde ahí."));
            enviados++;
        }
        return enviados;
    }
}

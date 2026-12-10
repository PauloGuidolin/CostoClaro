package ar.com.costoclaro.alerta;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import ar.com.costoclaro.empresa.Empresa;
import ar.com.costoclaro.empresa.EmpresaRepositorio;

/**
 * Proceso automático diario (historia #26, criterio 2): todos los días a las 6 revisa precios desactualizados y márgenes
 * de cada empresa y guarda el margen promedio del mes para el panel. También corre una vez al iniciar la aplicación.
 */
@Component
public class ProcesoDiario {

    private static final Logger log = LoggerFactory.getLogger(ProcesoDiario.class);

    private final EmpresaRepositorio empresas;
    private final AlertaServicio alertas;
    private final ar.com.costoclaro.asesoramiento.AsesoramientoServicio asesoramiento;

    public ProcesoDiario(EmpresaRepositorio empresas, AlertaServicio alertas,
                         ar.com.costoclaro.asesoramiento.AsesoramientoServicio asesoramiento) {
        this.empresas = empresas;
        this.alertas = alertas;
        this.asesoramiento = asesoramiento;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void alIniciar() {
        ejecutar();
    }

    @Scheduled(cron = "${costoclaro.proceso-diario.cron:0 0 6 * * *}")
    public void ejecutar() {
        asesoramiento.vencerAccesos(); // historia #28, criterio 5
        int n = 0;
        for (Empresa e : empresas.findAll()) {
            try {
                alertas.evaluarPreciosDesactualizados(e.getId());
                alertas.evaluarMargenes(e.getId(), null);
                alertas.registrarMargenMensual(e.getId());
                n++;
            } catch (RuntimeException ex) {
                // Un error en una empresa no frena el proceso de las demás
                log.error("Proceso diario: falló la empresa {}", e.getId(), ex);
            }
        }
        log.info("Proceso diario de alertas completado para {} empresas", n);
    }
}

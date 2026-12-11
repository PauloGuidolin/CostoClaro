package ar.com.costoclaro.comun;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.util.HtmlUtils;

import jakarta.annotation.PreDestroy;

/**
 * Envío de emails de CostoClaro. Si no hay un servidor SMTP configurado (SPRING_MAIL_HOST), el email no se envía y su
 * contenido se escribe en el log, así en desarrollo se pueden seguir los enlaces.
 * <p>
 * Los emails se mandan después de que se confirma la transacción (si se deshace, no se manda nada) y en segundo plano,
 * para que un servidor de correo lento no demore la respuesta al usuario.
 */
@Service
public class CorreoServicio {

    private static final Logger log = LoggerFactory.getLogger(CorreoServicio.class);

    /** Botón opcional del email (texto y enlace). */
    public record Boton(String texto, String url) {
    }

    /** Email listo para enviar: los párrafos son texto plano (se escapan al armar el HTML). */
    public record Correo(String para, String asunto, String saludo, List<String> parrafos, Boton boton, String pie) {
    }

    private final ObjectProvider<JavaMailSender> enviador;
    private final String remitente;
    private final String urlPublica;
    private final ExecutorService cola = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "envio-emails");
        t.setDaemon(true);
        return t;
    });

    public CorreoServicio(ObjectProvider<JavaMailSender> enviador,
                          @Value("${costoclaro.correo.remitente}") String remitente,
                          @Value("${costoclaro.url-publica}") String urlPublica) {
        this.enviador = enviador;
        this.remitente = remitente;
        this.urlPublica = urlPublica.endsWith("/") ? urlPublica.substring(0, urlPublica.length() - 1) : urlPublica;
    }

    /** Dirección de la aplicación web seguida de la ruta indicada (por ejemplo "/ingresar"). */
    public String enlace(String ruta) {
        return urlPublica + ruta;
    }

    public void enviar(Correo c) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cola.execute(() -> enviarAhora(c));
                }
            });
        } else {
            cola.execute(() -> enviarAhora(c));
        }
    }

    private void enviarAhora(Correo c) {
        try {
            enviarOLoguear(c);
        } catch (RuntimeException e) {
            log.error("No se pudo procesar el email a {} ({})", c.para(), c.asunto(), e);
        }
    }

    private void enviarOLoguear(Correo c) {
        JavaMailSender smtp = enviador.getIfAvailable();
        // En Docker la variable puede existir pero vacía: también cuenta como "sin servidor"
        if (smtp instanceof JavaMailSenderImpl impl && (impl.getHost() == null || impl.getHost().isBlank())) {
            smtp = null;
        }
        if (smtp == null) {
            log.info("Email NO enviado (no hay servidor SMTP configurado)\n  Para: {}\n  Asunto: {}\n  {}\n  {}",
                    c.para(), c.asunto(), String.join("\n  ", c.parrafos()),
                    c.boton() == null ? "" : c.boton().texto() + ": " + c.boton().url());
            return;
        }
        try {
            var mensaje = smtp.createMimeMessage();
            var h = new MimeMessageHelper(mensaje, false, "UTF-8");
            h.setFrom(remitente);
            h.setTo(c.para());
            h.setSubject(c.asunto());
            h.setText(textoPlano(c), html(c));
            smtp.send(mensaje);
            log.info("Email enviado a {}: {}", c.para(), c.asunto());
        } catch (Exception e) {
            // Un error de correo nunca debe romper la operación que lo originó
            log.error("No se pudo enviar el email a {} ({})", c.para(), c.asunto(), e);
        }
    }

    private static String textoPlano(Correo c) {
        StringBuilder sb = new StringBuilder(c.saludo()).append("\n\n");
        c.parrafos().forEach(p -> sb.append(p).append("\n\n"));
        if (c.boton() != null) sb.append(c.boton().texto()).append(": ").append(c.boton().url()).append("\n\n");
        if (c.pie() != null) sb.append(c.pie()).append("\n\n");
        return sb.append("CostoClaro · Costeo de productos alimenticios").toString();
    }

    private static String html(Correo c) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang=\"es\"><body style=\"margin:0;background:#eef4f1;font-family:Arial,Helvetica,sans-serif;color:#1f2a27\">")
          .append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"><tr><td align=\"center\" style=\"padding:24px 12px\">")
          .append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"max-width:560px;background:#ffffff;border-radius:12px\">")
          .append("<tr><td style=\"padding:20px 28px;border-bottom:1px solid #e3ebe7;font-size:20px;font-weight:bold;color:#0f7a5c\">CostoClaro</td></tr>")
          .append("<tr><td style=\"padding:24px 28px;font-size:15px;line-height:1.5\">")
          .append("<p style=\"margin:0 0 16px\">").append(esc(c.saludo())).append("</p>");
        for (String p : c.parrafos()) {
            sb.append("<p style=\"margin:0 0 16px\">").append(esc(p).replace("\n", "<br>")).append("</p>");
        }
        if (c.boton() != null) {
            sb.append("<p style=\"margin:24px 0\"><a href=\"").append(esc(c.boton().url()))
              .append("\" style=\"background:#0f7a5c;color:#ffffff;text-decoration:none;padding:12px 22px;border-radius:8px;font-weight:bold;display:inline-block\">")
              .append(esc(c.boton().texto())).append("</a></p>")
              .append("<p style=\"margin:0 0 16px;font-size:13px;color:#56625f\">Si el botón no funciona, copiá este enlace en el navegador:<br>")
              .append(esc(c.boton().url())).append("</p>");
        }
        if (c.pie() != null) {
            sb.append("<p style=\"margin:16px 0 0;font-size:13px;color:#56625f\">").append(esc(c.pie())).append("</p>");
        }
        sb.append("</td></tr><tr><td style=\"padding:16px 28px;border-top:1px solid #e3ebe7;font-size:12px;color:#7a8682\">")
          .append("CostoClaro · Costeo de productos alimenticios para pymes · Este es un email automático, no hace falta responderlo.")
          .append("</td></tr></table></td></tr></table></body></html>");
        return sb.toString();
    }

    private static String esc(String s) {
        return HtmlUtils.htmlEscape(s == null ? "" : s, "UTF-8");
    }

    @PreDestroy
    void cerrar() {
        cola.shutdown();
    }
}

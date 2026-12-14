package GlowLab.Backend.util;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Envío de correos de GlowLab.
 *  - Si glowlab.correo.habilitado=true y hay servidor SMTP configurado, se envían de verdad.
 *  - Si no, se "simulan": se guardan como .txt en glowlab-reportes/correos (BufferedWriter).
 * Devuelve el estado para registrarlo en la tabla correos_enviados: ENVIADO, SIMULADO o ERROR.
 */
@Component
public class CorreoUtil {

    private static final DateTimeFormatter ARCHIVO = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private final ObjectProvider<JavaMailSender> proveedorMail;
    private final ArchivoTxtUtil archivoTxt;
    private final boolean habilitado;
    private final String remitente;

    public CorreoUtil(ObjectProvider<JavaMailSender> proveedorMail, ArchivoTxtUtil archivoTxt,
                      @Value("${glowlab.correo.habilitado:false}") boolean habilitado,
                      @Value("${glowlab.correo.remitente:GlowLab <no-responder@glowlab.local>}") String remitente) {
        this.proveedorMail = proveedorMail;
        this.archivoTxt = archivoTxt;
        this.habilitado = habilitado;
        this.remitente = remitente;
    }

    /** Patrón de correo de GlowLab (también lo usan las anotaciones @Email de los DTO). */
    public static final String PATRON_CORREO = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$";

    public static boolean esCorreoValido(String email) {
        return email != null && email.trim().matches(PATRON_CORREO);
    }

    /** Envía (o simula) un correo y devuelve el estado. Nunca lanza excepción. */
    public String enviar(String destinatario, String asunto, String cuerpo) {
        if (!esCorreoValido(destinatario)) return "ERROR";
        JavaMailSender mail = habilitado ? proveedorMail.getIfAvailable() : null;
        if (mail != null) {
            try {
                SimpleMailMessage m = new SimpleMailMessage();
                m.setFrom(remitente);
                m.setTo(destinatario.trim());
                m.setSubject(asunto);
                m.setText(cuerpo);
                mail.send(m);
                return "ENVIADO";
            } catch (Exception e) {
                System.err.println("[Correo] No se pudo enviar a " + destinatario + ": " + e.getMessage());
            }
        }
        try {
            String seguro = destinatario.replaceAll("[^A-Za-z0-9@._-]", "_");
            archivoTxt.escribirArchivo("correos/" + LocalDateTime.now().format(ARCHIVO) + "_" + seguro + ".txt", List.of(
                    "Para:    " + destinatario,
                    "De:      " + remitente,
                    "Asunto:  " + asunto,
                    "Fecha:   " + LocalDateTime.now(),
                    "------------------------------------------------------------",
                    cuerpo));
            return mail == null ? "SIMULADO" : "ERROR";
        } catch (Exception e) {
            return "ERROR";
        }
    }

    /** Envía en segundo plano para no hacer esperar a la clienta. */
    public CompletableFuture<String> enviarAsync(String destinatario, String asunto, String cuerpo) {
        return CompletableFuture.supplyAsync(() -> enviar(destinatario, asunto, cuerpo));
    }
}

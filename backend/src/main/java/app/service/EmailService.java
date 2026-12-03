package app.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm");

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void enviarEmail(String destinatario, String asunto, String cuerpo) {
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo(destinatario);
        mensaje.setSubject(asunto);
        mensaje.setText(cuerpo);
        mailSender.send(mensaje);
    }

    public void enviarNotificacionVisita(String emailPublicador, 
                                        String nombrePublicador,
                                        String tituloPropiedad,
                                        String nombreSolicitante,
                                        String emailSolicitante,
                                        String telefonoSolicitante,
                                        String mensaje) {
        String asunto = "Nueva solicitud de visita - " + tituloPropiedad;

        String cuerpo = "Hola " + nombrePublicador + ",\n\n"
                + nombreSolicitante + " está interesado/a en tu propiedad \"" + tituloPropiedad + "\".\n\n"
                + "Podés contactarlo/a en:\n"
                + "Email: " + emailSolicitante + "\n"
                + "Teléfono: " + (telefonoSolicitante != null ? telefonoSolicitante : "No especificado") + "\n\n"
                + "Mensaje: " + (mensaje != null ? mensaje : "Sin mensaje") + "\n\n"
                + "Saludos,\n"
                + "Equipo Alquileres R4";

        enviarEmail(emailPublicador, asunto, cuerpo);
    }

    public void enviarNotificacionAlerta(String emailUsuario,
                                        String nombreUsuario,
                                        String tituloPropiedad,
                                        String calle,
                                        String altura,
                                        BigDecimal precio,
                                        String moneda) {
        String asunto = "Nueva propiedad que coincide con tu alerta";

        String cuerpo = "Hola " + nombreUsuario + ",\n\n"
                + "Encontramos una propiedad que coincide con tus criterios de búsqueda:\n\n"
                + "Propiedad: " + tituloPropiedad + "\n"
                + "Dirección: " + calle + " " + altura + "\n"
                + "Precio: " + moneda + " " + precio + "\n\n"
                + "Ingresá a Alquileres R4 para ver el detalle completo.\n\n"
                + "Saludos,\n"
                + "Equipo Alquileres R4";

        enviarEmail(emailUsuario, asunto, cuerpo);
    }

    /** Avisa al solicitante si el publicador aceptó o rechazó su solicitud de visita. */
    public void enviarRespuestaVisita(String emailSolicitante,
                                      String nombreSolicitante,
                                      String tituloPropiedad,
                                      String direccion,
                                      LocalDateTime fechaPropuesta,
                                      boolean aceptada) {
        String fecha = fechaPropuesta != null ? fechaPropuesta.format(FORMATO_FECHA) : "la fecha propuesta";
        String saludo = "Hola " + (nombreSolicitante != null ? nombreSolicitante : "") + ",\n\n";

        String asunto;
        String cuerpo;
        if (aceptada) {
            asunto = "Visita confirmada - " + tituloPropiedad;
            cuerpo = saludo
                    + "¡Buenas noticias! Aceptaron tu solicitud para visitar \"" + tituloPropiedad + "\".\n\n"
                    + "Dirección: " + direccion + "\n"
                    + "Fecha: " + fecha + "\n\n"
                    + "Si necesitás cambiar el horario, contactá al publicador desde la propiedad en Alquileres R4.\n\n";
        } else {
            asunto = "Solicitud de visita rechazada - " + tituloPropiedad;
            cuerpo = saludo
                    + "El publicador de \"" + tituloPropiedad + "\" no pudo aceptar tu solicitud de visita para el "
                    + fecha + ".\n\n"
                    + "Podés seguir buscando otras propiedades en Alquileres R4.\n\n";
        }
        cuerpo += "Saludos,\nEquipo Alquileres R4";

        enviarEmail(emailSolicitante, asunto, cuerpo);
    }

    /** Avisa que bajó de precio una propiedad guardada en favoritos (issue #153). Los precios van formateados. */
    public void enviarBajaPrecio(String emailUsuario,
                                 String nombreUsuario,
                                 String tituloPropiedad,
                                 String precioAnterior,
                                 String precioNuevo,
                                 String urlDetalle) {
        String asunto = "Bajó de precio - " + tituloPropiedad;

        String cuerpo = "Hola " + (nombreUsuario != null ? nombreUsuario : "") + ",\n\n"
                + "Bajó el precio de \"" + tituloPropiedad + "\", que tenés guardada en favoritos.\n\n"
                + "Antes: " + precioAnterior + "\n"
                + "Ahora: " + precioNuevo + "\n\n"
                + "Mirala acá: " + urlDetalle + "\n\n"
                + "Saludos,\n"
                + "Equipo Alquileres R4";

        enviarEmail(emailUsuario, asunto, cuerpo);
    }

    /** Enlace para confirmar el email al registrarse o al pedir el reenvío (issue #108). Vence a las 24 h. */
    public void enviarConfirmacionEmail(String email, String nombre, String enlace) {
        String asunto = "Confirmá tu email - Alquileres R4";

        String cuerpo = "Hola " + (nombre != null ? nombre : "") + ",\n\n"
                + "Para terminar de crear tu cuenta, confirmá tu email entrando a este enlace:\n\n"
                + enlace + "\n\n"
                + "El enlace vence en 24 horas. Si venció, podés pedir otro desde tu perfil.\n\n"
                + "Si no te registraste en Alquileres R4, ignorá este email.\n\n"
                + "Saludos,\n"
                + "Equipo Alquileres R4";

        enviarEmail(email, asunto, cuerpo);
    }

    /** Enlace para elegir una contraseña nueva. Vence en 1 hora. */
    public void enviarRestablecerContrasena(String email, String nombre, String enlace) {
        String asunto = "Elegí una contraseña nueva - Alquileres R4";

        String cuerpo = "Hola " + (nombre != null ? nombre : "") + ",\n\n"
                + "Pediste cambiar tu contraseña. Para elegir una nueva, entrá a este enlace:\n\n"
                + enlace + "\n\n"
                + "El enlace vence en 1 hora y sirve una sola vez.\n\n"
                + "Si no lo pediste vos, ignorá este email: tu contraseña sigue siendo la misma.\n\n"
                + "Saludos,\n"
                + "Equipo Alquileres R4";

        enviarEmail(email, asunto, cuerpo);
    }

    /** Recordatorio para dejar la reseña al día siguiente de la visita. */
    public void enviarRecordatorioResena(String email, String nombre, String tituloPropiedad, String enlace) {
        String asunto = "¿Cómo te fue en la visita? - Alquileres R4";
        String propiedad = tituloPropiedad != null && !tituloPropiedad.isBlank() ? "\"" + tituloPropiedad + "\"" : "la propiedad";

        String cuerpo = "Hola " + (nombre != null ? nombre : "") + ",\n\n"
                + "Hace poco visitaste " + propiedad + ". ¿Era como en las fotos? ¿Cómo te atendieron?\n\n"
                + "Contalo en un minuto desde Mis solicitudes:\n\n"
                + enlace + "\n\n"
                + "Tu reseña ayuda a otras personas que están buscando dónde vivir.\n\n"
                + "Saludos,\n"
                + "Equipo Alquileres R4";

        enviarEmail(email, asunto, cuerpo);
    }

    /** Aviso al publicador: quien pidió la visita la canceló. */
    public void enviarVisitaCancelada(String email, String nombre, String tituloPropiedad, String nombreSolicitante,
                                      java.time.LocalDateTime fecha) {
        String asunto = "Cancelaron una visita - Alquileres R4";
        String cuando = fecha != null
                ? fecha.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm"))
                : "la fecha acordada";

        String cuerpo = "Hola " + (nombre != null ? nombre : "") + ",\n\n"
                + (nombreSolicitante != null ? nombreSolicitante : "Quien pidió la visita")
                + " canceló la visita a \"" + (tituloPropiedad != null ? tituloPropiedad : "tu propiedad")
                + "\" del " + cuando + ".\n\n"
                + "No hace falta que hagas nada.\n\n"
                + "Saludos,\n"
                + "Equipo Alquileres R4";

        enviarEmail(email, asunto, cuerpo);
    }

    /** Mensaje nuevo en el chat (se manda solo cuando no tenía otros sin leer). */
    public void enviarNuevoMensaje(String email, String nombre, String deQuien, String tituloPropiedad,
                                   String vistaPrevia, String enlace) {
        String asunto = "Nuevo mensaje de " + (deQuien != null ? deQuien : "Alquileres R4");

        String cuerpo = "Hola " + (nombre != null ? nombre : "") + ",\n\n"
                + (deQuien != null ? deQuien : "Alguien") + " te escribió"
                + (tituloPropiedad != null ? " sobre \"" + tituloPropiedad + "\"" : "") + ":\n\n"
                + "\"" + vistaPrevia + "\"\n\n"
                + "Respondé desde acá:\n" + enlace + "\n\n"
                + "Saludos,\n"
                + "Equipo Alquileres R4";

        enviarEmail(email, asunto, cuerpo);
    }
}

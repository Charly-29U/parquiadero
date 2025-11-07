package com.parqueadero.util;

import com.parqueadero.model.Ticket;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;

import java.io.File;
import java.util.Properties;

public class EmailService {

    /**
     * Envía un ticket de entrada al correo electrónico del usuario con el código QR adjunto.
     * * @param toEmail El correo electrónico del destinatario.
     * @param ticket El objeto Ticket que contiene los datos de la entrada.
     * @param optionalQrPng El archivo de imagen PNG del código QR.
     * @return true si el correo se envió con éxito, false en caso contrario.
     */
    public static boolean sendTicketEmail(String toEmail, Ticket ticket, File optionalQrPng) {
        try {
            Properties props = new Properties();

            // --- CONFIGURACIÓN SMTP DE GMAIL (Obtenida de variables de entorno o valores por defecto) ---

            // Host de Gmail: smtp.gmail.com
            String host = System.getenv().getOrDefault("MAIL_HOST", "smtp.gmail.com");
            // Puerto de Gmail (STARTTLS): 587
            String port = System.getenv().getOrDefault("MAIL_PORT", "587");
            // Usuario: servercms0@gmail.com
            String username = System.getenv().getOrDefault("MAIL_USER", "servercms0@gmail.com");
            // Contraseña: DEBE SER la Contraseña de Aplicación de Google.
            String password = System.getenv().getOrDefault("MAIL_PASS", "");
            String from = System.getenv().getOrDefault("MAIL_FROM", username);

            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.host", host);
            props.put("mail.smtp.port", port);

            // Verificación para asegurar que las credenciales no estén vacías
            if (username.isEmpty() || password.isEmpty()) {
                System.err.println("EmailService: Error: Credenciales SMTP no configuradas. Asegúrese de definir MAIL_USER y MAIL_PASS (Contraseña de Aplicación).");
                return false;
            }

            // --- AUTENTICACIÓN Y SESIÓN ---

            Session session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(username, password);
                }
            });

            // --- CONSTRUCCIÓN DEL MENSAJE ---

            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(from));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject("Ticket de Entrada - Código: " + ticket.getCodigoTicket());

            String bodyText = "Hola,\n\n" +
                    "Tu ingreso al parqueadero fue registrado.\n" +
                    "Código de Ticket: " + ticket.getCodigoTicket() + "\n" +
                    "Placa: " + ticket.getPlaca() + "\n" +
                    "Lugar: " + ticket.getLugar() + "\n\n" +
                    "Presenta el QR/código al salir.\n" +
                    "Gracias.";

            MimeBodyPart textPart = new MimeBodyPart();
            textPart.setText(bodyText, "UTF-8");

            Multipart multipart = new MimeMultipart();
            multipart.addBodyPart(textPart);

            // Adjuntar el código QR si el archivo existe
            if (optionalQrPng != null && optionalQrPng.exists()) {
                MimeBodyPart attachment = new MimeBodyPart();
                attachment.attachFile(optionalQrPng);
                attachment.setFileName("ticket_qr.png");
                multipart.addBodyPart(attachment);
            }

            message.setContent(multipart);

            // --- ENVÍO DEL MENSAJE ---

            Transport.send(message);
            return true;
        } catch (AuthenticationFailedException afe) {
            System.err.println("EmailService: ¡Fallo de autenticación! La contraseña o el usuario son incorrectos. Asegúrate de usar una Contraseña de Aplicación de Google.");
            afe.printStackTrace();
            return false;
        } catch (MessagingException me) {
            System.err.println("EmailService: Error de envío (SMTP). Verifica la configuración de red o el firewall.");
            me.printStackTrace();
            return false;
        } catch (Exception e) {
            System.err.println("EmailService: Ocurrió un error inesperado al enviar el correo.");
            e.printStackTrace();
            return false;
        }
    }
}
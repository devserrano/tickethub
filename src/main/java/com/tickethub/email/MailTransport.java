package com.tickethub.email;

/**
 * La "puerta de salida" de los correos. Hay dos: SMTP (en tu compu, con Mailpit) y la API HTTPS de Brevo
 * (en Railway, que bloquea el SMTP saliente en sus planes gratis). Se elige con MAIL_PROVIDER.
 */
public interface MailTransport {

    /** Manda un correo HTML. Si falla lanza una excepción; quien llama decide qué hacer (EmailService solo la anota). */
    void send(String from, String to, String subject, String html) throws Exception;
}

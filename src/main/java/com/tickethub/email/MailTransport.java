package com.tickethub.email;

public interface MailTransport {

    void send(String from, String to, String subject, String html) throws Exception;
}

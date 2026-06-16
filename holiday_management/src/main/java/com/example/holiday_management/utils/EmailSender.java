package com.example.holiday_management.utils;

import javax.mail.*;
import javax.mail.internet.*;
import java.util.Properties;

public class EmailSender {

    // ВАШИ ДАННЫЕ ОТ ПОЧТЫ (лучше использовать почту Google/Yandex)
    private static final String MY_EMAIL = "arinppcelkina@gmail.com";
    private static final String MY_PASSWORD = "dpqr gtvq gobw iubk"; // Пароль приложения (не обычный пароль!)

    public static boolean sendEmail(String toEmail, String subject, String bodyText) {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com"); // Для Gmail. Если Яндекс, то smtp.yandex.ru
        props.put("mail.smtp.port", "587");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(MY_EMAIL, MY_PASSWORD);
            }
        });

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(MY_EMAIL));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject(subject);
// Превращаем обычные переносы строк в HTML-переносы и отправляем как веб-страницу
            message.setContent(bodyText.replace("\n", "<br>"), "text/html; charset=UTF-8");
            Transport.send(message);
            return true;
        } catch (MessagingException e) {
            e.printStackTrace();
            return false;
        }
    }
}
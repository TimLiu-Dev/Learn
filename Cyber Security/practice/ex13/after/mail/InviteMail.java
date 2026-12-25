package com.splitsafe.mail;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
class InviteMail {
    private final JavaMailSender sender;

    InviteMail(JavaMailSender sender) {
        this.sender = sender;
    }

    void send(String email, String invitedBy, String group, String code) throws Exception {
        String link = "https://splitsafe.test/join?code=" + URLEncoder.encode(code, StandardCharsets.UTF_8);
        String html = "<p>" + invitedBy + " invites you to the group <b>" + group + "</b>.</p>"
            + "<p><a href=\"" + link + "\">Join the group</a></p>";
        var message = sender.createMimeMessage();
        var helper = new MimeMessageHelper(message, "UTF-8");
        helper.setTo(email);
        helper.setSubject("Your invitation to SplitSafe");
        helper.setText(html, true);
        sender.send(message);
    }
}

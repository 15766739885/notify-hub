package com.junzhen.channel;

import com.junzhen.entity.NotifyMessage;
import com.junzhen.enums.ChannelType;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EmailSender implements MessageSender{
    @Value("${spring.mail.username}")
    private String fromEmail;

    private final JavaMailSender javaMailSender;

    @Override
    public ChannelType type() {
        return ChannelType.EMAIL;
    }

    @Override
    public void send(NotifyMessage message) {
        SimpleMailMessage simpleMailMessage = new SimpleMailMessage();
        simpleMailMessage.setFrom(fromEmail);
        simpleMailMessage.setTo(message.getReceiver());
        simpleMailMessage.setSubject(message.getTitle());
        simpleMailMessage.setText(message.getContent());
        javaMailSender.send(simpleMailMessage);
    }
}

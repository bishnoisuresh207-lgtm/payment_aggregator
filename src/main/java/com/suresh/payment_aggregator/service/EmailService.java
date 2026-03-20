package com.suresh.payment_aggregator.service;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {
    @Autowired
    private OtpService otpService;
    @Autowired
    private JavaMailSender mailSender;

    private String loadEmailTemplate(String filename) throws IOException{
        ClassPathResource resource=new ClassPathResource("templates/emailTemplates/"+filename);
        return new String(resource.getInputStream().readAllBytes());
    }
    public void mailsend(String to,String subject,String body){
        SimpleMailMessage msg=new SimpleMailMessage();
        msg.setFrom("techflysureshbishnoi@gmail.com");
        msg.setTo(to);
        msg.setSubject(subject);
        msg.setText(body);
        mailSender.send(msg);
    }
    public void signupOtpSend(String to) throws MessagingException, IOException{
        String otp=otpService.generateOtp(to);
        MimeMessage msg=mailSender.createMimeMessage();
        MimeMessageHelper helper=new MimeMessageHelper(msg,true,"UTF-8");
        helper.setTo(to);
        helper.setSubject("Verify your email - OTP for Payment Aggregator");
        String html=loadEmailTemplate("signupOtp.html");
        html=html.replace("{otp}", String.valueOf(otp));
        helper.setText(html,true);
        mailSender.send(msg);
    }
}

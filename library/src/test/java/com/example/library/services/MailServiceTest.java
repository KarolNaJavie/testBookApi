
package com.example.library.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MailServiceTest {

    @Mock
    private JavaMailSender sender;

    @InjectMocks
    private MailService mailService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                mailService, "from", "noreply@library.com");
    }

    @Test
    void testSendConfirmation_ResultsInEmailBeingSent() {

        String address = "jan@test.com";
        String text = "Confirm your email account";

        mailService.sendConfirmation(address, text);

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(sender, times(1)).send(captor.capture());

        SimpleMailMessage sentMessage = captor.getValue();

        assertEquals("noreply@library.com", sentMessage.getFrom());
        assertEquals(address, sentMessage.getTo()[0]);
        assertEquals("Book API", sentMessage.getSubject());
        assertEquals(text, sentMessage.getText());
    }

    @Test
    void testSendConfirmation_ResultsInEmailBeingSentOnlyOnce() {

        mailService.sendConfirmation(
                "jan@test.com",
                "Confirm your email account");

        verify(sender, times(1)).send(any(SimpleMailMessage.class));
    }
}

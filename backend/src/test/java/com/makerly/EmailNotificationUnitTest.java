package com.makerly;

import com.makerly.config.AppProperties;
import com.makerly.entity.*;
import com.makerly.repository.NotificationRepository;
import com.makerly.repository.UserRepository;
import com.makerly.service.notification.*;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmailNotificationUnitTest {

    @Test
    void whenMailDisabled_onlyInAppCreatedAndNoEmailAttempted() {
        NotificationRepository notifRepo = mock(NotificationRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        JavaMailSender mailSender = mock(JavaMailSender.class);

        User user = new User();
        ReflectionTestUtils.setField(user, "id", 42L);
        user.setEmail("buyer@makerly.in");

        when(userRepo.findById(42L)).thenReturn(Optional.of(user));
        when(notifRepo.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        AppProperties props = new AppProperties(
                null, null, null, null, null,
                new AppProperties.Mail("no-reply@makerly.in", false),
                null, null, null, null
        );
        AsyncEmailDispatcher dispatcher = new AsyncEmailDispatcher(notifRepo, userRepo, props, mailSender);
        EmailNotificationSender emailSender = new EmailNotificationSender(props, dispatcher);
        InAppNotificationSender inAppSender = new InAppNotificationSender(notifRepo);

        assertThat(emailSender.isEnabled()).isFalse();

        NotificationService service = new NotificationService(List.of(inAppSender, emailSender), notifRepo, userRepo);
        service.notifyUser(42L, "Order Placed", "Your order is confirmed.", "ORDER", 9L);

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
        verify(notifRepo, times(1)).save(argThat(n -> n.getChannel() == NotificationChannel.IN_APP));
    }

    @Test
    void whenSmtpFails_brokenMailServerDoesNotThrowOrRollback() {
        NotificationRepository notifRepo = mock(NotificationRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        JavaMailSender mailSender = mock(JavaMailSender.class);

        User user = new User();
        ReflectionTestUtils.setField(user, "id", 7L);
        user.setEmail("seller@makerly.in");

        when(userRepo.findById(7L)).thenReturn(Optional.of(user));
        when(notifRepo.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new MailSendException("Connection refused: localhost:1025"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        AppProperties props = new AppProperties(
                null, null, null, null, null,
                new AppProperties.Mail("no-reply@makerly.in", true),
                null, null, null, null
        );
        AsyncEmailDispatcher dispatcher = new AsyncEmailDispatcher(notifRepo, userRepo, props, mailSender);

        assertThatCode(() ->
                dispatcher.sendEmailSync(7L, "seller@makerly.in", "Seller Approved", "Congrats!", "SELLER_PROFILE", 3L)
        ).doesNotThrowAnyException();

        verify(notifRepo).save(argThat(n ->
                n.getChannel() == NotificationChannel.EMAIL && n.getStatus() == NotificationStatus.FAILED));
    }
}

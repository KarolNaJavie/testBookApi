
package com.example.library.scheduler;

import com.example.library.model.Notification;
import com.example.library.repository.NotificationRepository;
import com.example.library.services.MailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationScheduler {

    private static final int BATCH_SIZE = 500;

    private final NotificationRepository notificationRepository;
    private final MailService mailService;

    @Scheduled(cron = "0 30 4 * * *", zone = "Europe/Warsaw")
    public void sendDailyNotifications() {

        Long lastId = 0L;

        while (true) {

            List<Notification> notifications =
                    notificationRepository
                            .findBySentFalseAndIdGreaterThanOrderByIdAsc(
                                    lastId,
                                    PageRequest.of(0, BATCH_SIZE)
                            );

            if (notifications.isEmpty()) {
                break;
            }

            lastId = notifications.get(notifications.size() - 1).getId();

            Map<Long, List<Notification>> groupedNotifications =
                    notifications.stream()
                            .collect(Collectors.groupingBy(
                                    notification ->
                                            notification.getClient().getId()
                            ));

            groupedNotifications.forEach((clientId, clientNotifications) -> {

                try {
                    Notification firstNotification =
                            clientNotifications.get(0);

                    String email = firstNotification.getClient().getEmail();

                    String bookTitles = clientNotifications.stream()
                            .map(notification ->
                                    notification.getBook().getTitle())
                            .distinct()
                            .collect(Collectors.joining("\n- ", "- ", ""));

                    String message =
                            "Witaj! Pojawiły się nowe książki zgodne z Twoimi subskrypcjami:\n\n"
                                    + bookTitles;

                    mailService.sendConfirmation(email, message);

                    Set<Long> notificationIds =
                            clientNotifications.stream()
                                    .map(Notification::getId)
                                    .collect(Collectors.toSet());

                    notificationRepository.markAsSent(notificationIds);

                } catch (Exception ex) {
                    log.error(
                            "Failed to send notifications for client {}",
                            clientId,
                            ex
                    );
                }
            });
        }
    }
}

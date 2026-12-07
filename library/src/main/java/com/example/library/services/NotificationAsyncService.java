
package com.example.library.services;

import com.example.library.model.*;
import com.example.library.repository.NotificationRepository;
import com.example.library.repository.SubscriptionRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationAsyncService {

    private final SubscriptionRepository subscriptionRepository;
    private final NotificationRepository notificationRepository;
    private static final int BATCH_SIZE = 500;
    private final EntityManager entityManager;

    @Async("notificationExecutor")
    @Transactional
    public void createNotifications(Book book) {

        log.info("Starting notification processing for book ID: {}",
                book.getId());

        Long lastId = 0L;
        int totalCreated = 0;

        while (true) {

            List<Object[]> batch =
                    subscriptionRepository.findMatchingSubscriptionBatch(
                            book.getAuthor(),
                            book.getCategory(),
                            lastId,
                            PageRequest.of(0, BATCH_SIZE)
                    );

            if (batch.isEmpty()) {
                break;
            }

            lastId = (Long) batch.get(batch.size() - 1)[0];

            Set<Long> clientIds = batch.stream()
                    .map(row -> (Long) row[1])
                    .collect(Collectors.toSet());

            Set<Long> alreadyNotified =
                    notificationRepository.findClientIdsAlreadyNotified(book.getId());

            clientIds.removeAll(alreadyNotified);

            List<Notification> notifications = clientIds.stream()
                    .map(clientId -> Notification.builder()
                            .client(entityManager.getReference(Client.class, clientId))
                            .book(book)
                            .build())
                    .toList();

            notificationRepository.saveAll(notifications);

            totalCreated += notifications.size();
        }

        log.info("Created {} notifications for book ID: {}",
                totalCreated, book.getId());
    }
}

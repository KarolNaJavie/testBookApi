
package com.example.library.repository;

import com.example.library.model.Notification;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    @EntityGraph(attributePaths = {"client", "book"})
    List<Notification> findBySentFalseAndIdGreaterThanOrderByIdAsc(
            Long lastId,
            Pageable pageable
    );

    @Modifying
    @Transactional
    @Query("""
        UPDATE Notification n
        SET n.sent = true
        WHERE n.id IN :ids
    """)
    int markAsSent(@Param("ids") Set<Long> ids);

    @Query("""
    SELECT n.client.id
    FROM Notification n
    WHERE n.book.id = :bookId
""")
    Set<Long> findClientIdsAlreadyNotified(
            @Param("bookId") Long bookId
    );

}

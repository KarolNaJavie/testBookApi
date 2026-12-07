package com.example.library.repository;

import com.example.library.model.Client;
import com.example.library.model.Subscription;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SubscriptionRepository
        extends JpaRepository<Subscription, Long> {

    boolean existsByClientIdAndAuthor(Long clientId, String author);

    boolean existsByClientIdAndCategory(Long clientId, String category);

    void deleteByClientIdAndAuthor(Long clientId, String author);

    void deleteByClientIdAndCategory(Long clientId, String category);

    List<Subscription> findByAuthorOrCategory(String author, String category);

    @Query("""
    SELECT DISTINCT s.client FROM Subscription s
    WHERE (:author IS NOT NULL AND s.author = :author)
       OR (:category IS NOT NULL AND s.category = :category)
""")
    List<Client> findMatchingClients(
            @Param("author") String author,
            @Param("category") String category
    );
    @Query("""
    SELECT DISTINCT s.client
    FROM Subscription s
    WHERE s.id > :lastId
      AND (
          (:author IS NOT NULL AND s.author = :author)
          OR
          (:category IS NOT NULL AND s.category = :category)
      )
    ORDER BY s.id ASC
""")
    List<Client> findMatchingClientsBatch(
            @Param("author") String author,
            @Param("category") String category,
            @Param("lastId") Long lastId,
            Pageable pageable
    );

    @Query("""
    SELECT s.id AS subscriptionId, s.client.id AS clientId
    FROM Subscription s
    WHERE s.id > :lastId
      AND (
          (:author IS NOT NULL AND s.author = :author)
          OR
          (:category IS NOT NULL AND s.category = :category)
      )
    ORDER BY s.id ASC
""")
    List<Object[]> findMatchingSubscriptionBatch(
            @Param("author") String author,
            @Param("category") String category,
            @Param("lastId") Long lastId,
            Pageable pageable
    );
}

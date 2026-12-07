package com.example.library.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(indexes = {
        @Index(name = "idx_subscription_author", columnList = "author"),
        @Index(name = "idx_subscription_category", columnList = "category"),
        @Index(name = "idx_subscription_client_author", columnList = "client_id, author"),
        @Index(name = "idx_subscription_client_category", columnList = "client_id, category")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Subscription {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    private String author;

    private String category;
}

package com.example.library.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Client {

    @Id
    @GeneratedValue
    private Long id;
    private String name;
    private String surname;
    private Boolean activated;

    @Column(unique = true, nullable = false)
    private String email;
    private String password;

    @Column(unique = true)
    private String activationToken;
    private LocalDateTime activationTokenExpiresAt;
}

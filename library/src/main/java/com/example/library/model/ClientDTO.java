package com.example.library.model;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientDTO {
    @NotBlank
    private String name;
    @NotBlank
    private String surname;
    @NotBlank
    @Email(message = "Invalid email address")
    private String email;
    @NotBlank
    private String password;
}
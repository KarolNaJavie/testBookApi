package com.example.library.services;

import com.example.library.exceptions.*;
import com.example.library.model.Client;
import com.example.library.model.ClientDTO;
import com.example.library.model.Subscription;
import com.example.library.model.SubscriptionDTO;
import com.example.library.repository.ClientRepository;
import com.example.library.repository.SubscriptionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ClientServiceTest {

    @InjectMocks
    private ClientService clientService;

    @Mock
    private ClientRepository clientRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private MailService mailService;

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Captor
    private ArgumentCaptor<Client> clientArgumentCaptor;

    @Captor
    private ArgumentCaptor<Subscription> subscriptionArgumentCaptor;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testRegister_HappyPath_ResultInClientBeingRegistered() {
        ClientDTO clientDTO = ClientDTO.builder()
                .name("Jan")
                .surname("Kowalski")
                .email("jan@gmail.com")
                .password("password123")
                .build();

        when(clientRepository.findByEmail(clientDTO.getEmail()))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode(clientDTO.getPassword()))
                .thenReturn("encodedPassword");

        Client savedClient = Client.builder()
                .name(clientDTO.getName())
                .surname(clientDTO.getSurname())
                .email(clientDTO.getEmail())
                .build();

        when(clientRepository.save(any(Client.class)))
                .thenReturn(savedClient);

        // when
        ClientDTO result = clientService.register(clientDTO);

        // then
        verify(clientRepository).findByEmail(clientDTO.getEmail());
        verify(passwordEncoder).encode(clientDTO.getPassword());
        verify(clientRepository).save(clientArgumentCaptor.capture());

        assertEquals("Jan", result.getName());
        assertEquals("Kowalski", result.getSurname());
        assertEquals("jan@gmail.com", result.getEmail());

        assertEquals("encodedPassword",
                clientArgumentCaptor.getValue().getPassword());

        assertEquals(false,
                clientArgumentCaptor.getValue().getActivated());

        verify(mailService).sendConfirmation(
                eq("jan@gmail.com"),
                contains("/user/activate?token=")
        );
    }

    @Test
    void testRegister_UserAlreadyExists_ResultInUserAlreadyExistsException() {
        ClientDTO clientDTO = ClientDTO.builder()
                .name("Jan")
                .surname("Kowalski")
                .email("jan@gmail.com")
                .password("password123")
                .build();

        when(clientRepository.findByEmail(clientDTO.getEmail()))
                .thenReturn(Optional.of(Client.builder().build()));

        assertThatExceptionOfType(UserAlreadyExistsException.class)
                .isThrownBy(() -> clientService.register(clientDTO))
                .withMessage("User with this email already exists");

        verify(clientRepository).findByEmail(clientDTO.getEmail());
        verifyNoMoreInteractions(clientRepository);
        verifyNoInteractions(passwordEncoder, mailService);
    }    @Test
    void testActivateClient_InvalidToken_ResultInIllegalArgumentException() {
        String token = "invalidToken";

        when(clientRepository.findByActivationToken(token))
                .thenReturn(Optional.empty());

        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> clientService.activateClient(token))
                .withMessage("Invalid activation token");

        verify(clientRepository).findByActivationToken(token);
        verifyNoMoreInteractions(clientRepository);
    }

    @Test
    void testActivateClient_ExpiredToken_ResultInIllegalArgumentException() {
        String token = "expiredToken";

        Client client = Client.builder()
                .activationToken(token)
                .activationTokenExpiresAt(LocalDateTime.now().minusHours(1))
                .build();

        when(clientRepository.findByActivationToken(token))
                .thenReturn(Optional.of(client));

        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> clientService.activateClient(token))
                .withMessage("Activation token expired");

        verify(clientRepository).findByActivationToken(token);
        verifyNoMoreInteractions(clientRepository);
    }

    @Test
    void testActivateClient_HappyPath_ResultInClientBeingActivated() {
        String token = "validToken";

        Client client = Client.builder()
                .activationToken(token)
                .activationTokenExpiresAt(LocalDateTime.now().plusHours(1))
                .activated(false)
                .build();

        when(clientRepository.findByActivationToken(token))
                .thenReturn(Optional.of(client));

        // when
        clientService.activateClient(token);

        // then
        verify(clientRepository).findByActivationToken(token);
        verify(clientRepository).save(clientArgumentCaptor.capture());

        assertEquals(true, clientArgumentCaptor.getValue().getActivated());
        assertEquals(null, clientArgumentCaptor.getValue().getActivationToken());
        assertEquals(null, clientArgumentCaptor.getValue().getActivationTokenExpiresAt());
    }    @Test
    void testAddSubscription_UserNotAuthenticated_ResultInUserNotAuthenticatedException() {
        SecurityContextHolder.clearContext();

        SubscriptionDTO dto = SubscriptionDTO.builder()
                .author("Stephen King")
                .build();

        assertThatExceptionOfType(UserNotAuthenticatedException.class)
                .isThrownBy(() -> clientService.addSubscription(dto))
                .withMessage("User is not authenticated");

        verifyNoInteractions(clientRepository, subscriptionRepository);
    }

    @Test
    void testAddSubscription_UserNotFound_ResultInUserNotFoundException() {
        String email = "jan@gmail.com";

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        email,
                        "password",
                        Collections.emptyList()
                )
        );

        SubscriptionDTO dto = SubscriptionDTO.builder()
                .author("Stephen King")
                .build();

        when(clientRepository.findByEmail(email))
                .thenReturn(Optional.empty());

        assertThatExceptionOfType(UserNotFoundException.class)
                .isThrownBy(() -> clientService.addSubscription(dto))
                .withMessage("Authenticated user not found: " + email);

        verify(clientRepository).findByEmail(email);
        verifyNoMoreInteractions(clientRepository);
        verifyNoInteractions(subscriptionRepository);
    }

    @Test
    void testAddSubscription_UserNotActivated_ResultInUserNotActivatedException() {
        String email = "jan@gmail.com";

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        email,
                        "password",
                        Collections.emptyList()
                )
        );

        Client client = Client.builder()
                .id(1L)
                .activated(false)
                .build();

        SubscriptionDTO dto = SubscriptionDTO.builder()
                .author("Stephen King")
                .build();

        when(clientRepository.findByEmail(email))
                .thenReturn(Optional.of(client));

        assertThatExceptionOfType(UserNotActivatedException.class)
                .isThrownBy(() -> clientService.addSubscription(dto))
                .withMessage("User adress was not confirmed!");

        verify(clientRepository).findByEmail(email);
        verifyNoMoreInteractions(clientRepository);
        verifyNoInteractions(subscriptionRepository);
    }

    @Test
    void testAddSubscription_NoAuthorOrCategory_ResultInIllegalArgumentException() {
        String email = "jan@gmail.com";

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        email,
                        "password",
                        Collections.emptyList()
                )
        );

        Client client = Client.builder()
                .id(1L)
                .activated(true)
                .build();

        SubscriptionDTO dto = SubscriptionDTO.builder().build();

        when(clientRepository.findByEmail(email))
                .thenReturn(Optional.of(client));

        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> clientService.addSubscription(dto))
                .withMessage("Author or category must be provided");

        verify(clientRepository).findByEmail(email);
        verifyNoMoreInteractions(clientRepository);
        verifyNoInteractions(subscriptionRepository);
    }

    @Test
    void testAddSubscription_AuthorAlreadySubscribed_ResultInUserAlreadySubscibedException() {
        String email = "jan@gmail.com";
        String author = "Stephen King";

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        email,
                        "password",
                        Collections.emptyList()
                )
        );

        Client client = Client.builder()
                .id(1L)
                .activated(true)
                .build();

        SubscriptionDTO dto = SubscriptionDTO.builder()
                .author(author)
                .build();

        when(clientRepository.findByEmail(email))
                .thenReturn(Optional.of(client));

        when(subscriptionRepository.existsByClientIdAndAuthor(1L, author))
                .thenReturn(true);

        assertThatExceptionOfType(UserAlreadySubscibedException.class)
                .isThrownBy(() -> clientService.addSubscription(dto))
                .withMessage("Author already subscribed");

        verify(clientRepository).findByEmail(email);
        verify(subscriptionRepository).existsByClientIdAndAuthor(1L, author);
        verifyNoMoreInteractions(clientRepository, subscriptionRepository);
    }

    @Test
    void testAddSubscription_CategoryAlreadySubscribed_ResultInUserAlreadySubscibedException() {
        String email = "jan@gmail.com";
        String category = "Fantasy";

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        email,
                        "password",
                        Collections.emptyList()
                )
        );

        Client client = Client.builder()
                .id(1L)
                .activated(true)
                .build();

        SubscriptionDTO dto = SubscriptionDTO.builder()
                .category(category)
                .build();

        when(clientRepository.findByEmail(email))
                .thenReturn(Optional.of(client));

        when(subscriptionRepository.existsByClientIdAndCategory(1L, category))
                .thenReturn(true);

        assertThatExceptionOfType(UserAlreadySubscibedException.class)
                .isThrownBy(() -> clientService.addSubscription(dto))
                .withMessage("Category already subscribed");

        verify(clientRepository).findByEmail(email);
        verify(subscriptionRepository).existsByClientIdAndCategory(1L, category);
        verifyNoMoreInteractions(clientRepository, subscriptionRepository);
    }

    @Test
    void testAddSubscription_HappyPath_AuthorAndCategoryAreAdded() {
        String email = "jan@gmail.com";

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        email,
                        "password",
                        Collections.emptyList()
                )
        );

        Client client = Client.builder()
                .id(1L)
                .activated(true)
                .build();

        SubscriptionDTO dto = SubscriptionDTO.builder()
                .author(" Stephen King ")
                .category(" Fantasy ")
                .build();

        when(clientRepository.findByEmail(email))
                .thenReturn(Optional.of(client));

        when(subscriptionRepository.existsByClientIdAndAuthor(1L, "Stephen King"))
                .thenReturn(false);

        when(subscriptionRepository.existsByClientIdAndCategory(1L, "Fantasy"))
                .thenReturn(false);

        // when
        clientService.addSubscription(dto);

        // then
        verify(clientRepository).findByEmail(email);

        verify(subscriptionRepository).existsByClientIdAndAuthor(
                1L, "Stephen King"
        );

        verify(subscriptionRepository).existsByClientIdAndCategory(
                1L, "Fantasy"
        );

        verify(subscriptionRepository, times(2))
                .save(subscriptionArgumentCaptor.capture());

        assertEquals("Stephen King",
                subscriptionArgumentCaptor.getAllValues().get(0).getAuthor());

        assertEquals("Fantasy",
                subscriptionArgumentCaptor.getAllValues().get(1).getCategory());

        verifyNoMoreInteractions(clientRepository, subscriptionRepository);
    }    @Test
    void testRemoveSubscription_UserNotFound_ResultInUserNotFoundException() {
        String email = "jan@gmail.com";

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password")
        );

        SubscriptionDTO dto = SubscriptionDTO.builder()
                .author("Stephen King")
                .build();

        when(clientRepository.findByEmail(email))
                .thenReturn(Optional.empty());

        assertThatExceptionOfType(UserNotFoundException.class)
                .isThrownBy(() -> clientService.removeSubscription(dto))
                .withMessage("Client not found");

        verify(clientRepository).findByEmail(email);
        verifyNoMoreInteractions(clientRepository);
        verifyNoInteractions(subscriptionRepository);
    }

    @Test
    void testRemoveSubscription_UserNotActivated_ResultInUserNotActivatedException() {
        String email = "jan@gmail.com";

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password")
        );

        Client client = Client.builder()
                .id(1L)
                .activated(false)
                .build();

        SubscriptionDTO dto = SubscriptionDTO.builder()
                .author("Stephen King")
                .build();

        when(clientRepository.findByEmail(email))
                .thenReturn(Optional.of(client));

        assertThatExceptionOfType(UserNotActivatedException.class)
                .isThrownBy(() -> clientService.removeSubscription(dto))
                .withMessage("User adress was not confirmed!");

        verify(clientRepository).findByEmail(email);
        verifyNoMoreInteractions(clientRepository);
        verifyNoInteractions(subscriptionRepository);
    }

    @Test
    void testRemoveSubscription_NoAuthorOrCategory_ResultInIllegalArgumentException() {
        String email = "jan@gmail.com";

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password")
        );

        Client client = Client.builder()
                .id(1L)
                .activated(true)
                .build();

        SubscriptionDTO dto = SubscriptionDTO.builder().build();

        when(clientRepository.findByEmail(email))
                .thenReturn(Optional.of(client));

        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> clientService.removeSubscription(dto))
                .withMessage("Author or category must be provided");

        verify(clientRepository).findByEmail(email);
        verifyNoMoreInteractions(clientRepository);
        verifyNoInteractions(subscriptionRepository);
    }

    @Test
    void testRemoveSubscription_HappyPath_AuthorAndCategoryAreRemoved() {
        String email = "jan@gmail.com";

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password")
        );

        Client client = Client.builder()
                .id(1L)
                .activated(true)
                .build();

        SubscriptionDTO dto = SubscriptionDTO.builder()
                .author(" Stephen King ")
                .category(" Fantasy ")
                .build();

        when(clientRepository.findByEmail(email))
                .thenReturn(Optional.of(client));

        // when
        clientService.removeSubscription(dto);

        // then
        verify(clientRepository).findByEmail(email);

        verify(subscriptionRepository).deleteByClientIdAndAuthor(
                1L, "Stephen King"
        );

        verify(subscriptionRepository).deleteByClientIdAndCategory(
                1L, "Fantasy"
        );

        verifyNoMoreInteractions(clientRepository, subscriptionRepository);
    }

    @Test
    void testIsActivated_UserNotActivated_ResultInUserNotActivatedException() {
        Client client = Client.builder()
                .activated(false)
                .build();

        assertThatExceptionOfType(UserNotActivatedException.class)
                .isThrownBy(() -> clientService.isActivated(client))
                .withMessage("User adress was not confirmed!");
    }

    @Test
    void testIsActivated_HappyPath_UserIsActivated() {
        Client client = Client.builder()
                .activated(true)
                .build();

        // when
        clientService.isActivated(client);

        // then
        assertEquals(true, client.getActivated());
    }
}
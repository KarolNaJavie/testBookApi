
package com.example.library.controllers;

import com.example.library.model.Client;
import com.example.library.model.ClientDTO;
import com.example.library.model.Subscription;
import com.example.library.model.SubscriptionDTO;
import com.example.library.repository.ClientRepository;
import com.example.library.repository.SubscriptionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ClientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private SubscriptionRepository subscriptionRepository;

    @Test
    void testRegister_ResultsInClientBeingCreated() throws Exception {

        ClientDTO clientDTO = ClientDTO.builder()
                .name("Jan")
                .surname("Kowalski")
                .email("jan@test.com")
                .password("Password123!")
                .build();

        String body = objectMapper.writeValueAsString(clientDTO);

        mockMvc.perform(post("/user/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Jan")))
                .andExpect(jsonPath("$.surname", is("Kowalski")))
                .andExpect(jsonPath("$.email", is("jan@test.com")));

        Client client = clientRepository.findByEmail("jan@test.com")
                .orElseThrow();

        org.junit.jupiter.api.Assertions.assertFalse(client.getActivated());
    }

    @Test
    void testActivateClient_ResultsInClientBeingActivated() throws Exception {

        Client client = clientRepository.save(Client.builder()
                .name("Jan")
                .surname("Kowalski")
                .email("jan@test.com")
                .password("encodedPassword")
                .activated(false)
                .activationToken("test-token")
                .activationTokenExpiresAt(LocalDateTime.now().plusHours(24))
                .build());

        mockMvc.perform(get("/user/activate")
                        .param("token", "test-token"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().string("Account activated successfully!"));

        Client activated = clientRepository.findById(client.getId())
                .orElseThrow();

        org.junit.jupiter.api.Assertions.assertTrue(activated.getActivated());
        org.junit.jupiter.api.Assertions.assertNull(activated.getActivationToken());
    }

    @Test
    @WithMockUser(username = "jan@test.com")
    void testAddSubscription_ResultsInSubscriptionBeingCreated() throws Exception {

        Client client = clientRepository.save(Client.builder()
                .name("Jan")
                .surname("Kowalski")
                .email("jan@test.com")
                .password("encodedPassword")
                .activated(true)
                .build());

        SubscriptionDTO dto = SubscriptionDTO.builder()
                .author("Stephen King")
                .build();

        mockMvc.perform(post("/user/subscription")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andDo(print())
                .andExpect(status().isOk());

        org.junit.jupiter.api.Assertions.assertTrue(
                subscriptionRepository.existsByClientIdAndAuthor(
                        client.getId(), "Stephen King")
        );
    }

    @Test
    @WithMockUser(username = "jan@test.com")
    void testRemoveSubscription_ResultsInSubscriptionBeingRemoved() throws Exception {

        Client client = clientRepository.save(Client.builder()
                .name("Jan")
                .surname("Kowalski")
                .email("jan@test.com")
                .password("encodedPassword")
                .activated(true)
                .build());

        subscriptionRepository.save(Subscription.builder()
                .client(client)
                .author("Stephen King")
                .build());

        SubscriptionDTO dto = SubscriptionDTO.builder()
                .author("Stephen King")
                .build();

        mockMvc.perform(delete("/user/subscription")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andDo(print())
                .andExpect(status().isOk());

        org.junit.jupiter.api.Assertions.assertFalse(
                subscriptionRepository.existsByClientIdAndAuthor(
                        client.getId(), "Stephen King")
        );
    }
}

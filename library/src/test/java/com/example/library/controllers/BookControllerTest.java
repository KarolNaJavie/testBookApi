
package com.example.library.controllers;

import com.example.library.model.Book;
import com.example.library.model.BookDTO;
import com.example.library.repository.BookRepository;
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

import java.util.List;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookRepository bookRepository;

    @Test
    @WithMockUser(roles = "ADMIN")
    void testAddBook_ResultsInBookBeingCreated() throws Exception {

        BookDTO bookDTO = BookDTO.builder()
                .title("The Shining")
                .author("Stephen King")
                .category("Horror")
                .build();

        String requestBody = objectMapper.writeValueAsString(bookDTO);

        mockMvc.perform(post("/book/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("The Shining")))
                .andExpect(jsonPath("$.author", is("Stephen King")))
                .andExpect(jsonPath("$.category", is("Horror")));

        List<Book> books = bookRepository.findAll();

        org.junit.jupiter.api.Assertions.assertEquals(1, books.size());
        org.junit.jupiter.api.Assertions.assertEquals(
                "The Shining", books.get(0).getTitle());
    }

    @Test
    @WithMockUser(roles = "USER")
    void testAddBook_UserWithoutAdminRole_ResultInForbidden() throws Exception {

        BookDTO bookDTO = BookDTO.builder()
                .title("The Shining")
                .author("Stephen King")
                .category("Horror")
                .build();

        String requestBody = objectMapper.writeValueAsString(bookDTO);

        mockMvc.perform(post("/book/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andDo(print())
                .andExpect(status().isForbidden());

        org.junit.jupiter.api.Assertions.assertEquals(
                0, bookRepository.count());
    }

    @Test
    void testAddBook_NotAuthenticated_ResultInUnauthorized() throws Exception {

        BookDTO bookDTO = BookDTO.builder()
                .title("The Shining")
                .author("Stephen King")
                .category("Horror")
                .build();

        String requestBody = objectMapper.writeValueAsString(bookDTO);

        mockMvc.perform(post("/book/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andDo(print())
                .andExpect(status().isUnauthorized());

        org.junit.jupiter.api.Assertions.assertEquals(
                0, bookRepository.count());
    }
}

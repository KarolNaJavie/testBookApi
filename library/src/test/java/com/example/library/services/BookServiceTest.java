
package com.example.library.services;

import com.example.library.model.Book;
import com.example.library.model.BookDTO;
import com.example.library.repository.BookRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class BookServiceTest {

    @InjectMocks
    private BookService bookService;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private NotificationAsyncService notificationAsyncService;

    @Captor
    private ArgumentCaptor<Book> bookArgumentCaptor;

    @Test
    void testAddBook_HappyPath_ResultInBookBeingAdded() {
        BookDTO bookDTO = BookDTO.builder()
                .title("The Shining")
                .author("Stephen King")
                .category("Horror")
                .build();

        Book savedBook = Book.builder()
                .title("The Shining")
                .author("Stephen King")
                .category("Horror")
                .build();

        when(bookRepository.save(any(Book.class)))
                .thenReturn(savedBook);

        // when - wywolujemy metode serwisu
        BookDTO result = bookService.addBook(bookDTO);

        // then - weryfikujemy wynik i interakcje
        verify(bookRepository).save(bookArgumentCaptor.capture());

        assertEquals("The Shining",
                bookArgumentCaptor.getValue().getTitle());

        assertEquals("Stephen King",
                bookArgumentCaptor.getValue().getAuthor());

        assertEquals("Horror",
                bookArgumentCaptor.getValue().getCategory());

        assertEquals("The Shining", result.getTitle());
        assertEquals("Stephen King", result.getAuthor());
        assertEquals("Horror", result.getCategory());

        verify(notificationAsyncService).createNotifications(savedBook);

        verifyNoMoreInteractions(bookRepository, notificationAsyncService);
    }
}

package com.example.library.services;

import com.example.library.model.Book;
import com.example.library.model.BookDTO;
import com.example.library.repository.BookRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository bookRepository;
    private final NotificationAsyncService notificationAsyncService;

@Transactional
public BookDTO addBook(BookDTO bookDTO) {

    Book book = Book.builder()
            .author(bookDTO.getAuthor())
            .title(bookDTO.getTitle())
            .category(bookDTO.getCategory())
            .build();

    Book added = bookRepository.save(book);

    notificationAsyncService.createNotifications(added);

    return BookDTO.builder()
            .title(added.getTitle())
            .author(added.getAuthor())
            .category(added.getCategory())
            .build();
}
}





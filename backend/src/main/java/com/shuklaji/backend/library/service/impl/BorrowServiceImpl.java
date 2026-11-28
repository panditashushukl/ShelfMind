package com.shuklaji.backend.library.service.impl;

import com.shuklaji.backend.ai.service.AiCacheService;
import com.shuklaji.backend.auth.entity.User;
import com.shuklaji.backend.auth.repository.UserRepository;
import com.shuklaji.backend.common.mapper.EntityDateMapper;
import com.shuklaji.backend.library.dto.BorrowDTO;
import com.shuklaji.backend.library.entity.Book;
import com.shuklaji.backend.library.entity.Borrow;
import com.shuklaji.backend.library.repository.BookRepository;
import com.shuklaji.backend.library.repository.BorrowRepository;
import com.shuklaji.backend.library.service.BorrowService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Slf4j
public class BorrowServiceImpl implements BorrowService {

    private static final long MAX_BORROW_DAYS = 95L;

    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final BorrowRepository borrowRepository;
    private final AiCacheService aiCacheService;

    @Autowired
    public BorrowServiceImpl(
            UserRepository userRepository,
            BookRepository bookRepository,
            BorrowRepository borrowRepository,
            AiCacheService aiCacheService
    ) {
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
        this.borrowRepository = borrowRepository;
        this.aiCacheService = aiCacheService;
    }

    @Transactional
    @Override
    public BorrowDTO createBorrowByBookIdAndUserId(Integer bookId, String userEmail, BorrowDTO borrowDTO) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book not found with ID: " + bookId));

        boolean isAlreadyBorrowed = Boolean.FALSE.equals(book.getIsAvailable())
                || (book.getBorrows() != null && book.getBorrows().stream().anyMatch(b -> !b.getIsReturned()));

        if (isAlreadyBorrowed) {
            throw new IllegalStateException("Book is already borrowed and not yet returned.");
        }

        LocalDate start = EntityDateMapper.toLocalDate(borrowDTO.getBorrowStartDate());
        LocalDate end = EntityDateMapper.toLocalDate(borrowDTO.getBorrowEndDate());
        if (start == null || end == null) {
            throw new IllegalArgumentException("Borrow start and end dates are required.");
        }
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Borrow start date cannot be after the borrow end date.");
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_BORROW_DAYS) {
            throw new IllegalArgumentException("Borrow period cannot exceed 3 months.");
        }

        Borrow borrow = new Borrow();
        borrow.setUser(user);
        borrow.setBook(book);
        borrow.setIsReturned(false);
        borrow.setBorrowStartDate(start);
        borrow.setBorrowEndDate(end);

        Borrow savedBorrow = borrowRepository.save(borrow);

        book.setIsAvailable(false);
        bookRepository.save(book);
        aiCacheService.clear();

        log.info("Created borrow ID {} for Book ID {} by user {}", savedBorrow.getId(), bookId, userEmail);
        return convertBorrowToBorrowDTO(savedBorrow);
    }

    @Override
    public BorrowDTO getBorrowByBookId(Integer bookId) {
        Borrow borrow = borrowRepository.findByBookIdAndIsReturnedFalse(bookId)
                .or(() -> borrowRepository.findByBookId(bookId))
                .orElseThrow(() -> new EntityNotFoundException("Borrow not found with Book Id: " + bookId));
        return convertBorrowToBorrowDTO(borrow);
    }

    @Transactional
    @Override
    public BorrowDTO returnBookByBookIdAndUserEmail(Integer bookId, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + userEmail));

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book not found with ID: " + bookId));

        Borrow activeBorrow = book.getBorrows().stream()
                .filter(b -> b.getUser().getId().equals(user.getId()) && !b.getIsReturned())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No active borrow found for this book and user"));

        activeBorrow.setIsReturned(true);
        activeBorrow.setBorrowEndDate(LocalDate.now());
        book.setIsAvailable(true);

        borrowRepository.save(activeBorrow);
        bookRepository.save(book);
        aiCacheService.clear();

        log.info("Book '{}' (ID: {}) returned by user '{}'", book.getTitle(), bookId, userEmail);
        return convertBorrowToBorrowDTO(activeBorrow);
    }

    @Override
    public List<BorrowDTO> getBorrowsForUser(String userEmail) {
        return borrowRepository.findAllByUserEmailWithBook(userEmail).stream()
                .map(BorrowServiceImpl::convertBorrowToBorrowDTO)
                .toList();
    }

    private static BorrowDTO convertBorrowToBorrowDTO(Borrow borrow) {
        Book book = borrow.getBook();
        return BorrowDTO.builder()
                .id(borrow.getId())
                .bookId(book.getId())
                .bookTitle(book.getTitle())
                .bookAuthor(book.getAuthor())
                .bookGenre(book.getGenre())
                .userId(borrow.getUser().getId())
                .isReturned(borrow.getIsReturned())
                .borrowStartDate(EntityDateMapper.toDate(borrow.getBorrowStartDate()))
                .borrowEndDate(EntityDateMapper.toDate(borrow.getBorrowEndDate()))
                .build();
    }
}

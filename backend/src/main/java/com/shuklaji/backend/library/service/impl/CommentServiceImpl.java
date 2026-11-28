package com.shuklaji.backend.library.service.impl;

import com.shuklaji.backend.library.dto.CommentDTO;
import com.shuklaji.backend.library.entity.Book;
import com.shuklaji.backend.library.entity.Comment;
import com.shuklaji.backend.auth.entity.User;
import com.shuklaji.backend.library.repository.BookRepository;
import com.shuklaji.backend.library.repository.CommentRepository;
import com.shuklaji.backend.auth.repository.UserRepository;
import com.shuklaji.backend.library.service.CommentService;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;

    @Autowired
    public CommentServiceImpl(CommentRepository commentRepository, UserRepository userRepository, BookRepository bookRepository) {
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
    }

    @Override
    public List<CommentDTO> getCommentsByBookId(Integer bookId) {
        List<Comment> comments = commentRepository.findAllByBookId(bookId);

        return comments
                .stream()
                .map(this::convertCommentEntityToCommentDTO)
                .collect(Collectors.toList());
    }

    @Override
    public CommentDTO createCommentByBookIdAndUserId(Integer bookId, String userEmail, CommentDTO commentDTO) {
        log.info("Loading user by username: {}", userEmail);

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> {
                    log.error("User not found with email: {}", userEmail);
                    return new UsernameNotFoundException("User not found with email: " + userEmail);
                });

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> {
                    log.error("Book not found with ID: {}", bookId);
                    return new EntityNotFoundException("Book not found with ID: " + bookId);
                });

        Comment comment = Comment.builder()
                .book(book)
                .user(user)
                .content(commentDTO.getContent())
                .build();

        Comment savedComment = commentRepository.save(comment);
        return convertCommentEntityToCommentDTO(savedComment);
    }

    private CommentDTO convertCommentEntityToCommentDTO(Comment comment) {
        CommentDTO commentDTO = new CommentDTO();
        commentDTO.setContent(comment.getContent());
        commentDTO.setAuthorFullName(comment.getUser().getFullName());
        return commentDTO;
    }
}

package com.shuklaji.backend.library.service;

import com.shuklaji.backend.library.dto.CommentDTO;

import java.util.List;

public interface CommentService {
    List<CommentDTO> getCommentsByBookId(Integer postId);

    CommentDTO createCommentByBookIdAndUserId(Integer bookId, String userEmail, CommentDTO commentDTO);
}

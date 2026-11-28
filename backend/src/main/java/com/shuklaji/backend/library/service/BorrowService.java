package com.shuklaji.backend.library.service;

import com.shuklaji.backend.library.dto.BorrowDTO;

import java.util.List;

public interface BorrowService {
    BorrowDTO createBorrowByBookIdAndUserId(Integer bookId, String userEmail, BorrowDTO borrowDTO);

    BorrowDTO getBorrowByBookId(Integer bookId);

    BorrowDTO returnBookByBookIdAndUserEmail(Integer bookId, String userEmail);

    List<BorrowDTO> getBorrowsForUser(String userEmail);
}

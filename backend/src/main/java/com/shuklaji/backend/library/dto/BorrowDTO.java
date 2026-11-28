package com.shuklaji.backend.library.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BorrowDTO {
    private Integer id;
    private Integer bookId;
    private String bookTitle;
    private String bookAuthor;
    private String bookGenre;
    private Integer userId;

    @NotNull(message = "Borrow start date is required")
    private Date borrowStartDate;

    @NotNull(message = "Borrow end date is required")
    private Date borrowEndDate;

    private Boolean isReturned;
}

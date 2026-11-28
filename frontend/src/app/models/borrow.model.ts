export interface BorrowDTO {
  id?: number;
  bookId: number;
  bookTitle?: string;
  bookAuthor?: string;
  bookGenre?: string;
  userId: number;
  isReturned: boolean;
  borrowStartDate: Date;
  borrowEndDate: Date;
}

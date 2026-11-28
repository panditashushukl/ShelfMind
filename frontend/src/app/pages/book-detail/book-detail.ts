import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ConfirmationService, MessageService } from 'primeng/api';
import { ButtonModule } from 'primeng/button';
import { DatePickerModule } from 'primeng/datepicker';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { ToastModule } from 'primeng/toast';
import { DialogModule } from 'primeng/dialog';

import { Book } from '../../models/book.model';
import { BookService } from '../../services/book.service';
import { AuthService } from '../../services/auth.service';
import { ChatUiService } from '../../services/chat-ui.service';
import { BookmarkService } from '../../services/bookmark.service';
import { genreDot } from '../../services/book-visuals';
import { BookCover } from '../../components/book-cover/book-cover';
import { CommentForm } from '../../components/comment-form/comment-form';
import { RatingForm } from '../../components/rating-form/rating-form';

@Component({
  selector: 'app-book-detail',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DatePipe, FormsModule, RouterLink,
    ButtonModule, DatePickerModule, ConfirmDialogModule, ToastModule, DialogModule,
    BookCover, CommentForm, RatingForm
  ],
  templateUrl: './book-detail.html',
  styleUrl: './book-detail.scss'
})
export class BookDetail implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private bookService = inject(BookService);
  protected authService = inject(AuthService);
  private confirmationService = inject(ConfirmationService);
  private messageService = inject(MessageService);
  private chat = inject(ChatUiService);
  private bookmarks = inject(BookmarkService);

  book = signal<Book | null>(null);
  loading = signal(true);
  loadFailed = signal(false);
  showBorrowDialog = signal(false);
  selectedBorrowDates = signal<Date[] | null>(null);
  minDate = new Date();
  maxDate = new Date(new Date().setMonth(new Date().getMonth() + 3));

  isOwner = computed(() => {
    const currentBook = this.book();
    const currentUserId = this.authService.userDetails().userId;
    return !!currentUserId && currentBook?.userDTO?.id === currentUserId;
  });

  isAvailable = computed(() => this.book()?.isAvailable ?? false);
  hasPdf = computed(() => !!this.book()?.hasDigitalPdf || !!this.book()?.pdfUrl);
  isSaved = computed(() => {
    const id = this.book()?.id;
    return !!id && this.bookmarks.bookmarkedIds().has(id);
  });

  downloadUrl = computed(() => {
    const b = this.book();
    if (!b) return '';
    return b.pdfUrl && !b.pdfUrl.startsWith('/api/')
      ? b.pdfUrl
      : this.bookService.getPdfUrl(b.id, true);
  });

  hasBorrow = computed(() => {
    const currentBook = this.book();
    return !!(currentBook?.borrow && !currentBook.borrow.isReturned);
  });

  protected isBorrower = computed(() => {
    const currentBook = this.book();
    const currentUserId = this.authService.userDetails().userId;
    return !!(currentBook?.borrow
      && !currentBook.borrow.isReturned
      && currentBook.borrow.userId === currentUserId);
  });

  protected stars = computed(() => {
    const rounded = Math.round(this.book()?.averageRating ?? 0);
    return [1, 2, 3, 4, 5].map(n => n <= rounded);
  });
  protected dot = computed(() => genreDot(this.book()?.genre));

  ngOnInit(): void {
    const bookId = this.route.snapshot.params['id'];
    if (bookId) {
      this.loadBookDetails(+bookId);
    }
  }

  toggleBookmark(): void {
    const b = this.book();
    if (!b) return;
    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }
    const wasSaved = this.isSaved();
    const onDone = () => {
      this.messageService.add({
        severity: 'success',
        summary: wasSaved ? 'Removed from My Shelf' : 'Saved to My Shelf',
        detail: b.title,
        life: 2500
      });
    };
    const onErr = () => {
      this.messageService.add({ severity: 'error', summary: 'Error', detail: 'Could not update bookmark' });
    };
    if (wasSaved) {
      this.bookmarks.removeBookmark(b.id).subscribe({ next: onDone, error: onErr });
    } else {
      this.bookmarks.addBookmark(b.id).subscribe({ next: onDone, error: onErr });
    }
  }

  openBorrowDialog(): void {
    if (!this.authService.isLoggedIn()) {
      this.messageService.add({
        severity: 'warn',
        summary: 'Login Required',
        detail: 'Please sign in to borrow physical copies'
      });
      this.router.navigate(['/login']);
      return;
    }
    this.showBorrowDialog.set(true);
  }

  confirmBorrow(): void {
    const dates = this.selectedBorrowDates();
    const currentBook = this.book();

    if (!dates || dates.length !== 2 || !currentBook) {
      this.messageService.add({
        severity: 'warn',
        summary: 'Invalid Dates',
        detail: 'Please select a valid borrow range'
      });
      return;
    }

    this.bookService.borrowBook(currentBook.id, dates[0], dates[1]).subscribe({
      next: () => {
        this.messageService.add({
          severity: 'success',
          summary: 'Borrowed',
          detail: 'Loan confirmed successfully.'
        });
        this.showBorrowDialog.set(false);
        this.loadBookDetails(currentBook.id);
      },
      error: (error) => {
        console.error('Error borrowing book:', error);
        this.messageService.add({
          severity: 'error',
          summary: 'Error',
          detail: error.error?.detail || 'Failed to borrow book'
        });
      }
    });
  }

  loadBookDetails(bookId: number): void {
    this.loading.set(true);
    this.loadFailed.set(false);

    this.bookService.getBookById(bookId).subscribe({
      next: (book) => {
        this.book.set(book);
        this.loading.set(false);
      },
      error: (error) => {
        console.error('Error loading book:', error);
        this.loadFailed.set(true);
        this.loading.set(false);
      }
    });
  }

  confirmDelete(): void {
    this.confirmationService.confirm({
      message: 'Remove this edition and its stored PDF from ShelfMind? This cannot be undone.',
      header: 'Delete edition?',
      icon: 'pi pi-trash',
      acceptLabel: 'Delete',
      rejectLabel: 'Keep it',
      acceptButtonProps: { severity: 'danger' },
      rejectButtonProps: { severity: 'secondary', outlined: true },
      accept: () => this.deleteBook()
    });
  }

  deleteBook(): void {
    const currentBook = this.book();
    if (!currentBook?.id) return;

    this.bookService.deleteBook(currentBook.id).subscribe({
      next: () => {
        this.messageService.add({
          severity: 'success',
          summary: 'Deleted',
          detail: 'Edition removed from ShelfMind'
        });
        setTimeout(() => this.router.navigate(['/books']), 1200);
      },
      error: (error) => {
        console.error('Error deleting book:', error);
        this.messageService.add({
          severity: 'error',
          summary: 'Error',
          detail: error.error?.detail || 'Failed to delete book'
        });
      }
    });
  }

  askAssistant(): void {
    const b = this.book();
    if (b) this.chat.open(`Tell me about "${b.title}" by ${b.author}`);
  }

  protected initials(name: string | undefined): string {
    return (name ?? '?').split(/\s+/).filter(Boolean).slice(0, 2).map(p => p[0]).join('').toUpperCase();
  }

  protected reloadBook(): void {
    const currentBookId = this.book()?.id;
    if (currentBookId) {
      this.loadBookDetails(currentBookId);
    }
  }

  protected confirmReturn(): void {
    this.confirmationService.confirm({
      message: 'Confirm returning this copy to the library?',
      header: 'Return edition?',
      icon: 'pi pi-undo',
      acceptLabel: 'Return',
      rejectLabel: 'Cancel',
      rejectButtonProps: { severity: 'secondary', outlined: true },
      accept: () => this.returnBook()
    });
  }

  private returnBook(): void {
    const currentBook = this.book();
    if (!currentBook?.id) return;

    this.bookService.returnBook(currentBook.id).subscribe({
      next: () => {
        this.messageService.add({
          severity: 'success',
          summary: 'Returned',
          detail: 'Copy returned and available again.'
        });
        this.loadBookDetails(currentBook.id);
      },
      error: (error) => {
        console.error('Error returning book:', error);
        this.messageService.add({
          severity: 'error',
          summary: 'Error',
          detail: 'Failed to return book'
        });
      }
    });
  }
}

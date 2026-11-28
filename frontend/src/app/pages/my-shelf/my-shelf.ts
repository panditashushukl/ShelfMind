import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { ToastModule } from 'primeng/toast';
import { MessageService } from 'primeng/api';

import { Book } from '../../models/book.model';
import { BorrowDTO } from '../../models/borrow.model';
import { AuthService } from '../../services/auth.service';
import { BookService } from '../../services/book.service';
import { BookmarkService } from '../../services/bookmark.service';
import { BookCard } from '../../components/book-card/book-card';

@Component({
  selector: 'app-my-shelf',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, RouterLink, ButtonModule, ToastModule, BookCard],
  templateUrl: './my-shelf.html',
  styleUrl: './my-shelf.scss'
})
export class MyShelf implements OnInit {
  protected auth = inject(AuthService);
  private bookService = inject(BookService);
  private bookmarks = inject(BookmarkService);
  private messageService = inject(MessageService);

  protected savedBooks = signal<Book[]>([]);
  protected borrows = signal<BorrowDTO[]>([]);
  protected contributed = signal<Book[]>([]);
  protected loading = signal(true);

  protected activeBorrows = computed(() => this.borrows().filter(b => !b.isReturned));
  protected pastBorrows = computed(() => this.borrows().filter(b => b.isReturned));

  ngOnInit(): void {
    if (!this.auth.isLoggedIn()) {
      this.loading.set(false);
      return;
    }
    this.refreshShelf();
  }

  protected refreshShelf(): void {
    this.loading.set(true);
    this.bookmarks.loadBookmarks().subscribe({
      next: books => this.savedBooks.set(books),
      error: () => {}
    });
    this.bookService.getMyBorrows().subscribe({
      next: list => {
        this.borrows.set(list);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
    this.bookService.getMyBooks().subscribe({
      next: mine => this.contributed.set(mine),
      error: () => {}
    });
  }

  protected returnBook(bookId: number): void {
    this.bookService.returnBook(bookId).subscribe({
      next: () => {
        this.messageService.add({ severity: 'success', summary: 'Returned', detail: 'Book returned to the catalog.' });
        this.refreshShelf();
      },
      error: () => {
        this.messageService.add({ severity: 'error', summary: 'Error', detail: 'Could not return book.' });
      }
    });
  }
}

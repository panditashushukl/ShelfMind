import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Book } from '../../models/book.model';
import { BookCover } from '../book-cover/book-cover';
import { ChatUiService } from '../../services/chat-ui.service';
import { AuthService } from '../../services/auth.service';
import { BookmarkService } from '../../services/bookmark.service';
import { genreDot } from '../../services/book-visuals';

@Component({
  selector: 'app-book-card',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, BookCover],
  templateUrl: './book-card.html',
  styleUrl: './book-card.scss'
})
export class BookCard {
  private chat = inject(ChatUiService);
  private auth = inject(AuthService);
  private bookmarks = inject(BookmarkService);
  private router = inject(Router);

  book = input.required<Book>();
  index = input(0);

  protected dot = computed(() => genreDot(this.book().genre));
  protected rating = computed(() => this.book().averageRating || 0);
  protected isSaved = computed(() => this.bookmarks.bookmarkedIds().has(this.book().id));
  protected hasPdf = computed(() => !!this.book().hasDigitalPdf || !!this.book().pdfUrl);

  protected askAbout(): void {
    this.chat.open(`Tell me about "${this.book().title}" by ${this.book().author}`);
  }

  protected toggleSave(): void {
    if (!this.auth.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }
    const id = this.book().id;
    if (this.isSaved()) {
      this.bookmarks.removeBookmark(id).subscribe({ error: () => {} });
    } else {
      this.bookmarks.addBookmark(id).subscribe({ error: () => {} });
    }
  }
}

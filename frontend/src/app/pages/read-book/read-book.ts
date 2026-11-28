import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ButtonModule } from 'primeng/button';

import { Book } from '../../models/book.model';
import { BookService } from '../../services/book.service';
import { ChatUiService } from '../../services/chat-ui.service';

@Component({
  selector: 'app-read-book',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink, ButtonModule],
  templateUrl: './read-book.html',
  styleUrl: './read-book.scss'
})
export class ReadBook implements OnInit {
  private route = inject(ActivatedRoute);
  private bookService = inject(BookService);
  private sanitizer = inject(DomSanitizer);
  private chat = inject(ChatUiService);

  protected book = signal<Book | null>(null);
  protected loading = signal(true);
  protected loadFailed = signal(false);
  protected darkSurface = signal(false);

  protected isInternalPdf = computed(() => {
    const b = this.book();
    return !!b && (!b.pdfUrl || b.pdfUrl.startsWith('/api/'));
  });

  protected safePdfUrl = computed<SafeResourceUrl | null>(() => {
    const b = this.book();
    if (!b) return null;
    const url = b.pdfUrl && !b.pdfUrl.startsWith('/api/')
      ? b.pdfUrl
      : this.bookService.getPdfUrl(b.id, false);
    return this.sanitizer.bypassSecurityTrustResourceUrl(`${url}#toolbar=1&navpanes=0`);
  });

  protected downloadUrl = computed(() => {
    const b = this.book();
    if (!b) return '';
    return b.pdfUrl && !b.pdfUrl.startsWith('/api/')
      ? b.pdfUrl
      : this.bookService.getPdfUrl(b.id, true);
  });

  ngOnInit(): void {
    const id = Number(this.route.snapshot.params['id']);
    if (!id) {
      this.loading.set(false);
      this.loadFailed.set(true);
      return;
    }
    this.bookService.getBookById(id).subscribe({
      next: b => {
        this.book.set(b);
        this.loading.set(false);
      },
      error: () => {
        this.loadFailed.set(true);
        this.loading.set(false);
      }
    });
  }

  protected toggleSurface(): void {
    this.darkSurface.update(v => !v);
  }

  protected askAbout(): void {
    const b = this.book();
    if (b) {
      this.chat.open(`Summarize the main themes of "${b.title}" by ${b.author}`);
    }
  }
}

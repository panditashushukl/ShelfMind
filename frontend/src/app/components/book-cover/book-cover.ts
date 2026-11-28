import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { Book } from '../../models/book.model';
import { ThemeService } from '../../services/theme.service';
import { coverStyle } from '../../services/book-visuals';

/** Architectural editorial book jacket with geometric SVG artwork and open-access edition seal. */
@Component({
  selector: 'app-book-cover',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div
      class="jacket"
      [class.jacket--lg]="size() === 'lg'"
      [class.jacket--sm]="size() === 'sm'"
      [style.background]="book().image ? null : style().background"
      [attr.role]="decorative() ? null : 'img'"
      [attr.aria-label]="decorative() ? null : 'Cover of ' + book().title"
      [attr.aria-hidden]="decorative() ? 'true' : null">
      @if (book().image) {
        <img [src]="book().image" alt="" loading="lazy" />
      } @else {
        <svg class="jacket__art" viewBox="0 0 180 260" preserveAspectRatio="none" aria-hidden="true">
          @switch (style().motif) {
            @case (0) {
              <circle cx="136" cy="54" r="56" [attr.fill]="style().accent" fill-opacity="0.14" />
              <circle cx="136" cy="54" r="34" stroke="white" stroke-opacity="0.18" stroke-width="1.2" fill="none" />
              <line x1="22" y1="210" x2="158" y2="210" stroke="white" stroke-opacity="0.22" stroke-width="1" />
            }
            @case (1) {
              <polygon points="180,0 90,115 180,175" [attr.fill]="style().accent" fill-opacity="0.14" />
              <rect x="24" y="182" width="132" height="1.5" fill="white" fill-opacity="0.24" />
            }
            @case (2) {
              <rect x="26" y="28" width="128" height="204" rx="4" stroke="white" stroke-opacity="0.16" stroke-width="1.2" fill="none" />
              <circle cx="90" cy="196" r="22" [attr.fill]="style().accent" fill-opacity="0.18" />
            }
            @case (3) {
              <path d="M0 190 Q90 120 180 180 L180 260 L0 260 Z" [attr.fill]="style().accent" fill-opacity="0.12" />
              <line x1="24" y1="54" x2="110" y2="54" stroke="white" stroke-opacity="0.24" stroke-width="2" />
            }
            @default {
              <circle cx="38" cy="212" r="46" [attr.fill]="style().accent" fill-opacity="0.14" />
              <line x1="24" y1="42" x2="156" y2="42" stroke="white" stroke-opacity="0.2" stroke-width="1" />
              <line x1="24" y1="48" x2="108" y2="48" stroke="white" stroke-opacity="0.14" stroke-width="1" />
            }
          }
        </svg>
        <div class="jacket__top">
          <span class="jacket__genre">{{ book().genre || 'Archive' }}</span>
          <span class="jacket__year mono">{{ style().editionCode }}</span>
        </div>
        <div class="jacket__center">
          <span class="jacket__title">{{ book().title }}</span>
          @if (book().author && size() !== 'sm') {
            <span class="jacket__author">{{ book().author }}</span>
          }
        </div>
        <div class="jacket__foot">
          @if (size() !== 'sm') {
            <span class="jacket__seal">{{ book().licenseType || 'Open Access' }}</span>
          }
        </div>
      }
    </div>
  `,
  styleUrl: './book-cover.scss'
})
export class BookCover {
  private theme = inject(ThemeService);

  book = input.required<Pick<Book, 'title' | 'genre' | 'image'> & Partial<Pick<Book, 'author' | 'licenseType' | 'publicationYear'>>>();
  size = input<'sm' | 'md' | 'lg'>('md');
  decorative = input(true);

  protected style = computed(() => coverStyle(this.book(), this.theme.isDark()));
}

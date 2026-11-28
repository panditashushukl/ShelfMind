import { ChangeDetectionStrategy, Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { expand, reduce, EMPTY } from 'rxjs';

import { ButtonModule } from 'primeng/button';
import { PaginatorModule, PaginatorState } from 'primeng/paginator';
import { SelectModule } from 'primeng/select';
import { TableModule } from 'primeng/table';

import { Book } from '../../models/book.model';
import { LibraryStats } from '../../models/library-stats.model';
import { BookService } from '../../services/book.service';
import { AiSearchService } from '../../services/ai-search.service';
import { ChatUiService } from '../../services/chat-ui.service';
import { genreDot } from '../../services/book-visuals';
import { BookCard } from '../../components/book-card/book-card';
import { BookCover } from '../../components/book-cover/book-cover';

type SortKey = 'featured' | 'rating' | 'downloads' | 'recent' | 'title' | 'author';
type LicenseFilter = 'all' | 'public-domain' | 'creative-commons';
type ViewMode = 'grid' | 'table';

const VIEW_KEY = 'shelfmind_view';
const PAGE_SIZE_FETCH = 100;

@Component({
  selector: 'app-books-component',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, RouterLink, ButtonModule, PaginatorModule, SelectModule, TableModule, BookCard, BookCover],
  templateUrl: './books.html',
  styleUrl: './books.scss'
})
export class Books implements OnInit {
  private bookService = inject(BookService);
  private aiSearch = inject(AiSearchService);
  private chat = inject(ChatUiService);
  private destroyRef = inject(DestroyRef);

  protected catalog = signal<Book[]>([]);
  protected stats = signal<LibraryStats | null>(null);
  protected loading = signal(true);
  protected loadFailed = signal(false);

  protected query = signal('');
  protected genre = signal<string | null>(null);
  protected licenseFilter = signal<LicenseFilter>('all');
  protected availableOnly = signal(false);
  protected sort = signal<SortKey>('featured');
  protected view = signal<ViewMode>(this.readView());
  protected first = signal(0);
  protected rows = signal(12);

  protected readonly sortOptions: { label: string; value: SortKey }[] = [
    { label: 'Featured first', value: 'featured' },
    { label: 'Top rated', value: 'rating' },
    { label: 'Most downloaded', value: 'downloads' },
    { label: 'Newest added', value: 'recent' },
    { label: 'Title A–Z', value: 'title' },
    { label: 'Author A–Z', value: 'author' }
  ];

  protected spotlight = computed(() => {
    const list = this.catalog();
    return list.find(b => b.featured) ?? list[0] ?? null;
  });

  protected pdfCount = computed(() =>
    this.stats()?.digitalPdfBooks ?? this.catalog().filter(b => b.hasDigitalPdf || b.pdfUrl).length);

  protected availableCount = computed(() =>
    this.stats()?.availableBooks ?? this.catalog().filter(b => b.isAvailable).length);

  protected totalDownloads = computed(() =>
    this.stats()?.totalDownloads ?? this.catalog().reduce((sum, b) => sum + (b.downloadCount || 0), 0));

  protected genres = computed(() => {
    const counts = new Map<string, number>();
    for (const b of this.catalog()) {
      const g = b.genre?.trim();
      if (g) counts.set(g, (counts.get(g) ?? 0) + 1);
    }
    return [...counts.entries()].sort((a, b) => a[0].localeCompare(b[0])).map(([name, count]) => ({ name, count }));
  });

  protected filtered = computed(() => {
    const q = this.query().trim().toLowerCase();
    const g = this.genre();
    const lic = this.licenseFilter();
    const onlyAvail = this.availableOnly();

    const list = this.catalog().filter(b => {
      if (g && b.genre !== g) return false;
      if (onlyAvail && !b.isAvailable) return false;
      if (lic === 'public-domain' && (b.licenseType ?? '').toLowerCase() !== 'public domain') return false;
      if (lic === 'creative-commons') {
        const l = (b.licenseType ?? '').toLowerCase();
        if (!l.startsWith('cc') && !l.includes('open')) return false;
      }
      if (q) {
        const haystack = `${b.title} ${b.subtitle ?? ''} ${b.author} ${b.genre ?? ''} ${b.licenseType ?? ''}`.toLowerCase();
        if (!haystack.includes(q)) return false;
      }
      return true;
    });

    const by: Record<SortKey, (a: Book, b: Book) => number> = {
      featured: (a, b) => Number(!!b.featured) - Number(!!a.featured) || (b.averageRating || 0) - (a.averageRating || 0),
      rating: (a, b) => (b.averageRating || 0) - (a.averageRating || 0),
      downloads: (a, b) => (b.downloadCount || 0) - (a.downloadCount || 0),
      recent: (a, b) => new Date(b.createdDate ?? 0).getTime() - new Date(a.createdDate ?? 0).getTime(),
      title: (a, b) => a.title.localeCompare(b.title),
      author: (a, b) => a.author.localeCompare(b.author)
    };
    return [...list].sort(by[this.sort()]);
  });

  protected pageItems = computed(() => this.filtered().slice(this.first(), this.first() + this.rows()));
  protected hasFilters = computed(() => !!this.query().trim() || !!this.genre() || this.licenseFilter() !== 'all' || this.availableOnly());

  // ---- Semantic AI Discovery ----
  protected askQuery = signal('');
  protected askLoading = signal(false);
  protected askError = signal(false);
  protected askedFor = signal<string | null>(null);
  protected askResults = signal<Book[]>([]);
  protected readonly examples = [
    'Distributed version control and Git branching workflows',
    'Moral responsibility of scientific creation',
    'Relativity, spacetime curvature, and thought experiments'
  ];

  ngOnInit(): void {
    this.loadCatalog();
    this.bookService.getStats().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: s => this.stats.set(s),
      error: () => {}
    });
  }

  protected loadCatalog(): void {
    this.loading.set(true);
    this.loadFailed.set(false);
    this.bookService.getAllBooks(0, PAGE_SIZE_FETCH, 'createdDate', -1).pipe(
      expand(res => (res.last ? EMPTY : this.bookService.getAllBooks(res.pageNumber + 1, PAGE_SIZE_FETCH, 'createdDate', -1))),
      reduce((all, res) => all.concat(res.content), [] as Book[]),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: books => {
        this.catalog.set(books);
        this.loading.set(false);
      },
      error: err => {
        console.error('Error loading books:', err);
        this.loadFailed.set(true);
        this.loading.set(false);
      }
    });
  }

  protected setQuery(value: string): void {
    this.query.set(value);
    this.first.set(0);
  }

  protected setGenre(name: string | null): void {
    this.genre.set(this.genre() === name ? null : name);
    this.first.set(0);
  }

  protected setLicense(filter: LicenseFilter): void {
    this.licenseFilter.set(filter);
    this.first.set(0);
  }

  protected toggleAvailableOnly(): void {
    this.availableOnly.update(v => !v);
    this.first.set(0);
  }

  protected setSort(value: SortKey): void {
    this.sort.set(value);
    this.first.set(0);
  }

  protected clearFilters(): void {
    this.query.set('');
    this.genre.set(null);
    this.licenseFilter.set('all');
    this.availableOnly.set(false);
    this.first.set(0);
  }

  protected setView(mode: ViewMode): void {
    this.view.set(mode);
    try { localStorage.setItem(VIEW_KEY, mode); } catch {}
  }

  protected onPage(event: PaginatorState): void {
    this.first.set(event.first ?? 0);
    this.rows.set(event.rows ?? this.rows());
    document.getElementById('catalogue')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  protected ask(question = this.askQuery()): void {
    const q = question.trim();
    if (!q || this.askLoading()) return;
    this.askQuery.set(q);
    this.askLoading.set(true);
    this.askError.set(false);
    this.askedFor.set(q);
    this.aiSearch.search(q).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: results => {
        this.askResults.set(results ?? []);
        this.askLoading.set(false);
      },
      error: err => {
        console.error('Semantic search failed:', err);
        this.askResults.set([]);
        this.askError.set(true);
        this.askLoading.set(false);
      }
    });
  }

  protected closeAsk(): void {
    this.askedFor.set(null);
    this.askResults.set([]);
    this.askError.set(false);
  }

  protected askAssistant(): void {
    this.chat.open(this.askedFor() ?? this.askQuery());
  }

  protected dot(genre?: string | null): string {
    return genreDot(genre);
  }

  protected skeletons = Array.from({ length: 8 }, (_, i) => i);

  private readView(): ViewMode {
    try { return localStorage.getItem(VIEW_KEY) === 'table' ? 'table' : 'grid'; } catch { return 'grid'; }
  }
}

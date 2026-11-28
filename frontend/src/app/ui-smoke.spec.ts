import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { ThemeService } from './services/theme.service';
import { BookmarkService } from './services/bookmark.service';
import { BookCover } from './components/book-cover/book-cover';
import { BookCard } from './components/book-card/book-card';
import { NavbarComponent } from './components/navbar-component/navbar-component';
import { Books } from './pages/books/books';
import { Book } from './models/book.model';

const book = (over: Partial<Book> = {}): Book => ({
  id: 1,
  title: 'Frankenstein',
  author: 'Mary Shelley',
  isbn: 'PG-00084',
  genre: 'Classic Fiction',
  licenseType: 'Public Domain',
  publicationYear: 1818,
  pageCount: 280,
  hasDigitalPdf: true,
  pdfUrl: '/api/v1/books/1/pdf',
  isAvailable: true,
  averageRating: 4.8,
  ...over
});

describe('ThemeService', () => {
  beforeEach(() => {
    localStorage.clear();
    document.documentElement.classList.remove('my-app-dark');
  });

  it('defaults to light archival reading mode and toggles cleanly', () => {
    const theme = TestBed.inject(ThemeService);
    expect(theme.isDark()).toBe(false);
    expect(document.documentElement.classList.contains('my-app-dark')).toBe(false);

    theme.toggle();
    expect(theme.isDark()).toBe(true);
    expect(localStorage.getItem('theme')).toBe('dark');
    expect(document.documentElement.classList.contains('my-app-dark')).toBe(true);

    theme.toggle();
    expect(localStorage.getItem('theme')).toBe('light');
  });

  it('restores a stored dark preference', () => {
    localStorage.setItem('theme', 'dark');
    expect(TestBed.inject(ThemeService).isDark()).toBe(true);
  });
});

describe('BookCover / BookCard', () => {
  beforeEach(() => TestBed.configureTestingModule({
    providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
  }));

  it('renders editorial book jacket with title, author and license seal', () => {
    const f = TestBed.createComponent(BookCover);
    f.componentRef.setInput('book', book());
    f.detectChanges();
    const text = f.nativeElement.textContent;
    expect(text).toContain('Frankenstein');
    expect(text).toContain('Public Domain');
  });

  it('renders royalty-free card with Read PDF link, license, and availability badge', () => {
    const f = TestBed.createComponent(BookCard);
    f.componentRef.setInput('book', book());
    f.detectChanges();
    const el: HTMLElement = f.nativeElement;
    expect(el.querySelector('a.ed-card__link')?.getAttribute('href')).toBe('/books/1');
    expect(el.querySelector('a.btn-read')?.getAttribute('href')).toBe('/books/1/read');
    expect(el.textContent).toContain('FREE PDF');
    expect(el.textContent).toContain('Public Domain');
    expect(el.textContent).toContain('Available');
  });

  it('shows Borrowed badge for checked-out copies', () => {
    const f = TestBed.createComponent(BookCard);
    f.componentRef.setInput('book', book({ isAvailable: false }));
    f.detectChanges();
    expect(f.nativeElement.textContent).toContain('Borrowed');
  });
});

describe('Navbar theme toggle', () => {
  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      imports: [NavbarComponent],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
    });
  });

  it('renders ShelfMind branding and flips theme aria-pressed when clicked', () => {
    const f = TestBed.createComponent(NavbarComponent);
    f.detectChanges();
    expect(f.nativeElement.textContent).toContain('ShelfMind');
    const btn: HTMLButtonElement = f.nativeElement.querySelector('button[aria-pressed]');
    expect(btn.getAttribute('aria-pressed')).toBe('false');
    btn.click();
    f.detectChanges();
    expect(btn.getAttribute('aria-pressed')).toBe('true');
    expect(TestBed.inject(ThemeService).isDark()).toBe(true);
  });
});

describe('Books page', () => {
  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      imports: [Books],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
    });
  });

  it('shows skeletons, then loads royalty-free catalog and stats', () => {
    const http = TestBed.inject(HttpTestingController);
    const f = TestBed.createComponent(Books);
    f.detectChanges();
    expect(f.nativeElement.querySelector('.skeleton')).toBeTruthy();

    http.expectOne(r => r.url.endsWith('/books/stats')).flush({
      totalBooks: 2, availableBooks: 2, digitalPdfBooks: 2, totalDownloads: 10, publicDomainBooks: 1, creativeCommonsBooks: 1
    });
    http.expectOne(r => r.url.endsWith('/books')).flush({
      content: [book(), book({ id: 2, title: 'Pro Git', licenseType: 'CC BY-NC-SA 3.0' })],
      totalPages: 1, totalElements: 2, pageNumber: 0, pageSize: 100, last: true, first: true
    });
    f.detectChanges();

    expect(f.nativeElement.querySelectorAll('app-book-card').length).toBe(2);
    expect(f.nativeElement.textContent).toContain('Pro Git');
  });

  it('shows an error state with retry when loading fails', () => {
    const http = TestBed.inject(HttpTestingController);
    const f = TestBed.createComponent(Books);
    f.detectChanges();
    http.expectOne(r => r.url.endsWith('/books/stats')).flush({}, { status: 500, statusText: 'err' });
    http.expectOne(r => r.url.endsWith('/books')).flush('x', { status: 500, statusText: 'err' });
    f.detectChanges();
    expect(f.nativeElement.querySelector('.state')).toBeTruthy();
  });
});

describe('BookmarkService', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
  });

  it('tracks bookmarked ids reactively on add and remove', () => {
    const http = TestBed.inject(HttpTestingController);
    const svc = TestBed.inject(BookmarkService);

    svc.addBookmark(7).subscribe();
    http.expectOne('/api/v1/bookmarks/7').flush({ bookmarked: true });
    expect(svc.isBookmarked(7)).toBe(true);

    svc.removeBookmark(7).subscribe();
    http.expectOne('/api/v1/bookmarks/7').flush(null);
    expect(svc.isBookmarked(7)).toBe(false);
  });
});

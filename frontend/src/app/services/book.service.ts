import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Book } from '../models/book.model';
import { environment } from '../../environments/environment';
import { CreateBookDTO } from '../models/create-book.model';
import { PageResponse } from '../models/page-response.model';
import { BorrowDTO } from '../models/borrow.model';
import { GenreCount, LibraryStats } from '../models/library-stats.model';

export interface CatalogQuery {
  page?: number;
  size?: number;
  sortField?: string;
  sortOrder?: number;
  search?: string;
  genre?: string | null;
  licenseType?: string | null;
  availableOnly?: boolean;
  hasPdf?: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class BookService {
  private apiUrl = `${environment.apiUrl}/books`;

  constructor(private http: HttpClient) {}

  getAllBooks(
    page: number = 0,
    size: number = 10,
    sortField: string = 'createdDate',
    sortOrder: number = -1,
    keyword: string = ''
  ): Observable<PageResponse<Book>> {
    return this.getCatalogBooks({ page, size, sortField, sortOrder, search: keyword });
  }

  getCatalogBooks(query: CatalogQuery = {}): Observable<PageResponse<Book>> {
    const sortDirection = (query.sortOrder ?? -1) === 1 ? 'asc' : 'desc';
    const sort = `${query.sortField ?? 'createdDate'},${sortDirection}`;

    let params = new HttpParams()
      .set('page', String(query.page ?? 0))
      .set('size', String(query.size ?? 10))
      .set('sort', sort);

    if (query.search?.trim()) params = params.set('search', query.search.trim());
    if (query.genre?.trim()) params = params.set('genre', query.genre.trim());
    if (query.licenseType?.trim()) params = params.set('licenseType', query.licenseType.trim());
    if (query.availableOnly) params = params.set('availableOnly', 'true');
    if (query.hasPdf) params = params.set('hasPdf', 'true');

    return this.http.get<PageResponse<Book>>(this.apiUrl, { params });
  }

  getStats(): Observable<LibraryStats> {
    return this.http.get<LibraryStats>(`${this.apiUrl}/stats`);
  }

  getGenres(): Observable<GenreCount[]> {
    return this.http.get<GenreCount[]>(`${this.apiUrl}/genres`);
  }

  getMyBooks(): Observable<Book[]> {
    return this.http.get<Book[]>(`${this.apiUrl}/mine`);
  }

  getBookById(id: number): Observable<Book> {
    return this.http.get<Book>(`${this.apiUrl}/${id}`);
  }

  createBook(book: CreateBookDTO): Observable<Book> {
    return this.http.post<Book>(this.apiUrl, book);
  }

  updateBook(id: number, book: CreateBookDTO): Observable<Book> {
    return this.http.put<Book>(`${this.apiUrl}/${id}`, book);
  }

  deleteBook(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  uploadPdf(bookId: number, file: File): Observable<Book> {
    const form = new FormData();
    form.append('file', file, file.name);
    return this.http.post<Book>(`${this.apiUrl}/${bookId}/pdf`, form);
  }

  getPdfUrl(bookId: number, download: boolean = false): string {
    return `${this.apiUrl}/${bookId}/pdf${download ? '?download=true' : ''}`;
  }

  borrowBook(bookId: number, borrowStartDate: Date, borrowEndDate: Date): Observable<BorrowDTO> {
    const body = {
      bookId,
      borrowStartDate: borrowStartDate.toISOString().split('T')[0],
      borrowEndDate: borrowEndDate.toISOString().split('T')[0]
    };
    return this.http.post<BorrowDTO>(`${environment.apiUrl}/borrows/${bookId}`, body);
  }

  returnBook(bookId: number): Observable<BorrowDTO> {
    return this.http.put<BorrowDTO>(`${environment.apiUrl}/borrows/${bookId}/return`, {});
  }

  getMyBorrows(): Observable<BorrowDTO[]> {
    return this.http.get<BorrowDTO[]>(`${environment.apiUrl}/borrows/me`);
  }
}

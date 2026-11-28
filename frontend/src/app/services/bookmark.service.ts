import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { Book } from '../models/book.model';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class BookmarkService {
  private http = inject(HttpClient);
  private apiUrl = `${environment.apiUrl}/bookmarks`;

  readonly bookmarkedIds = signal<Set<number>>(new Set());

  loadBookmarks(): Observable<Book[]> {
    return this.http.get<Book[]>(this.apiUrl).pipe(
      tap(books => this.bookmarkedIds.set(new Set(books.map(b => b.id))))
    );
  }

  isBookmarked(bookId: number): boolean {
    return this.bookmarkedIds().has(bookId);
  }

  addBookmark(bookId: number): Observable<{ bookmarked: boolean }> {
    return this.http.post<{ bookmarked: boolean }>(`${this.apiUrl}/${bookId}`, {}).pipe(
      tap(() => {
        const next = new Set(this.bookmarkedIds());
        next.add(bookId);
        this.bookmarkedIds.set(next);
      })
    );
  }

  removeBookmark(bookId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${bookId}`).pipe(
      tap(() => {
        const next = new Set(this.bookmarkedIds());
        next.delete(bookId);
        this.bookmarkedIds.set(next);
      })
    );
  }

  clear(): void {
    this.bookmarkedIds.set(new Set());
  }
}

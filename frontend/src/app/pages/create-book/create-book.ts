import { Component, OnInit, signal, ChangeDetectionStrategy, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';

import { InputTextModule } from 'primeng/inputtext';
import { ButtonModule } from 'primeng/button';
import { DatePickerModule } from 'primeng/datepicker';
import { ToastModule } from 'primeng/toast';
import { MessageService } from 'primeng/api';
import { Textarea } from 'primeng/textarea';

import { AuthService } from '../../services/auth.service';
import { BookService } from '../../services/book.service';
import { CreateBookDTO } from '../../models/create-book.model';
import { switchMap, of } from 'rxjs';

interface BookForm {
  title: string;
  subtitle: string;
  author: string;
  isbn: string;
  genre: string;
  language: string;
  pageCount: number | null;
  licenseType: string;
  sourcePlatform: string;
  sourceUrl: string;
  pdfUrl: string;
  description: string;
  publishedDate: Date | null;
}

@Component({
  selector: 'app-create-book',
  imports: [
    FormsModule,
    InputTextModule,
    ButtonModule,
    DatePickerModule,
    ToastModule,
    Textarea
  ],
  providers: [MessageService],
  templateUrl: './create-book.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
  styleUrl: './create-book.scss'
})
export class CreateBook implements OnInit {
  private route = inject(ActivatedRoute);
  private authService = inject(AuthService);
  private bookService = inject(BookService);
  private router = inject(Router);
  private messageService = inject(MessageService);

  protected readonly genreSuggestions = [
    'Programming', 'Computer Science', 'Classic Fiction', 'Science',
    'Mathematics', 'Philosophy', 'Mystery', 'Science Fiction', 'Poetry', 'History'
  ];

  protected readonly licenseOptions = [
    'Public Domain',
    'CC0 1.0',
    'CC BY 4.0',
    'CC BY-SA 4.0',
    'CC BY-NC 3.0',
    'CC BY-NC-SA 3.0',
    'Open Textbook (Free PDF)'
  ];

  protected editBookId = signal<number | null>(null);
  protected selectedPdf = signal<File | null>(null);

  book = signal<BookForm>({
    title: '',
    subtitle: '',
    author: '',
    isbn: '',
    genre: '',
    language: 'English',
    pageCount: null,
    licenseType: 'Public Domain',
    sourcePlatform: 'Project Gutenberg',
    sourceUrl: '',
    pdfUrl: '',
    description: '',
    publishedDate: null
  });

  loading = signal(false);

  ngOnInit(): void {
    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }
    const id = this.route.snapshot.params['id'];
    if (id) {
      this.editBookId.set(+id);
      this.bookService.getBookById(+id).subscribe({
        next: b => {
          this.book.set({
            title: b.title || '',
            subtitle: b.subtitle || '',
            author: b.author || '',
            isbn: b.isbn || '',
            genre: b.genre || '',
            language: b.language || 'English',
            pageCount: b.pageCount ?? null,
            licenseType: b.licenseType || 'Public Domain',
            sourcePlatform: b.sourcePlatform || 'Project Gutenberg',
            sourceUrl: b.sourceUrl || '',
            pdfUrl: b.pdfUrl || '',
            description: b.description || '',
            publishedDate: b.publishedDate ? new Date(b.publishedDate) : null
          });
        },
        error: () => this.router.navigate(['/books'])
      });
    }
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    if (file && file.type && file.type !== 'application/pdf' && !file.name.toLowerCase().endsWith('.pdf')) {
      this.messageService.add({ severity: 'warn', summary: 'Invalid file', detail: 'Please select a .pdf document.' });
      return;
    }
    this.selectedPdf.set(file);
  }

  isFormValid(): boolean {
    const b = this.book();
    return !!(b.title.trim() && b.author.trim() && b.isbn.trim() && b.description.trim() && b.publishedDate);
  }

  submitForm(): void {
    if (!this.isFormValid()) return;

    this.loading.set(true);
    const b = this.book();

    const dto: CreateBookDTO = {
      title: b.title.trim(),
      subtitle: b.subtitle.trim() || undefined,
      author: b.author.trim(),
      isbn: b.isbn.trim(),
      genre: b.genre.trim(),
      language: b.language.trim() || 'English',
      pageCount: b.pageCount,
      licenseType: b.licenseType || 'Public Domain',
      sourcePlatform: b.sourcePlatform.trim() || 'Community Contribution',
      sourceUrl: b.sourceUrl.trim() || undefined,
      pdfUrl: b.pdfUrl.trim() || undefined,
      description: b.description.trim(),
      publishedDate: b.publishedDate!.toISOString(),
      publicationYear: b.publishedDate!.getFullYear()
    };

    const id = this.editBookId();
    const save$ = id ? this.bookService.updateBook(id, dto) : this.bookService.createBook(dto);
    const pdfFile = this.selectedPdf();

    save$.pipe(
      switchMap(saved => pdfFile ? this.bookService.uploadPdf(saved.id, pdfFile) : of(saved))
    ).subscribe({
      next: saved => {
        this.loading.set(false);
        this.messageService.add({
          severity: 'success',
          summary: id ? 'Updated' : 'Published',
          detail: pdfFile ? 'Edition saved with digital PDF!' : 'Edition saved to ShelfMind!',
          life: 2500
        });
        setTimeout(() => this.router.navigate(['/books', saved.id]), 900);
      },
      error: (error) => {
        this.loading.set(false);
        console.error('Error saving book', error);
        this.messageService.add({
          severity: 'error',
          summary: 'Error',
          detail: error.error?.detail || 'Failed to save edition',
          life: 3500
        });
      }
    });
  }

  cancel(): void {
    const id = this.editBookId();
    this.router.navigate(id ? ['/books', id] : ['/books']);
  }
}

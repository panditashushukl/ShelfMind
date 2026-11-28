export interface CreateBookDTO {
  title: string;
  subtitle?: string;
  author: string;
  isbn: string;
  genre: string;
  language?: string;
  publicationYear?: number | null;
  pageCount?: number | null;
  licenseType: string;
  sourcePlatform?: string;
  sourceUrl?: string;
  pdfUrl?: string;
  description: string;
  publishedDate: string;
}

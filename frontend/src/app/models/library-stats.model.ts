export interface LibraryStats {
  totalBooks: number;
  availableBooks: number;
  digitalPdfBooks: number;
  totalDownloads: number;
  publicDomainBooks: number;
  creativeCommonsBooks: number;
}

export interface GenreCount {
  genre: string;
  count: number;
}

import { Book } from '../models/book.model';

const GENRE_PALETTE: Record<string, { hue: number; sat: number }> = {
  programming: { hue: 235, sat: 64 },
  'computer science': { hue: 215, sat: 68 },
  'classic fiction': { hue: 342, sat: 46 },
  science: { hue: 162, sat: 58 },
  mathematics: { hue: 268, sat: 52 },
  philosophy: { hue: 28, sat: 54 },
  mystery: { hue: 202, sat: 48 },
  'science fiction': { hue: 186, sat: 64 },
  poetry: { hue: 312, sat: 44 },
  history: { hue: 16, sat: 52 }
};

function hash(text: string): number {
  let h = 2166136261;
  for (let i = 0; i < text.length; i++) {
    h ^= text.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return h >>> 0;
}

export interface CoverStyle {
  background: string;
  accent: string;
  bandColor: string;
  motif: number;
  editionCode: string;
}

export function genreHue(genre?: string | null, title = ''): number {
  const key = (genre ?? '').trim().toLowerCase();
  return GENRE_PALETTE[key]?.hue ?? (hash(key || title) % 360);
}

export function coverStyle(book: Pick<Book, 'title' | 'genre' | 'publicationYear'>, dark: boolean): CoverStyle {
  const key = (book.genre ?? '').trim().toLowerCase();
  const palette = GENRE_PALETTE[key];
  const hue = palette?.hue ?? (hash(key || book.title) % 360);
  const sat = palette?.sat ?? 54;
  const h = hash(book.title);
  const shift = (h % 24) - 12;

  const lTop = dark ? 22 : 28;
  const lBottom = dark ? 12 : 17;
  const background = `linear-gradient(155deg, hsl(${hue + shift} ${sat}% ${lTop}%) 0%, hsl(${hue + shift + 16} ${sat + 6}% ${lBottom}%) 100%)`;
  const accent = `hsl(${hue + shift} 78% ${dark ? 72 : 68}%)`;
  const bandColor = `hsl(${hue + shift + 12} ${sat}% ${dark ? 32 : 38}%)`;

  const yearLabel = book.publicationYear ? String(book.publicationYear) : 'OA';
  return {
    background,
    accent,
    bandColor,
    motif: h % 5,
    editionCode: yearLabel
  };
}

export function genreDot(genre?: string | null): string {
  return `hsl(${genreHue(genre)} 68% 50%)`;
}

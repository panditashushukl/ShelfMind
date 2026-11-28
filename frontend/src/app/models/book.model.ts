import { CommentDTO } from './comment.model';
import { RatingDTO } from './rating.model';
import { BorrowDTO } from './borrow.model';
import { UserDTO } from './user.model';

export interface Book {
  id: number;
  title: string;
  subtitle?: string;
  author: string;
  isbn: string;
  description?: string;
  genre?: string;
  language?: string;
  publicationYear?: number;
  pageCount?: number;
  licenseType?: string;
  sourcePlatform?: string;
  sourceUrl?: string;
  pdfUrl?: string;
  hasDigitalPdf?: boolean;
  downloadCount?: number;
  featured?: boolean;
  isAvailable: boolean;
  averageRating: number;
  publishedDate?: Date;
  createdDate?: Date;
  image?: string;

  comments?: CommentDTO[];
  ratings?: RatingDTO[];
  borrow?: BorrowDTO | null;
  userDTO?: UserDTO;
}

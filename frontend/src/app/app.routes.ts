import { Routes } from '@angular/router';
import { Books } from './pages/books/books';
import { BookDetail } from './pages/book-detail/book-detail';
import { ReadBook } from './pages/read-book/read-book';
import { AuthForm } from './pages/auth-form/auth-form';
import { ProfileSettings } from './pages/profile-settings/profile-settings';
import { CreateBook } from './pages/create-book/create-book';
import { MyShelf } from './pages/my-shelf/my-shelf';
import { GithubCallback } from './pages/github-callback/github-callback';

export const routes: Routes = [
  { path: '', redirectTo: '/books', pathMatch: 'full' },
  { path: 'books', component: Books },
  { path: 'books/:id', component: BookDetail },
  { path: 'books/:id/read', component: ReadBook },
  { path: 'books/:id/edit', component: CreateBook },
  { path: 'my-shelf', component: MyShelf },
  { path: 'contribute', component: CreateBook },
  { path: 'create-book', redirectTo: '/contribute', pathMatch: 'full' },
  { path: 'login', component: AuthForm },
  { path: 'signup', component: AuthForm },
  { path: 'profile', component: ProfileSettings },
  { path: 'login/oauth2/code/github', component: GithubCallback }
];

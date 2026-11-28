import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ChatUiService } from '../../services/chat-ui.service';

@Component({
  selector: 'app-footer',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [RouterLink],
  template: `
    <footer class="footer">
      <div class="container footer__inner">
        <div class="footer__brand">
          <span class="footer__title">ShelfMind</span>
          <p class="muted">Open-access royalty-free digital library with built-in PDF reading, semantic search, and MCP catalog tools.</p>
        </div>
        <nav class="footer__links" aria-label="Footer">
          <a routerLink="/books">Catalog</a>
          <a routerLink="/my-shelf">My Shelf</a>
          <a routerLink="/contribute">Contribute Book</a>
          <button type="button" class="text-link" (click)="openAi()">Ask AI Librarian</button>
        </nav>
        <p class="footer__meta mono muted">Public Domain &amp; Creative Commons Editions · REST + MCP</p>
      </div>
    </footer>
  `,
  styles: [`
    .footer {
      border-top: 1px solid var(--p-app-border);
      background: var(--p-app-card);
      padding-block: 2rem;
    }
    .footer__inner {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 1.25rem 2rem;
    }
    .footer__brand { max-width: 48ch; }
    .footer__title { font: 700 1.1rem var(--p-app-font-display); display: block; margin-bottom: 0.25rem; }
    .footer__brand p { font-size: 0.88rem; }
    .footer__links { display: flex; flex-wrap: wrap; gap: 1rem 1.4rem; align-items: center; font-size: 0.9rem; font-weight: 600;
      a { color: var(--p-app-text); text-decoration: none; &:hover { color: var(--p-app-accent-text); text-decoration: underline; } }
    }
    .footer__meta { font-size: 0.76rem; }
  `]
})
export class FooterComponent {
  private chat = inject(ChatUiService);
  protected openAi(): void { this.chat.open(); }
}

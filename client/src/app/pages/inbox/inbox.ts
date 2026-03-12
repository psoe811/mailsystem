import {
  Component,
  OnInit,
  OnDestroy,
  inject,
  ChangeDetectorRef,
  ElementRef,
  ViewChild
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { finalize, Subscription } from 'rxjs';
import { Router } from '@angular/router';
import { SidebarComponent } from '../../components/sidebar/sidebar';
import { MailService } from '../../core/services/mail.service';
import { MailListResponse } from '../../models/mail/mail-list-response';
import { MailResponse } from '../../models/mail/mail-response';
import { PaginationBarComponent } from '../../components/pagination-bar/pagination-bar';

@Component({
  selector: 'app-inbox',
  standalone: true,
  imports: [CommonModule, SidebarComponent, PaginationBarComponent],
  templateUrl: './inbox.html',
  styleUrl: './inbox.css'
})
export class InboxPage implements OnInit, OnDestroy {
  private mailService = inject(MailService);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  private loadSubscription?: Subscription;

  @ViewChild('mailListPanel') mailListPanel?: ElementRef<HTMLElement>;

  mails: MailResponse[] = [];
  loading = false;
  errorMessage = '';

  page = 0;
  size = 20;
  totalPages = 0;
  totalItems = 0;

  ngOnInit(): void {
    this.loadInbox(this.page);
  }

  ngOnDestroy(): void {
    this.loadSubscription?.unsubscribe();
  }

  private scrollToTop(): void {
    requestAnimationFrame(() => {
      const pageContent = document.querySelector('.page-content') as HTMLElement | null;
      pageContent?.scrollTo({ top: 0, behavior: 'auto' });

      this.mailListPanel?.nativeElement.scrollTo({ top: 0, behavior: 'auto' });
    });
  }

  loadInbox(targetPage: number): void {
    this.loadSubscription?.unsubscribe();

    this.loading = true;
    this.errorMessage = '';
    this.cdr.detectChanges();

    this.loadSubscription = this.mailService.getInbox(targetPage, this.size)
      .pipe(
        finalize((): void => {
          this.loading = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: (response: MailListResponse): void => {
          this.mails = Array.isArray(response?.items) ? response.items : [];
          this.page = response.page;
          this.size = response.size;
          this.totalPages = response.totalPages;
          this.totalItems = response.totalItems;

          this.cdr.detectChanges();
          this.scrollToTop();
        },
        error: (error: { status?: number }): void => {
          if (error.status === 401) {
            this.errorMessage = 'Nicht eingeloggt oder Token ungültig.';
            this.cdr.detectChanges();
            return;
          }

          if (error.status === 403) {
            this.errorMessage = 'Kein Zugriff.';
            this.cdr.detectChanges();
            return;
          }

          this.errorMessage = 'Posteingang konnte nicht geladen werden.';
          this.cdr.detectChanges();
        }
      });
  }

  nextPage(): void {
    if (this.loading || this.page + 1 >= this.totalPages) {
      return;
    }

    this.loadInbox(this.page + 1);
  }

  previousPage(): void {
    if (this.loading || this.page === 0) {
      return;
    }

    this.loadInbox(this.page - 1);
  }

  openMail(mail: MailResponse): void {
    this.router.navigate(['/mails', mail.id], {
      queryParams: { folder: 'INBOX' }
    });
  }

  getPreview(content: string | null | undefined): string {
    const text: string = content ?? '';
    return text.length > 90 ? text.slice(0, 90) + '...' : text;
  }

  getSender(mail: MailResponse): string {
    return mail.fromAddress || mail.ownerEmail || 'Unbekannt';
  }

  getAttachmentCount(mail: MailResponse): number {
    return Array.isArray(mail.attachments) ? mail.attachments.length : 0;
  }

  getInitial(mail: MailResponse): string {
    const sender: string = this.getSender(mail);
    return sender.length > 0 ? sender.charAt(0).toUpperCase() : '?';
  }

  getMailDate(mail: MailResponse): string {
    const value = mail.sentAt || mail.createdAt;

    if (!value) {
      return '';
    }

    return new Intl.DateTimeFormat('de-DE', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    }).format(new Date(value));
  }

  trackMail(index: number, mail: MailResponse): string {
    return mail.id;
  }
}

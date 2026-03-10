import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { finalize } from 'rxjs';
import { Router } from '@angular/router';
import { SidebarComponent } from '../../components/sidebar/sidebar';
import { MailService } from '../../core/services/mail.service';
import { MailListResponse } from '../../models/mail/mail-list-response';
import { MailResponse } from '../../models/mail/mail-response';

@Component({
  selector: 'app-inbox',
  standalone: true,
  imports: [CommonModule, SidebarComponent],
  templateUrl: './inbox.html',
  styleUrl: './inbox.css'
})
export class InboxPage implements OnInit {
  private mailService = inject(MailService);
  private router = inject(Router);

  mails: MailResponse[] = [];
  loading = false;
  errorMessage = '';

  ngOnInit(): void {
    const cached: MailResponse[] = this.mailService.getCachedFolderMails('INBOX');
    if (cached.length > 0) {
      this.mails = cached;
    }

    this.loadInbox();
  }

  loadInbox(): void {
    if (this.mails.length === 0) {
      this.loading = true;
    }

    this.errorMessage = '';

    this.mailService.getInboxFromCacheOrLoad()
      .pipe(
        finalize((): void => {
          this.loading = false;
        })
      )
      .subscribe({
        next: (response: MailListResponse): void => {
          this.mails = Array.isArray(response?.items) ? response.items : [];
        },
        error: (error: { status?: number }): void => {
          if (error.status === 401) {
            this.errorMessage = 'Nicht eingeloggt oder Token ungültig.';
            return;
          }

          if (error.status === 403) {
            this.errorMessage = 'Kein Zugriff.';
            return;
          }

          this.errorMessage = 'Posteingang konnte nicht geladen werden.';
        }
      });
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
    return mail.sentAt || mail.createdAt || '';
  }
}

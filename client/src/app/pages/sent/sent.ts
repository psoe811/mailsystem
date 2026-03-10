import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { finalize } from 'rxjs';
import { Router } from '@angular/router';
import { SidebarComponent } from '../../components/sidebar/sidebar';
import { MailService } from '../../core/services/mail.service';
import { MailResponse } from '../../models/mail/mail-response';

@Component({
  selector: 'app-sent',
  standalone: true,
  imports: [CommonModule, SidebarComponent],
  templateUrl: './sent.html',
  styleUrl: './sent.css'
})
export class SentPage implements OnInit {
  private mailService = inject(MailService);
  private router = inject(Router);

  mails: MailResponse[] = [];
  loading = false;
  errorMessage = '';

  ngOnInit(): void {
    const cached = this.mailService.getCachedFolderMails('SENT');
    if (cached.length > 0) {
      this.mails = cached;
    }

    this.loadSent();
  }

  loadSent(): void {
    if (this.mails.length === 0) {
      this.loading = true;
    }

    this.errorMessage = '';

    this.mailService.getSentFromCacheOrLoad()
      .pipe(
        finalize(() => {
          this.loading = false;
        })
      )
      .subscribe({
        next: (response) => {
          this.mails = Array.isArray(response?.items) ? response.items : [];
        },
        error: () => {
          this.errorMessage = 'Gesendet konnte nicht geladen werden.';
        }
      });
  }

  openMail(mail: MailResponse): void {
    this.router.navigate(['/mails', mail.id], {
      queryParams: { folder: 'SENT' }
    });
  }
  getPreview(content: string | null | undefined): string {
    const text = content ?? '';
    return text.length > 90 ? text.slice(0, 90) + '...' : text;
  }

  getAttachmentCount(mail: MailResponse): number {
    return Array.isArray(mail.attachments) ? mail.attachments.length : 0;
  }

  getMailDate(mail: MailResponse): string {
    return mail.sentAt || mail.createdAt || '';
  }
}

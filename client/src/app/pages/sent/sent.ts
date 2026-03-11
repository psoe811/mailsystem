import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { finalize } from 'rxjs';
import { Router } from '@angular/router';
import { SidebarComponent } from '../../components/sidebar/sidebar';
import { MailService } from '../../core/services/mail.service';
import { MailListResponse } from '../../models/mail/mail-list-response';
import { MailResponse } from '../../models/mail/mail-response';
import {PaginationBarComponent} from '../../components/pagination-bar/pagination-bar';

@Component({
  selector: 'app-sent',
  standalone: true,
  imports: [CommonModule, SidebarComponent, PaginationBarComponent],
  templateUrl: './sent.html',
  styleUrl: './sent.css'
})
export class SentPage implements OnInit {
  private mailService = inject(MailService);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  mails: MailResponse[] = [];
  loading = false;
  errorMessage = '';

  page = 0;
  size = 20;
  totalPages = 0;
  totalItems = 0;

  ngOnInit(): void {
    this.loadSent();
  }

  loadSent(): void {
    if (this.mails.length === 0) {
      this.loading = true;
    }

    this.errorMessage = '';

    this.mailService.getSent(this.page, this.size)
      .pipe(
        finalize(() => {
          this.loading = false;
        })
      )
      .subscribe({
        next: (response: MailListResponse) => {
          console.log('PAGE RESPONSE page=', response.page);
          console.log('PAGE RESPONSE ids=', response.items.map(mail => mail.id).join(', '));
          console.log('PAGE RESPONSE subjects=', response.items.map(mail => mail.subject).join(' | '));
          console.log(
            'PAGE RESPONSE dates=',
            response.items.map(mail => mail.sentAt || mail.createdAt).join(' | ')
          );

          this.mails = Array.isArray(response?.items) ? response.items : [];

          console.log(
            'CURRENT mails after set =',
            this.mails.map(mail => ({
              id: mail.id,
              subject: mail.subject
            }))
          );

          this.mails = Array.isArray(response?.items) ? response.items : [];
          this.page = response.page;
          this.size = response.size;
          this.totalPages = response.totalPages;
          this.totalItems = response.totalItems;
        },
        error: () => {
          this.errorMessage = 'Gesendet konnte nicht geladen werden.';
        }
      });
  }

  nextPage(): void {
    if (this.page + 1 >= this.totalPages) {
      return;
    }

    console.log('NEXT PAGE CLICK before', this.page);
    this.page++;
    console.log('NEXT PAGE CLICK after', this.page);
    this.loadSent(); // oder loadInbox / loadDrafts
  }

  previousPage(): void {
    if (this.page === 0) {
      return;
    }

    console.log('PREVIOUS PAGE CLICK before', this.page);
    this.page--;
    console.log('PREVIOUS PAGE CLICK after', this.page);
    this.loadSent(); // oder loadInbox / loadDrafts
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

  trackMail(index: number, mail: MailResponse): string {
    return mail.id;
  }
}

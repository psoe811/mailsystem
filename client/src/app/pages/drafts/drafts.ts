import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { finalize } from 'rxjs';
import { SidebarComponent } from '../../components/sidebar/sidebar';
import { MailService } from '../../core/services/mail.service';
import { MailListResponse } from '../../models/mail/mail-list-response';
import { MailResponse } from '../../models/mail/mail-response';
import { ComposeDialogService } from '../../core/services/compose-dialog.service';
import { PaginationBarComponent } from '../../components/pagination-bar/pagination-bar';

@Component({
  selector: 'app-drafts',
  standalone: true,
  imports: [CommonModule, SidebarComponent, PaginationBarComponent],
  templateUrl: './drafts.html',
  styleUrl: './drafts.css'
})
export class DraftsPage implements OnInit {
  private mailService = inject(MailService);
  private composeDialogService = inject(ComposeDialogService);

  mails: MailResponse[] = [];
  loading = false;
  errorMessage = '';
  page = 0;
  size = 20;
  totalPages = 0;
  totalItems = 0;

  ngOnInit(): void {
    this.loadDrafts();
  }

  loadDrafts(): void {
    if (this.mails.length === 0) {
      this.loading = true;
    }

    this.errorMessage = '';

    this.mailService.getDrafts(this.page, this.size)
      .pipe(
        finalize(() => {
          this.loading = false;
        })
      )
      .subscribe({
        next: (response) => {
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

  openMail(mail: MailResponse): void {
    this.composeDialogService.openDraft(mail);
  }

  getPreview(content: string | null | undefined): string {
    const text: string = content ?? '';
    return text.length > 90 ? text.slice(0, 90) + '...' : text;
  }

  getAttachmentCount(mail: MailResponse): number {
    return Array.isArray(mail.attachments) ? mail.attachments.length : 0;
  }

  getMailDate(mail: MailResponse): string {
    return mail.updatedAt || mail.createdAt || '';
  }

  nextPage(): void {
    if (this.page + 1 >= this.totalPages) {
      return;
    }

    this.page++;
    this.loadDrafts();
  }

  previousPage(): void {
    if (this.page === 0) {
      return;
    }

    this.page--;
    this.loadDrafts();
  }
}

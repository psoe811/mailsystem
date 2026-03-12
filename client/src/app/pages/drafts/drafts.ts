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
export class DraftsPage implements OnInit, OnDestroy {
  private mailService = inject(MailService);
  private composeDialogService = inject(ComposeDialogService);
  private cdr = inject(ChangeDetectorRef);

  private loadSubscription?: Subscription;
  private deleteSubscription?: Subscription;
  private refreshSubscription?: Subscription;

  @ViewChild('mailListPanel') mailListPanel?: ElementRef<HTMLElement>;

  mails: MailResponse[] = [];
  loading = false;
  errorMessage = '';

  openingDraftId: string | null = null;
  deletingDraftId: string | null = null;

  page = 0;
  size = 20;
  totalPages = 0;
  totalItems = 0;

  draftToDelete: MailResponse | null = null;
  showDeleteModal = false;

  ngOnInit(): void {
    this.loadDrafts(this.page);

    this.refreshSubscription = this.composeDialogService.refresh$.subscribe(() => {
      this.loadDrafts(this.page);
    });
  }

  ngOnDestroy(): void {
    this.loadSubscription?.unsubscribe();
    this.deleteSubscription?.unsubscribe();
    this.refreshSubscription?.unsubscribe();
  }

  private scrollToTop(): void {
    requestAnimationFrame(() => {
      const pageContent = document.querySelector('.page-content') as HTMLElement | null;
      pageContent?.scrollTo({ top: 0, behavior: 'auto' });
      this.mailListPanel?.nativeElement.scrollTo({ top: 0, behavior: 'auto' });
    });
  }

  loadDrafts(targetPage: number): void {
    this.loadSubscription?.unsubscribe();

    this.loading = true;
    this.errorMessage = '';
    this.cdr.detectChanges();

    this.loadSubscription = this.mailService.getDrafts(targetPage, this.size)
      .pipe(
        finalize(() => {
          this.loading = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: (response: MailListResponse) => {
          this.mails = Array.isArray(response?.items) ? response.items : [];
          this.page = response.page;
          this.size = response.size;
          this.totalPages = response.totalPages;
          this.totalItems = response.totalItems;

          this.cdr.detectChanges();
          this.scrollToTop();
        },
        error: () => {
          this.errorMessage = 'Entwürfe konnten nicht geladen werden.';
          this.cdr.detectChanges();
        }
      });
  }

  nextPage(): void {
    if (this.loading || this.page + 1 >= this.totalPages) {
      return;
    }

    this.loadDrafts(this.page + 1);
  }

  previousPage(): void {
    if (this.loading || this.page === 0) {
      return;
    }

    this.loadDrafts(this.page - 1);
  }

  openMail(mail: MailResponse): void {
    if (
      this.openingDraftId === mail.id ||
      this.deletingDraftId === mail.id ||
      this.showDeleteModal
    ) {
      return;
    }

    this.openingDraftId = mail.id;
    this.errorMessage = '';

    this.mailService.getMailById(mail.id).subscribe({
      next: (fullDraft) => {
        this.openingDraftId = null;

        setTimeout(() => {
          this.composeDialogService.openDraft(fullDraft);
          this.cdr.detectChanges();
        }, 0);
      },
      error: () => {
        this.openingDraftId = null;
        this.errorMessage = 'Entwurf konnte nicht geladen werden.';
        this.cdr.detectChanges();
      }
    });
  }

  askDeleteDraft(mail: MailResponse, event?: Event): void {
    event?.stopPropagation();

    if (this.loading || this.deletingDraftId === mail.id) {
      return;
    }

    this.draftToDelete = mail;
    this.showDeleteModal = true;
    this.cdr.detectChanges();
  }

  cancelDelete(): void {
    if (this.deletingDraftId) {
      return;
    }

    this.showDeleteModal = false;
    this.draftToDelete = null;
    this.cdr.detectChanges();
  }

  confirmDelete(): void {
    if (!this.draftToDelete || this.deletingDraftId) {
      return;
    }

    const mail = this.draftToDelete;

    this.deletingDraftId = mail.id;
    this.errorMessage = '';
    this.cdr.detectChanges();

    this.deleteSubscription?.unsubscribe();
    this.deleteSubscription = this.mailService.deleteMail(mail.id).subscribe({
      next: () => {
        this.deletingDraftId = null;
        this.showDeleteModal = false;
        this.draftToDelete = null;

        const isLastItemOnPage = this.mails.length === 1;
        const shouldGoToPreviousPage = isLastItemOnPage && this.page > 0;

        this.loadDrafts(shouldGoToPreviousPage ? this.page - 1 : this.page);
      },
      error: () => {
        this.deletingDraftId = null;
        this.showDeleteModal = false;
        this.draftToDelete = null;
        this.errorMessage = 'Entwurf konnte nicht gelöscht werden.';
        this.cdr.detectChanges();
      }
    });
  }

  getPreview(content: string | null | undefined): string {
    const text: string = content ?? '';
    return text.length > 90 ? text.slice(0, 90) + '...' : text;
  }

  getAttachmentCount(mail: MailResponse): number {
    return Array.isArray(mail.attachments) ? mail.attachments.length : 0;
  }

  getMailDate(mail: MailResponse): string {
    const value = mail.updatedAt || mail.createdAt;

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

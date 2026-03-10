import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Subscription, of } from 'rxjs';
import { MailService } from '../../core/services/mail.service';
import { ComposeDialogService } from '../../core/services/compose-dialog.service';
import { AttachmentService } from '../../core/services/attachment.service';

import { MailRecipient } from '../../models/mail/mail-recipient';
import { MailResponse } from '../../models/mail/mail-response';
import { AttachmentResponse } from '../../models/attachment/attachment-response';

import { AttachmentUploadComponent } from '../attachment-upload/attachment-upload';

import { Component, inject, OnDestroy, OnInit, ChangeDetectorRef } from '@angular/core';

@Component({
  selector: 'app-mail-form',
  standalone: true,
  imports: [CommonModule, FormsModule, AttachmentUploadComponent],
  templateUrl: './mail-form.html',
  styleUrl: './mail-form.css'
})
export class MailFormComponent implements OnInit, OnDestroy {
  private readonly mailService = inject(MailService);
  private readonly composeDialogService = inject(ComposeDialogService);
  private readonly attachmentService = inject(AttachmentService);
  private readonly cdr = inject(ChangeDetectorRef);

  private subscription?: Subscription;
  private toastTimeout?: ReturnType<typeof setTimeout>;

  isOpen = false;
  currentDraft: MailResponse | null = null;
  currentAction: 'save' | 'send' | null = null;
  toastType: 'success' | 'error' = 'success';

  to = '';
  cc = '';
  bcc = '';
  subject = '';
  content = '';

  showCc = false;
  showBcc = false;

  isLoading = false;
  errorMessage = '';
  successMessage = '';
  toastMessage = '';

  selectedFiles: File[] = [];
  existingAttachments: AttachmentResponse[] = [];

  ngOnInit(): void {

    this.subscription = this.composeDialogService.state$.subscribe((state) => {
      this.isOpen = state.open;

      if (!state.open) {
        this.resetForm();
        return;
      }

      if (state.draft) {
        this.fillFromDraft(state.draft);
        this.loadExistingAttachments(state.draft.id);
        return;
      }

      if (state.prefill) {
        this.applyPrefill(state.prefill);
        return;
      }

      this.resetForm();
      this.isOpen = true;
    });
  }

  ngOnDestroy(): void {
    this.subscription?.unsubscribe();

    if (this.toastTimeout) {
      clearTimeout(this.toastTimeout);
    }
  }

  close(): void {
    if (this.isLoading) {
      return;
    }

    this.resetForm();
    this.composeDialogService.close();
    this.cdr.detectChanges();
  }

  toggleCc(): void {
    this.showCc = !this.showCc;
    if (!this.showCc) {
      this.cc = '';
    }
  }

  toggleBcc(): void {
    this.showBcc = !this.showBcc;
    if (!this.showBcc) {
      this.bcc = '';
    }
  }

  onFilesChange(files: File[]): void {
    this.selectedFiles = files;
  }

  removeExistingAttachment(attachmentId: string): void {
    if (!this.currentDraft || this.isLoading) {
      return;
    }

    this.attachmentService.deleteAttachment(attachmentId).subscribe({
      next: () => {
        this.existingAttachments = this.existingAttachments.filter(
          (attachment) => attachment.id !== attachmentId
        );
      },
      error: (error) => {
        this.errorMessage = this.extractErrorMessage(error, 'Anhang konnte nicht gelöscht werden.');
      }
    });
  }

  getDownloadUrl(attachmentId: string): string {
    return this.attachmentService.getDownloadUrl(attachmentId);
  }

  saveDraft(): void {
    this.errorMessage = '';
    this.successMessage = '';

    const recipients = this.buildRecipients();

    if (recipients.length === 0) {
      this.errorMessage = 'Bitte mindestens einen Empfänger eingeben.';
      return;
    }

    const subject = this.subject.trim();
    const content = this.content.trim();

    if (!subject) {
      this.errorMessage = 'Bitte einen Betreff eingeben.';
      return;
    }

    if (!content) {
      this.errorMessage = 'Bitte einen Inhalt eingeben.';
      return;
    }

    this.isLoading = true;
    this.currentAction = 'save';

    if (this.currentDraft) {
      this.mailService.updateMail(this.currentDraft.id, {
        subject,
        content,
        recipients
      }).subscribe({
        next: (updatedDraft) => {
          this.currentDraft = updatedDraft;
          this.uploadSelectedFilesForDraft(updatedDraft.id, 'Entwurf wurde aktualisiert.');
        },
        error: (error) => {
          this.isLoading = false;
          this.currentAction = null;
          this.errorMessage = this.extractErrorMessage(error, 'Entwurf konnte nicht aktualisiert werden.');
        }
      });

      return;
    }

    this.mailService.createMail({
      subject,
      content,
      recipients
    }).subscribe({
      next: (createdDraft) => {
        this.currentDraft = createdDraft;
        this.uploadSelectedFilesForDraft(createdDraft.id, 'Entwurf wurde gespeichert.');
      },
      error: (error) => {
        this.isLoading = false;
        this.currentAction = null;
        this.errorMessage = this.extractErrorMessage(error, 'Entwurf konnte nicht gespeichert werden.');
      }
    });
  }

  sendMail(): void {
    this.errorMessage = '';
    this.successMessage = '';

    const recipients = this.buildRecipients();

    if (recipients.length === 0) {
      this.errorMessage = 'Bitte mindestens einen Empfänger eingeben.';
      return;
    }

    const subject = this.subject.trim();
    const content = this.content.trim();

    if (!subject) {
      this.errorMessage = 'Bitte einen Betreff eingeben.';
      return;
    }

    if (!content) {
      this.errorMessage = 'Bitte einen Inhalt eingeben.';
      return;
    }

    this.isLoading = true;
    this.currentAction = 'send';

    if (this.currentDraft) {
      this.mailService.updateMail(this.currentDraft.id, {
        subject,
        content,
        recipients
      }).subscribe({
        next: (updatedDraft) => {
          this.currentDraft = updatedDraft;
          this.uploadThenSend(updatedDraft.id);
        },
        error: (error) => {
          this.isLoading = false;
          this.currentAction = null;
          this.errorMessage = this.extractErrorMessage(error, 'Entwurf konnte vor dem Senden nicht aktualisiert werden.');
        }
      });

      return;
    }

    this.mailService.createMail({
      subject,
      content,
      recipients
    }).subscribe({
      next: (createdDraft) => {
        this.currentDraft = createdDraft;
        this.uploadThenSend(createdDraft.id);
      },
      error: (error) => {
        this.isLoading = false;
        this.currentAction = null;
        this.errorMessage = this.extractErrorMessage(error, 'Mail konnte nicht erstellt werden.');
      }
    });
  }

  private uploadSelectedFilesForDraft(mailId: string, successMessage: string): void {
    if (this.selectedFiles.length === 0) {
      this.isLoading = false;
      this.currentAction = null;
      this.mailService.clearCache();

      this.resetForm();
      this.composeDialogService.close();
      this.cdr.detectChanges();

      setTimeout(() => {
        this.showToast(successMessage)
      }, 50);

      return;
    }

    this.uploadPendingFiles(mailId).subscribe({
      next: () => {
        this.selectedFiles = [];
        this.isLoading = false;
        this.currentAction = null;
        this.mailService.clearCache();

        this.resetForm();
        this.composeDialogService.close();
        this.cdr.detectChanges();

        setTimeout(() => {
          this.showToast(successMessage);
        }, 50);
      },
      error: (error) => {
        this.isLoading = false;
        this.currentAction = null;
        this.errorMessage = this.extractErrorMessage(error, 'Anhänge konnten nicht hochgeladen werden.');
        this.cdr.detectChanges();
      }
    });
  }

  private uploadThenSend(mailId: string): void {
    this.uploadPendingFiles(mailId).subscribe({
      next: () => {
        this.selectedFiles = [];

        this.mailService.sendMail(mailId).subscribe({
          next: () => {
            this.isLoading = false;
            this.currentAction = null;
            this.mailService.clearCache();

            this.isOpen = false;
            this.resetForm();
            this.composeDialogService.close();

            this.cdr.detectChanges();

            setTimeout(() => {
              this.showToast('E-Mail wurde erfolgreich versendet.');
            }, 50);
          },
          error: (error) => {
            this.isLoading = false;
            this.currentAction = null;
            this.errorMessage = this.extractErrorMessage(error, 'Mail konnte nicht gesendet werden.');
            this.showToast(this.errorMessage, 'error');
          }
        });
      },
      error: (error) => {
        this.isLoading = false;
        this.currentAction = null;
        this.errorMessage = this.extractErrorMessage(error, 'Anhänge konnten vor dem Senden nicht hochgeladen werden.');
      }
    });
  }



  private uploadPendingFiles(mailId: string) {
    if (this.selectedFiles.length === 0) {
      return of([]);
    }

    return this.attachmentService.uploadAttachments(mailId, this.selectedFiles);
  }

  private loadExistingAttachments(mailId: string, callback?: () => void): void {
    this.attachmentService.listAttachments(mailId).subscribe({
      next: (attachments) => {
        this.existingAttachments = Array.isArray(attachments) ? attachments : [];
        callback?.();
      },
      error: () => {
        this.existingAttachments = [];
        callback?.();
      }
    });
  }

  private fillFromDraft(draft: MailResponse): void {
    this.currentDraft = draft;
    this.isOpen = true;
    this.errorMessage = '';
    this.successMessage = '';
    this.selectedFiles = [];
    this.existingAttachments = Array.isArray(draft.attachments) ? draft.attachments : [];

    this.to = this.joinAddressesByType(draft, 'TO');
    this.cc = this.joinAddressesByType(draft, 'CC');
    this.bcc = this.joinAddressesByType(draft, 'BCC');
    this.subject = draft.subject ?? '';
    this.content = draft.content ?? '';

    this.showCc = this.cc.length > 0;
    this.showBcc = this.bcc.length > 0;
  }

  private joinAddressesByType(draft: MailResponse, type: 'TO' | 'CC' | 'BCC'): string {
    return draft.recipients
      .filter((recipient) => recipient.type === type)
      .map((recipient) => recipient.address)
      .join(', ');
  }

  private buildRecipients(): MailRecipient[] {
    return [
      ...this.parseAddresses(this.to, 'TO'),
      ...this.parseAddresses(this.cc, 'CC'),
      ...this.parseAddresses(this.bcc, 'BCC')
    ];
  }

  private parseAddresses(value: string, type: 'TO' | 'CC' | 'BCC'): MailRecipient[] {
    return value
      .split(',')
      .map((entry) => entry.trim())
      .filter((entry) => entry.length > 0)
      .map((address) => ({
        address,
        type
      }));
  }

  private resetForm(): void {
    this.isOpen = false;
    this.currentDraft = null;
    this.to = '';
    this.cc = '';
    this.bcc = '';
    this.subject = '';
    this.content = '';
    this.showCc = false;
    this.showBcc = false;
    this.isLoading = false;
    this.currentAction = null;
    this.errorMessage = '';
    this.successMessage = '';
    this.selectedFiles = [];
    this.existingAttachments = [];
    this.currentAction = null;
  }

  private extractErrorMessage(error: any, fallback: string): string {
    return error?.error?.message
      || error?.error?.detail
      || error?.message
      || fallback;
  }

  trackAttachmentId(_index: number, attachment: AttachmentResponse): string {
    return attachment.id;
  }

  private showToast(message: string, type: 'success' | 'error' = 'success'): void {
    this.toastMessage = message;
    this.toastType = type;
    this.cdr.detectChanges();

    if (this.toastTimeout) {
      clearTimeout(this.toastTimeout);
    }

    this.toastTimeout = setTimeout(() => {
      this.toastMessage = '';
      this.cdr.detectChanges();
    }, 2500);
  }

  private applyPrefill(prefill: {
    to?: string;
    cc?: string;
    bcc?: string;
    subject?: string;
    content?: string;
  }): void {
    this.resetForm();
    this.isOpen = true;

    this.to = prefill.to ?? '';
    this.cc = prefill.cc ?? '';
    this.bcc = prefill.bcc ?? '';
    this.subject = prefill.subject ?? '';
    this.content = prefill.content ?? '';

    this.showCc = this.cc.length > 0;
    this.showBcc = this.bcc.length > 0;
  }
}

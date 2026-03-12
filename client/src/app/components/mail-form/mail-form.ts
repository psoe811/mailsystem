import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { of, Subscription } from 'rxjs';
import {
  ChangeDetectorRef,
  Component,
  OnDestroy,
  OnInit,
  inject
} from '@angular/core';

import { MailService } from '../../core/services/mail.service';
import { ComposeDialogService } from '../../core/services/compose-dialog.service';
import { AttachmentService } from '../../core/services/attachment.service';

import { MailRecipient } from '../../models/mail/mail-recipient';
import { MailResponse } from '../../models/mail/mail-response';
import { AttachmentResponse } from '../../models/attachment/attachment-response';

import { AttachmentUploadComponent } from '../attachment-upload/attachment-upload';

type MailAction = 'save' | 'send';
type ToastType = 'success' | 'error';
type RecipientType = 'TO' | 'CC' | 'BCC' | 'REPLY_TO';

type MailPrefill = {
  to?: string;
  cc?: string;
  bcc?: string;
  replyTo?: string;
  subject?: string;
  content?: string;
};

type MailPayload = {
  subject: string;
  content: string;
  recipients: MailRecipient[];
};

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
  private readonly singleEmailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

  isOpen = false;
  currentDraft: MailResponse | null = null;
  currentAction: MailAction | null = null;
  toastType: ToastType = 'success';

  to = '';
  cc = '';
  bcc = '';
  replyTo = '';
  subject = '';
  content = '';

  draftStatusLabel = '';
  draftCreatedAt = '';
  draftUpdatedAt = '';

  showCc = false;
  showBcc = false;
  showReplyTo = false;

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
        this.detect();
        return;
      }

      if (state.draft) {
        this.fillFromDraft(state.draft);
        this.loadExistingAttachments(state.draft.id, () => this.detect());
        this.detect();
        return;
      }

      if (state.prefill) {
        this.applyPrefill(state.prefill);
        this.detect();
        return;
      }

      this.resetForm();
      this.isOpen = true;
      this.detect();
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
    this.detect();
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

  toggleReplyTo(): void {
    this.showReplyTo = !this.showReplyTo;
    if (!this.showReplyTo) {
      this.replyTo = '';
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
        this.detect();
      },
      error: (error) => {
        this.errorMessage = this.extractErrorMessage(
          error,
          'Anhang konnte nicht gelöscht werden.'
        );
        this.detect();
      }
    });
  }

  getDownloadUrl(attachmentId: string): string {
    return this.attachmentService.getDownloadUrl(attachmentId);
  }

  saveDraft(): void {
    this.submitMail('save');
  }

  sendMail(): void {
    this.submitMail('send');
  }

  trackAttachmentId(_index: number, attachment: AttachmentResponse): string {
    return attachment.id;
  }

  get isToMissing(): boolean {
    return !this.hasText(this.to);
  }

  get isToInvalid(): boolean {
    return this.hasText(this.to) && !this.isValidEmailList(this.to);
  }

  get isCcInvalid(): boolean {
    return this.hasText(this.cc) && !this.isValidEmailList(this.cc);
  }

  get isBccInvalid(): boolean {
    return this.hasText(this.bcc) && !this.isValidEmailList(this.bcc);
  }

  get isReplyToInvalid(): boolean {
    return this.hasText(this.replyTo) && !this.isValidEmailList(this.replyTo);
  }

  get isSubjectMissing(): boolean {
    return !this.hasText(this.subject);
  }

  get isContentMissing(): boolean {
    return !this.hasText(this.content);
  }

  get isFormInvalid(): boolean {
    return this.isToMissing ||
      this.isToInvalid ||
      this.isCcInvalid ||
      this.isBccInvalid ||
      this.isReplyToInvalid ||
      this.isSubjectMissing ||
      this.isContentMissing;
  }

  private submitMail(action: MailAction): void {
    this.clearMessages();

    const validationError = this.validateForm();
    if (validationError) {
      this.errorMessage = validationError;
      this.detect();
      return;
    }

    const payload = this.buildMailPayload();

    this.startAction(action);

    if (this.currentDraft) {
      this.updateExistingDraft(payload, action);
      return;
    }

    this.createNewDraft(payload, action);
  }

  private updateExistingDraft(payload: MailPayload, action: MailAction): void {
    if (!this.currentDraft) {
      this.handleActionError(null, 'Entwurf konnte nicht geladen werden.');
      return;
    }

    const errorFallback =
      action === 'save'
        ? 'Entwurf konnte nicht aktualisiert werden.'
        : 'Entwurf konnte vor dem Senden nicht aktualisiert werden.';

    this.mailService.updateMail(this.currentDraft.id, payload).subscribe({
      next: (updatedDraft) => {
        this.currentDraft = updatedDraft;
        this.afterDraftPrepared(updatedDraft.id, action, true);
      },
      error: (error) => {
        this.handleActionError(error, errorFallback);
      }
    });
  }

  private createNewDraft(payload: MailPayload, action: MailAction): void {
    const errorFallback =
      action === 'save'
        ? 'Entwurf konnte nicht gespeichert werden.'
        : 'Mail konnte nicht erstellt werden.';

    this.mailService.createMail(payload).subscribe({
      next: (createdDraft) => {
        this.currentDraft = createdDraft;
        this.afterDraftPrepared(createdDraft.id, action, false);
      },
      error: (error) => {
        this.handleActionError(error, errorFallback);
      }
    });
  }

  private afterDraftPrepared(
    mailId: string,
    action: MailAction,
    wasUpdate: boolean
  ): void {
    if (action === 'save') {
      this.uploadSelectedFilesForDraft(
        mailId,
        wasUpdate ? 'Entwurf wurde aktualisiert.' : 'Entwurf wurde gespeichert.'
      );
      return;
    }

    this.uploadThenSend(mailId);
  }

  private uploadSelectedFilesForDraft(mailId: string, successMessage: string): void {
    if (this.selectedFiles.length === 0) {
      this.finishSuccessfulClose(successMessage);
      return;
    }

    this.uploadPendingFiles(mailId).subscribe({
      next: () => {
        this.selectedFiles = [];
        this.finishSuccessfulClose(successMessage);
      },
      error: (error) => {
        this.handleActionError(error, 'Anhänge konnten nicht hochgeladen werden.');
      }
    });
  }

  private uploadThenSend(mailId: string): void {
    this.uploadPendingFiles(mailId).subscribe({
      next: () => {
        this.selectedFiles = [];
        this.sendPreparedMail(mailId);
      },
      error: (error) => {
        this.handleActionError(
          error,
          'Anhänge konnten vor dem Senden nicht hochgeladen werden.'
        );
      }
    });
  }

  private sendPreparedMail(mailId: string): void {
    this.mailService.sendMail(mailId).subscribe({
      next: () => {
        this.finishSuccessfulClose('E-Mail wurde erfolgreich versendet.');
      },
      error: (error) => {
        this.handleActionError(error, 'Mail konnte nicht gesendet werden.');
        this.showToast(this.errorMessage, 'error');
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
    this.replyTo = this.joinAddressesByType(draft, 'REPLY_TO');
    this.subject = draft.subject ?? '';
    this.content = draft.content ?? '';

    this.showCc = this.cc.length > 0;
    this.showBcc = this.bcc.length > 0;
    this.showReplyTo = this.replyTo.length > 0;

    this.draftStatusLabel = this.formatDraftStatus(draft.status);
    this.draftCreatedAt = this.formatMetaDate(draft.createdAt);
    this.draftUpdatedAt = this.formatMetaDate(draft.updatedAt);
  }

  private applyPrefill(prefill: MailPrefill): void {
    this.resetForm();
    this.isOpen = true;

    this.to = prefill.to ?? '';
    this.cc = prefill.cc ?? '';
    this.bcc = prefill.bcc ?? '';
    this.replyTo = prefill.replyTo ?? '';
    this.subject = prefill.subject ?? '';
    this.content = prefill.content ?? '';

    this.showCc = this.cc.length > 0;
    this.showBcc = this.bcc.length > 0;
    this.showReplyTo = this.replyTo.length > 0;
  }

  private validateForm(): string | null {
    if (this.isToMissing) {
      return 'Bitte geben Sie mindestens einen Empfänger an.';
    }

    if (this.isToInvalid) {
      return 'Bitte geben Sie beim Empfänger gültige E-Mail-Adressen an.';
    }

    if (this.isCcInvalid) {
      return 'Bitte geben Sie bei Cc gültige E-Mail-Adressen an.';
    }

    if (this.isBccInvalid) {
      return 'Bitte geben Sie bei Bcc gültige E-Mail-Adressen an.';
    }

    if (this.isReplyToInvalid) {
      return 'Bitte geben Sie bei Reply-To gültige E-Mail-Adressen an.';
    }

    if (this.isSubjectMissing) {
      return 'Bitte geben Sie einen Betreff ein.';
    }

    if (this.isContentMissing) {
      return 'Bitte geben Sie einen Inhalt ein.';
    }

    return null;
  }

  private buildMailPayload(): MailPayload {
    return {
      subject: this.subject.trim(),
      content: this.content.trim(),
      recipients: this.buildRecipients()
    };
  }

  private buildRecipients(): MailRecipient[] {
    return [
      ...this.parseAddresses(this.to, 'TO'),
      ...this.parseAddresses(this.cc, 'CC'),
      ...this.parseAddresses(this.bcc, 'BCC'),
      ...this.parseAddresses(this.replyTo, 'REPLY_TO')
    ];
  }

  private parseAddresses(value: string, type: RecipientType): MailRecipient[] {
    return value
      .split(',')
      .map((entry) => entry.trim())
      .filter((entry) => entry.length > 0)
      .map((address) => ({
        address,
        type
      }));
  }

  private joinAddressesByType(draft: MailResponse, type: RecipientType): string {
    return draft.recipients
      .filter((recipient) => recipient.type === type)
      .map((recipient) => recipient.address)
      .join(', ');
  }

  private hasText(value: string | null | undefined): boolean {
    return (value ?? '').trim().length > 0;
  }

  private isValidEmailList(value: string | null | undefined): boolean {
    const text = (value ?? '').trim();

    if (!text) {
      return true;
    }

    return text
      .split(',')
      .map((entry) => entry.trim())
      .filter((entry) => entry.length > 0)
      .every((entry) => this.singleEmailPattern.test(entry));
  }

  private startAction(action: MailAction): void {
    this.isLoading = true;
    this.currentAction = action;
    this.detect();
  }

  private clearMessages(): void {
    this.errorMessage = '';
    this.successMessage = '';
  }

  private finishAction(): void {
    this.isLoading = false;
    this.currentAction = null;
    this.mailService.clearCache();
  }

  private finishSuccessfulClose(successMessage: string): void {
    this.finishAction();
    this.resetForm();
    this.composeDialogService.close();
    this.composeDialogService.notifyMailChanged();
    this.detect();

    setTimeout(() => {
      this.showToast(successMessage);
    }, 50);
  }

  private handleActionError(error: unknown, fallback: string): void {
    this.isLoading = false;
    this.currentAction = null;
    this.errorMessage = this.extractErrorMessage(error, fallback);
    this.detect();
  }

  private resetForm(): void {
    this.isOpen = false;
    this.currentDraft = null;

    this.to = '';
    this.cc = '';
    this.bcc = '';
    this.replyTo = '';

    this.subject = '';
    this.content = '';

    this.showCc = false;
    this.showBcc = false;
    this.showReplyTo = false;

    this.isLoading = false;
    this.currentAction = null;

    this.errorMessage = '';
    this.successMessage = '';
    this.toastMessage = '';

    this.selectedFiles = [];
    this.existingAttachments = [];

    this.draftStatusLabel = '';
    this.draftCreatedAt = '';
    this.draftUpdatedAt = '';
  }

  private extractErrorMessage(error: unknown, fallback: string): string {
    const err = error as {
      error?: { message?: string; detail?: string };
      message?: string;
    } | null;

    return err?.error?.message
      || err?.error?.detail
      || err?.message
      || fallback;
  }

  private showToast(message: string, type: ToastType = 'success'): void {
    this.toastMessage = message;
    this.toastType = type;
    this.detect();

    if (this.toastTimeout) {
      clearTimeout(this.toastTimeout);
    }

    this.toastTimeout = setTimeout(() => {
      this.toastMessage = '';
      this.detect();
    }, 2500);
  }

  private formatDraftStatus(status: string | null): string {
    switch (status) {
      case 'DRAFT':
        return 'Entwurf';
      case 'PENDING':
        return 'Wird gesendet';
      case 'SENT':
        return 'Gesendet';
      default:
        return status ?? 'Entwurf';
    }
  }

  private formatMetaDate(value: string | null | undefined): string {
    if (!value) {
      return '-';
    }

    return new Intl.DateTimeFormat('de-DE', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    }).format(new Date(value));
  }

  private detect(): void {
    this.cdr.detectChanges();
  }
}

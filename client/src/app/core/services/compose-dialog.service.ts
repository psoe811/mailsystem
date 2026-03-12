import { Injectable } from '@angular/core';
import { BehaviorSubject, Subject } from 'rxjs';
import { MailResponse } from '../../models/mail/mail-response';

export interface ComposePrefill {
  to?: string;
  cc?: string;
  bcc?: string;
  replyTo?: string;
  subject?: string;
  content?: string;
}

export interface ComposeDialogState {
  open: boolean;
  draft: MailResponse | null;
  prefill: ComposePrefill | null;
}

@Injectable({
  providedIn: 'root'
})
export class ComposeDialogService {
  private readonly stateSubject = new BehaviorSubject<ComposeDialogState>({
    open: false,
    draft: null,
    prefill: null
  });

  private readonly refreshSubject = new Subject<void>();

  readonly state$ = this.stateSubject.asObservable();
  readonly refresh$ = this.refreshSubject.asObservable();

  openNew(prefill: ComposePrefill | null = null): void {
    this.stateSubject.next({
      open: true,
      draft: null,
      prefill
    });
  }

  openDraft(draft: MailResponse): void {
    this.stateSubject.next({
      open: true,
      draft,
      prefill: null
    });
  }

  openReply(mail: MailResponse): void {
    const replyToRecipient = mail.recipients.find(
      r => r.type === 'REPLY_TO'
    );

    const replyAddress =
      replyToRecipient?.address ||
      mail.fromAddress ||
      '';

    const originalSubject = (mail.subject || '').trim();

    const replySubject = originalSubject.toUpperCase().startsWith('RE:')
      ? originalSubject
      : `RE: ${originalSubject || '(ohne Betreff)'}`;

    this.stateSubject.next({
      open: true,
      draft: null,
      prefill: {
        to: replyAddress,
        subject: replySubject,
        content: ''
      }
    });
  }

  notifyMailChanged(): void {
    this.refreshSubject.next();
  }

  close(): void {
    this.stateSubject.next({
      open: false,
      draft: null,
      prefill: null
    });
  }
}

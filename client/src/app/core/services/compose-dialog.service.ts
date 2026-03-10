import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { MailResponse } from '../../models/mail/mail-response';

export interface ComposePrefill {
  to?: string;
  cc?: string;
  bcc?: string;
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

  readonly state$ = this.stateSubject.asObservable();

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
    const replyAddress = mail.fromAddress || '';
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

  close(): void {
    this.stateSubject.next({
      open: false,
      draft: null,
      prefill: null
    });
  }
}

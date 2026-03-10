import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { SidebarComponent } from '../../components/sidebar/sidebar';
import { MailService } from '../../core/services/mail.service';
import { AttachmentService } from '../../core/services/attachment.service';
import { ComposeDialogService } from '../../core/services/compose-dialog.service';
import { MailResponse } from '../../models/mail/mail-response';
import { AttachmentResponse } from '../../models/attachment/attachment-response';

@Component({
  selector: 'app-maildetail',
  standalone: true,
  imports: [CommonModule, SidebarComponent],
  templateUrl: './maildetail.html',
  styleUrl: './maildetail.css'
})
export class MailDetailPage implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private mailService = inject(MailService);
  private attachmentService = inject(AttachmentService);
  private composeDialogService = inject(ComposeDialogService);

  mail: MailResponse | null = null;
  errorMessage = '';
  folder: 'INBOX' | 'SENT' | '' = '';

  sender = '';
  toRecipients: string[] = [];
  ccRecipients: string[] = [];
  bccRecipients: string[] = [];
  formattedDate = '-';
  showReplyButton = false;

  ngOnInit(): void {
    this.folder = (this.route.snapshot.queryParamMap.get('folder') as 'INBOX' | 'SENT' | null) ?? '';

    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      this.errorMessage = 'Mail-ID fehlt.';
      return;
    }

    this.loadMail(id);
  }

  loadMail(id: string): void {
    this.errorMessage = '';

    this.mailService.getMailById(id).subscribe({
      next: (mail) => {
        this.mail = mail;
        this.sender = mail.fromAddress || mail.ownerEmail || 'Unbekannt';
        this.toRecipients = mail.recipients
          .filter((recipient) => recipient.type === 'TO')
          .map((recipient) => recipient.address);
        this.ccRecipients = mail.recipients
          .filter((recipient) => recipient.type === 'CC')
          .map((recipient) => recipient.address);
        this.bccRecipients = mail.recipients
          .filter((recipient) => recipient.type === 'BCC')
          .map((recipient) => recipient.address);
        this.formattedDate = this.formatDate(mail.sentAt || mail.createdAt);
        this.showReplyButton = this.folder === 'INBOX';
      },
      error: () => {
        this.errorMessage = 'Mail konnte nicht geladen werden.';
      }
    });
  }

  goBack(): void {
    if (this.folder === 'SENT') {
      this.router.navigate(['/sent']);
      return;
    }

    this.router.navigate(['/inbox']);
  }

  reply(): void {
    if (!this.mail) {
      return;
    }

    this.composeDialogService.openReply(this.mail);
  }

  downloadAttachment(attachment: AttachmentResponse): void {
    this.attachmentService.downloadAttachment(attachment.id).subscribe({
      next: (blob) => {
        const objectUrl = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = objectUrl;
        link.download = attachment.fileName;
        link.click();
        URL.revokeObjectURL(objectUrl);
      },
      error: () => {
        this.errorMessage = 'Anhang konnte nicht heruntergeladen werden.';
      }
    });
  }

  private formatDate(value: string | null): string {
    if (!value) {
      return '-';
    }

    return new Intl.DateTimeFormat('de-DE', {
      dateStyle: 'medium',
      timeStyle: 'short'
    }).format(new Date(value));
  }
}

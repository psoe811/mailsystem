import { MailRecipient } from './mail-recipient';
import { AttachmentResponse } from '../attachment/attachment-response';

export interface MailResponse {
  id: string;
  ownerId: string;
  ownerEmail: string;
  fromAddress: string | null;
  subject: string;
  content: string;
  recipients: MailRecipient[];
  status: string | null;
  source: string | null;
  createdAt: string | null;
  updatedAt: string | null;
  sentAt: string | null;
  attachments: AttachmentResponse[];
}

import { MailRecipient } from './mail-recipient';

export interface CreateMailRequest {
  subject: string;
  content: string;
  recipients: MailRecipient[];
}

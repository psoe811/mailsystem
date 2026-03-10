import { MailRecipient } from './mail-recipient';

export interface UpdateMailRequest {
  subject?: string;
  content?: string;
  recipients?: MailRecipient[];
}

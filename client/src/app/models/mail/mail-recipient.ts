export interface MailRecipient {
  address: string;
  type: 'TO' | 'CC' | 'BCC' | 'REPLY_TO';
}

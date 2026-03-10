import { MailResponse } from './mail-response';

export interface MailListResponse {
  items: MailResponse[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

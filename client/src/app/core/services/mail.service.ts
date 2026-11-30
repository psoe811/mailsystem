import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of, tap, forkJoin } from 'rxjs';

import { MailListResponse } from '../../models/mail/mail-list-response';
import { MailResponse } from '../../models/mail/mail-response';
import { CreateMailRequest } from '../../models/mail/create-mail-request';
import { UpdateMailRequest } from '../../models/mail/update-mail-request';

export type MailFolder = 'INBOX' | 'SENT' | 'DRAFTS';

@Injectable({
  providedIn: 'root'
})
export class MailService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = 'http://localhost:8080';

  private inboxCache: MailResponse[] | null = null;
  private sentCache: MailResponse[] | null = null;
  private draftsCache: MailResponse[] | null = null;

  private normalizeMails(items: MailResponse[] | null | undefined): MailResponse[] {
    const safeItems: MailResponse[] = Array.isArray(items) ? items : [];

    return safeItems.map((mail: MailResponse) => ({
      ...mail,
      attachments: Array.isArray(mail.attachments) ? mail.attachments : [],
      recipients: Array.isArray(mail.recipients) ? mail.recipients : []
    }));
  }

  private getFolderUrl(folder: MailFolder, page = 0, size = 20): string {
    return `${this.apiUrl}/mails?folder=${folder}&page=${page}&size=${size}`;
  }

  private getMailUrl(id: string): string {
    return `${this.apiUrl}/mails/${id}`;
  }

  private getCache(folder: MailFolder): MailResponse[] | null {
    switch (folder) {
      case 'INBOX':
        return this.inboxCache;
      case 'SENT':
        return this.sentCache;
      case 'DRAFTS':
        return this.draftsCache;
    }
  }

  private setCache(folder: MailFolder, mails: MailResponse[]): void {
    switch (folder) {
      case 'INBOX':
        this.inboxCache = mails;
        break;
      case 'SENT':
        this.sentCache = mails;
        break;
      case 'DRAFTS':
        this.draftsCache = mails;
        break;
    }
  }

  private buildCachedResponse(
    items: MailResponse[],
    page: number,
    size: number
  ): MailListResponse {
    return {
      items,
      page,
      size,
      totalItems: items.length,
      totalPages: 1
    };
  }

  private clearFolderCache(folder: MailFolder): void {
    switch (folder) {
      case 'INBOX':
        this.inboxCache = null;
        break;
      case 'SENT':
        this.sentCache = null;
        break;
      case 'DRAFTS':
        this.draftsCache = null;
        break;
    }
  }

  private withCacheInvalidation<T>(source$: Observable<T>): Observable<T> {
    return source$.pipe(
      tap(() => this.clearCache())
    );
  }

  clearCache(): void {
    this.inboxCache = null;
    this.sentCache = null;
    this.draftsCache = null;
  }

  getFolderMails(folder: MailFolder, page = 0, size = 20): Observable<MailListResponse> {
    return this.http
      .get<MailListResponse>(this.getFolderUrl(folder, page, size))
      .pipe(
        tap((response: MailListResponse) => {
          const normalized = this.normalizeMails(response?.items);
          this.setCache(folder, normalized);
        })
      );
  }

  getCachedFolderMails(folder: MailFolder): MailResponse[] {
    return this.getCache(folder) ?? [];
  }

  getInbox(page = 0, size = 20): Observable<MailListResponse> {
    return this.getFolderMails('INBOX', page, size);
  }

  getSent(page = 0, size = 20): Observable<MailListResponse> {
    return this.getFolderMails('SENT', page, size);
  }

  getDrafts(page = 0, size = 20): Observable<MailListResponse> {
    return this.getFolderMails('DRAFTS', page, size);
  }

  getInboxFromCacheOrLoad(page = 0, size = 20): Observable<MailListResponse> {
    const cached = this.getCache('INBOX');
    return cached !== null
      ? of(this.buildCachedResponse(cached, page, size))
      : this.getInbox(page, size);
  }

  getSentFromCacheOrLoad(page = 0, size = 20): Observable<MailListResponse> {
    const cached = this.getCache('SENT');
    return cached !== null
      ? of(this.buildCachedResponse(cached, page, size))
      : this.getSent(page, size);
  }

  getDraftsFromCacheOrLoad(page = 0, size = 20): Observable<MailListResponse> {
    const cached = this.getCache('DRAFTS');
    return cached !== null
      ? of(this.buildCachedResponse(cached, page, size))
      : this.getDrafts(page, size);
  }

  preloadAllFolders(): Observable<[MailListResponse, MailListResponse, MailListResponse]> {
    return forkJoin([
      this.getInbox(),
      this.getSent(),
      this.getDrafts()
    ]);
  }

  getMailById(id: string): Observable<MailResponse> {
    return this.http.get<MailResponse>(this.getMailUrl(id));
  }

  createMail(request: CreateMailRequest): Observable<MailResponse> {
    return this.withCacheInvalidation(
      this.http.post<MailResponse>(`${this.apiUrl}/mails`, request)
    );
  }

  updateMail(id: string, request: UpdateMailRequest): Observable<MailResponse> {
    return this.withCacheInvalidation(
      this.http.put<MailResponse>(this.getMailUrl(id), request)
    );
  }

  sendMail(id: string): Observable<MailResponse> {
    return this.withCacheInvalidation(
      this.http.post<MailResponse>(`${this.getMailUrl(id)}/transmission`, {})
    );
  }

  deleteMail(id: string): Observable<void> {
    return this.withCacheInvalidation(
      this.http.delete<void>(this.getMailUrl(id))
    );
  }


}

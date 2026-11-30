import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, forkJoin, of } from 'rxjs';
import { AttachmentResponse } from '../../models/attachment/attachment-response';

@Injectable({
  providedIn: 'root'
})
export class AttachmentService {
  private http = inject(HttpClient);
  private readonly apiUrl = 'http://localhost:8080';

  uploadAttachment(mailId: string, file: File): Observable<AttachmentResponse> {
    const formData = new FormData();
    formData.append('file', file);

    return this.http.post<AttachmentResponse>(
      `${this.apiUrl}/mails/${mailId}/attachments`,
      formData
    );
  }

  uploadAttachments(mailId: string, files: File[]): Observable<AttachmentResponse[]> {
    if (files.length === 0) {
      return of([]);
    }

    return forkJoin(files.map((file) => this.uploadAttachment(mailId, file)));
  }

  listAttachments(mailId: string): Observable<AttachmentResponse[]> {
    return this.http.get<AttachmentResponse[]>(`${this.apiUrl}/mails/${mailId}/attachments`);
  }

  deleteAttachment(attachmentId: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/attachments/${attachmentId}`);
  }

  getDownloadUrl(attachmentId: string): string {
    return `${this.apiUrl}/attachments/${attachmentId}`;
  }

  downloadAttachment(attachmentId: string) {
    return this.http.get(`${this.apiUrl}/attachments/${attachmentId}`, {
      responseType: 'blob'
    });
  }
}

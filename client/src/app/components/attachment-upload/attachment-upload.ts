import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-attachment-upload',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './attachment-upload.html',
  styleUrl: './attachment-upload.css'
})
export class AttachmentUploadComponent {
  @Input() files: File[] = [];
  @Output() filesChange = new EventEmitter<File[]>();

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const selectedFiles = Array.from(input.files ?? []);

    if (selectedFiles.length === 0) {
      return;
    }

    const merged = [...this.files, ...selectedFiles];
    this.filesChange.emit(merged);

    input.value = '';
  }

  removeFile(index: number): void {
    const updated = this.files.filter((_, i) => i !== index);
    this.filesChange.emit(updated);
  }

  formatSize(size: number): string {
    if (size < 1024) {
      return `${size} B`;
    }

    if (size < 1024 * 1024) {
      return `${(size / 1024).toFixed(1)} KB`;
    }

    return `${(size / (1024 * 1024)).toFixed(1)} MB`;
  }
}

import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-pagination-bar',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './pagination-bar.html',
  styleUrl: './pagination-bar.css'
})
export class PaginationBarComponent {
  @Input() page = 0;
  @Input() size = 20;
  @Input() totalPages = 0;
  @Input() totalItems = 0;
  @Input() loading = false;

  @Output() previous = new EventEmitter<void>();
  @Output() next = new EventEmitter<void>();

  getPageStart(): number {
    if (this.totalItems === 0) {
      return 0;
    }

    return this.page * this.size + 1;
  }

  getPageEnd(): number {
    return Math.min((this.page + 1) * this.size, this.totalItems);
  }

  onPrevious(): void {
    if (this.loading || this.page === 0) {
      return;
    }

    this.previous.emit();
  }

  onNext(): void {
    if (this.loading || this.page + 1 >= this.totalPages) {
      return;
    }

    this.next.emit();
  }
}

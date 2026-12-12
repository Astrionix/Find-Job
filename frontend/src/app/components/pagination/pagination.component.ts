import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

export interface PaginatedSlice<T> {
  items: T[];
  page: number;
  totalPages: number;
  offset: number;
}

/**
 * Slices a list for the requested 1-based page and pageSize (<= 0 means show all).
 */
export function paginateList<T>(items: T[], page: number, pageSize: number): PaginatedSlice<T> {
  if (!items || items.length === 0) {
    return { items: [], page: 1, totalPages: 1, offset: 0 };
  }
  if (!pageSize || pageSize <= 0) {
    return { items, page: 1, totalPages: 1, offset: 0 };
  }
  const totalPages = Math.max(1, Math.ceil(items.length / pageSize));
  const safePage = Math.min(Math.max(1, page), totalPages);
  const offset = (safePage - 1) * pageSize;
  return {
    items: items.slice(offset, offset + pageSize),
    page: safePage,
    totalPages,
    offset
  };
}

@Component({
  selector: 'app-pagination',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './pagination.component.html',
  styleUrl: './pagination.component.css'
})
export class PaginationComponent {
  @Input() totalItems = 0;
  @Input() pageSize = 50;
  @Input() currentPage = 1;
  @Input() pageSizeOptions: number[] = [25, 50, 100, 250];
  @Input() showAllOption = true;

  @Output() pageChange = new EventEmitter<number>();
  @Output() pageSizeChange = new EventEmitter<number>();

  get effectivePageSize(): number {
    return this.pageSize > 0 ? this.pageSize : Math.max(this.totalItems, 1);
  }

  get totalPages(): number {
    return Math.max(1, Math.ceil(this.totalItems / this.effectivePageSize));
  }

  get safePage(): number {
    return Math.min(Math.max(1, this.currentPage), this.totalPages);
  }

  get startItem(): number {
    if (this.totalItems === 0) return 0;
    return (this.safePage - 1) * this.effectivePageSize + 1;
  }

  get endItem(): number {
    if (this.totalItems === 0) return 0;
    if (this.pageSize <= 0) return this.totalItems;
    return Math.min(this.totalItems, this.safePage * this.effectivePageSize);
  }

  get visiblePages(): (number | '...')[] {
    const total = this.totalPages;
    const current = this.safePage;
    if (total <= 7) {
      return Array.from({ length: total }, (_, i) => i + 1);
    }

    const pages: (number | '...')[] = [1];
    const start = Math.max(2, current - 1);
    const end = Math.min(total - 1, current + 1);

    if (start > 2) pages.push('...');
    for (let p = start; p <= end; p++) {
      pages.push(p);
    }
    if (end < total - 1) pages.push('...');
    pages.push(total);
    return pages;
  }

  goToPage(page: number): void {
    const target = Math.min(Math.max(1, page), this.totalPages);
    if (target !== this.safePage) {
      this.pageChange.emit(target);
    }
  }

  onPageSizeChanged(value: string | number): void {
    const parsed = Number(value);
    this.pageSizeChange.emit(Number.isFinite(parsed) ? parsed : 50);
    this.pageChange.emit(1);
  }
}

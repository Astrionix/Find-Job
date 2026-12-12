import { Component, EventEmitter, OnInit, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EmailSendLog } from '../../models/email-system.models';
import { EmailApiService } from '../../services/email-api.service';
import { PaginationComponent, paginateList } from '../pagination/pagination.component';

@Component({
  selector: 'app-logs-tab',
  standalone: true,
  imports: [CommonModule, FormsModule, PaginationComponent],
  templateUrl: './logs-tab.component.html',
  styleUrl: './logs-tab.component.css'
})
export class LogsTabComponent implements OnInit {
  @Output() notify = new EventEmitter<{ success: boolean; message: string }>();
  @Output() dataChanged = new EventEmitter<void>();

  logs: EmailSendLog[] = [];
  selectedLog: EmailSendLog | null = null;
  loading = false;

  searchQuery = '';
  statusFilter = '';
  currentPage = 1;
  pageSize = 50;

  constructor(private api: EmailApiService) {}

  ngOnInit(): void {
    this.loadLogs();
  }

  loadLogs(): void {
    this.loading = true;
    this.api.getLogs().subscribe({
      next: (list) => {
        this.logs = list;
        this.currentPage = paginateList(this.filteredLogs, this.currentPage, this.pageSize).page;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.notify.emit({ success: false, message: 'Failed to load send logs.' });
      }
    });
  }

  get filteredLogs(): EmailSendLog[] {
    const q = this.searchQuery.trim().toLowerCase();
    return this.logs.filter((log) => {
      if (this.statusFilter && log.status !== this.statusFilter) {
        return false;
      }
      if (!q) return true;
      return (log.recipientEmail || '').toLowerCase().includes(q)
        || (log.recipientName || '').toLowerCase().includes(q)
        || (log.companyName || '').toLowerCase().includes(q)
        || (log.subject || '').toLowerCase().includes(q)
        || (log.status || '').toLowerCase().includes(q);
    });
  }

  get pagedLogs(): EmailSendLog[] {
    return paginateList(this.filteredLogs, this.currentPage, this.pageSize).items;
  }

  onFilterChange(): void {
    this.currentPage = 1;
  }

  clearLogs(): void {
    this.api.clearLogs().subscribe({
      next: (res) => {
        this.logs = [];
        this.selectedLog = null;
        this.currentPage = 1;
        this.notify.emit({ success: res.success, message: res.message });
        this.dataChanged.emit();
      }
    });
  }

  badgeClass(status: string): string {
    switch (status) {
      case 'SENT': return 'badge badge-sent';
      case 'SIMULATED': return 'badge badge-simulated';
      default: return 'badge badge-failed';
    }
  }
}

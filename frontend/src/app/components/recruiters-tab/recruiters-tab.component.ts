import { Component, EventEmitter, HostListener, Input, OnInit, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  BatchProgressResponse,
  ContactStatus,
  PdfImportResponse,
  RecruiterContact
} from '../../models/email-system.models';
import { AuthService } from '../../services/auth.service';
import { EmailApiService } from '../../services/email-api.service';
import { PaginationComponent, paginateList } from '../pagination/pagination.component';

@Component({
  selector: 'app-recruiters-tab',
  standalone: true,
  imports: [CommonModule, FormsModule, PaginationComponent],
  templateUrl: './recruiters-tab.component.html',
  styleUrl: './recruiters-tab.component.css'
})
export class RecruitersTabComponent implements OnInit {
  @Input() progress: BatchProgressResponse | null = null;
  @Input() dryRunMode = true;
  @Output() notify = new EventEmitter<{ success: boolean; message: string }>();
  @Output() dataChanged = new EventEmitter<void>();
  @Output() batchStarted = new EventEmitter<void>();

  recruiters: RecruiterContact[] = [];
  loading = false;

  rawBulkText = '';
  importing = false;

  pdfFolderFiles: string[] = [];
  selectedFolderPdf = '';
  pdfImporting = false;
  lastPdfSummary: PdfImportResponse | null = null;
  readonly pdfCategories = [
    { key: 'PAN_INDIA_JAVA_BACKEND', label: 'Pan India : Java Backend Developer', checked: true },
    { key: 'PAN_INDIA_FULLSTACK', label: 'Pan India : Fullstack developer (Java)', checked: true },
    { key: 'DELHI_NCR_JAVA_BACKEND', label: 'Delhi NCR Jobs : Java Backend Developer', checked: true },
    { key: 'DELHI_NCR_FULLSTACK', label: 'Delhi NCR Jobs : Fullstack developer (Java)', checked: true },
    { key: 'OTHERS_JAVA_BACKEND', label: 'Others : Java Backend Developer', checked: true },
    { key: 'OTHERS_FULLSTACK', label: 'Others : Fullstack developer (Java)', checked: true },
    { key: 'REMOTE_WFH_JAVA_BACKEND', label: 'Remote WFH : Java Backend Developer', checked: false },
    { key: 'REMOTE_WFH_FULLSTACK', label: 'Remote WFH : Fullstack developer (Java)', checked: false }
  ];

  filterStatus: ContactStatus | '' = '';
  filterLocation = '';
  filterDate = '';
  searchQuery = '';

  selectedIds = new Set<number>();
  editingId: number | null = null;
  editFirstName = '';
  editCompanyName = '';
  editLocation = '';
  editJobCategory = '';
  editDatewiseimport = '';
  editEmail = '';

  batchLimit: number | null = 50;
  delaySeconds = 3;

  currentPage = 1;
  pageSize = 50;

  sendConfirmOpen = false;
  loadingSendPreview = false;
  sendConfirmTitle = '';
  popupRecipients: RecruiterContact[] = [];
  popupCheckedIds = new Set<number>();
  popupSearchQuery = '';
  popupPage = 1;
  popupPageSize = 25;

  constructor(private api: EmailApiService, private auth: AuthService) {}

  ngOnInit(): void {
    this.loadRecruiters();
    this.loadPdfFolderFiles();
  }

  loadPdfFolderFiles(): void {
    this.api.getPdfFolderFiles().subscribe({
      next: (files) => {
        this.pdfFolderFiles = files;
        if (files.length > 0 && !this.selectedFolderPdf) {
          this.selectedFolderPdf = files[0];
        }
      }
    });
  }

  get selectedPdfCategoryKeys(): string[] {
    return this.pdfCategories.filter((c) => c.checked).map((c) => c.key);
  }

  onDailyPdfSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    const cats = this.selectedPdfCategoryKeys;
    if (cats.length === 0) {
      this.notify.emit({ success: false, message: 'Select at least one job category to extract.' });
      input.value = '';
      return;
    }
    this.pdfImporting = true;
    this.api.uploadDailyPdf(file, cats).subscribe({
      next: (res) => {
        this.pdfImporting = false;
        this.lastPdfSummary = res;
        input.value = '';
        this.notify.emit({
          success: true,
          message: `PDF "${res.fileName}": ${res.totalDetected} found, ${res.newlyAdded} added, ${res.duplicatesSkipped} duplicates, ${res.blockedSkipped} blocked.`
        });
        this.loadPdfFolderFiles();
        this.loadRecruiters();
        this.dataChanged.emit();
      },
      error: (err) => {
        this.pdfImporting = false;
        input.value = '';
        this.notify.emit({ success: false, message: err?.error?.message || 'PDF extraction failed.' });
      }
    });
  }

  onImportFolderPdf(): void {
    if (!this.selectedFolderPdf) return;
    const cats = this.selectedPdfCategoryKeys;
    if (cats.length === 0) {
      this.notify.emit({ success: false, message: 'Select at least one job category to extract.' });
      return;
    }
    this.pdfImporting = true;
    this.api.importPdfFromFolder(this.selectedFolderPdf, cats).subscribe({
      next: (res) => {
        this.pdfImporting = false;
        this.lastPdfSummary = res;
        this.notify.emit({
          success: true,
          message: `PDF "${res.fileName}": ${res.totalDetected} found, ${res.newlyAdded} added, ${res.duplicatesSkipped} duplicates, ${res.blockedSkipped} blocked.`
        });
        this.loadRecruiters();
        this.dataChanged.emit();
      },
      error: (err) => {
        this.pdfImporting = false;
        this.notify.emit({ success: false, message: err?.error?.message || 'Folder PDF import failed.' });
      }
    });
  }

  refreshCompanies(): void {
    this.api.refreshCompanies().subscribe({
      next: (res) => {
        this.notify.emit({ success: res.success, message: res.message });
        this.loadRecruiters();
        this.dataChanged.emit();
      }
    });
  }

  loadRecruiters(resetPage = false): void {
    if (resetPage) {
      this.currentPage = 1;
    }
    this.loading = true;
    this.api.getRecruiters(this.filterStatus, this.searchQuery, this.filterLocation, this.filterDate).subscribe({
      next: (list) => {
        this.recruiters = list;
        this.currentPage = paginateList(list, this.currentPage, this.pageSize).page;
        const validIds = new Set(list.map((r) => r.id));
        this.selectedIds.forEach((id) => {
          if (!validIds.has(id)) this.selectedIds.delete(id);
        });
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.notify.emit({ success: false, message: err?.error?.message || 'Failed to load recruiters.' });
      }
    });
  }

  get pagedRecruiters(): RecruiterContact[] {
    return paginateList(this.recruiters, this.currentPage, this.pageSize).items;
  }

  onBulkImport(): void {
    if (!this.rawBulkText.trim()) return;
    this.importing = true;
    this.api.bulkImport(this.rawBulkText).subscribe({
      next: (res) => {
        this.importing = false;
        this.rawBulkText = '';
        this.notify.emit({
          success: true,
          message: `Detected ${res.totalDetected} emails: added ${res.newlyAdded}, skipped ${res.duplicatesSkipped} duplicates, ${res.blockedSkipped || 0} blocked.`
        });
        this.loadRecruiters();
        this.dataChanged.emit();
      },
      error: (err) => {
        this.importing = false;
        this.notify.emit({ success: false, message: err?.error?.message || 'Import failed.' });
      }
    });
  }

  onFileUpload(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      this.rawBulkText = String(reader.result || '');
      input.value = '';
    };
    reader.readAsText(file);
  }

  onLoadSampleSheet(): void {
    this.importing = true;
    this.api.importSampleSheet().subscribe({
      next: (res) => {
        this.importing = false;
        this.notify.emit({
          success: true,
          message: `Sample sheet: ${res.totalDetected} detected, ${res.newlyAdded} added, ${res.duplicatesSkipped} already existed.`
        });
        this.loadRecruiters();
        this.dataChanged.emit();
      },
      error: () => {
        this.importing = false;
        this.notify.emit({ success: false, message: 'Failed to import sample list.' });
      }
    });
  }

  toggleSelection(id: number): void {
    if (this.selectedIds.has(id)) {
      this.selectedIds.delete(id);
    } else {
      this.selectedIds.add(id);
    }
  }

  toggleSelectAllVisible(checked: boolean): void {
    for (const r of this.pagedRecruiters) {
      if (checked) {
        this.selectedIds.add(r.id);
      } else {
        this.selectedIds.delete(r.id);
      }
    }
  }

  get allVisibleSelected(): boolean {
    const visible = this.pagedRecruiters;
    return visible.length > 0 && visible.every((r) => this.selectedIds.has(r.id));
  }

  startEdit(r: RecruiterContact): void {
    this.editingId = r.id;
    this.editFirstName = r.firstName || '';
    this.editCompanyName = r.companyName || '';
    this.editLocation = r.location || '';
    this.editJobCategory = r.jobCategory || '';
    this.editDatewiseimport = r.datewiseimport || '';
    this.editEmail = r.email || '';
  }

  cancelEdit(): void {
    this.editingId = null;
  }

  saveEdit(r: RecruiterContact): void {
    this.api.updateRecruiter(r.id, {
      email: this.editEmail,
      firstName: this.editFirstName,
      companyName: this.editCompanyName,
      location: this.editLocation,
      jobCategory: this.editJobCategory,
      datewiseimport: this.editDatewiseimport || undefined
    }).subscribe({
      next: (updated) => {
        const idx = this.recruiters.findIndex((item) => item.id === updated.id);
        if (idx >= 0) this.recruiters[idx] = updated;
        this.editingId = null;
        this.notify.emit({ success: true, message: `Updated ${updated.email}` });
      },
      error: (err) => {
        this.notify.emit({ success: false, message: err?.error?.message || 'Update failed.' });
      }
    });
  }

  deleteOne(r: RecruiterContact): void {
    this.api.deleteRecruiter(r.id).subscribe({
      next: () => {
        this.selectedIds.delete(r.id);
        this.loadRecruiters();
        this.dataChanged.emit();
      },
      error: () => this.notify.emit({ success: false, message: 'Delete failed.' })
    });
  }

  deleteSelected(): void {
    if (this.selectedIds.size === 0) return;
    const ids = Array.from(this.selectedIds);
    this.api.deleteSelected(ids).subscribe({
      next: (res) => {
        this.selectedIds.clear();
        this.notify.emit({ success: res.success, message: res.message });
        this.loadRecruiters();
        this.dataChanged.emit();
      },
      error: () => this.notify.emit({ success: false, message: 'Bulk delete failed.' })
    });
  }

  resetFailedToPending(): void {
    this.api.resetStatus('FAILED').subscribe({
      next: (res) => {
        this.notify.emit({ success: res.success, message: res.message });
        this.loadRecruiters();
        this.dataChanged.emit();
      }
    });
  }

  resetSentToPending(): void {
    this.api.resetStatus('SENT').subscribe({
      next: (res) => {
        this.notify.emit({ success: res.success, message: res.message });
        this.loadRecruiters();
        this.dataChanged.emit();
      }
    });
  }

  @HostListener('document:keydown.escape')
  onEscapeKey(): void {
    if (this.sendConfirmOpen) {
      this.closeSendConfirmPopup();
    }
  }

  sendSelected(): void {
    if (this.selectedIds.size === 0) return;
    const selected = this.recruiters.filter((r) => this.selectedIds.has(r.id));
    if (selected.length === 0) return;
    this.openSendConfirmPopup('Send Selected Contacts', selected);
  }

  get filteredPendingIds(): number[] {
    return this.recruiters.filter((r) => r.status === 'PENDING').map((r) => r.id);
  }

  sendFilteredPending(): void {
    const pending = this.recruiters.filter((r) => r.status === 'PENDING');
    if (pending.length === 0) return;
    const capped = this.batchLimit && this.batchLimit > 0 ? pending.slice(0, this.batchLimit) : pending;
    const label = this.filterLocation ? `Send ${this.filterLocation} Pending` : 'Send Filtered Pending';
    this.openSendConfirmPopup(label, capped);
  }

  sendAllPending(): void {
    this.loadingSendPreview = true;
    this.api.getRecruiters('PENDING').subscribe({
      next: (list) => {
        this.loadingSendPreview = false;
        const ordered = [...list].sort((a, b) => a.id - b.id);
        const capped = this.batchLimit && this.batchLimit > 0 ? ordered.slice(0, this.batchLimit) : ordered;
        if (capped.length === 0) {
          this.notify.emit({ success: false, message: 'No pending recruiter contacts to send.' });
          return;
        }
        this.openSendConfirmPopup('Send All Pending', capped);
      },
      error: (err) => {
        this.loadingSendPreview = false;
        this.notify.emit({ success: false, message: err?.error?.message || 'Failed to load pending email list.' });
      }
    });
  }

  openSendConfirmPopup(title: string, list: RecruiterContact[]): void {
    this.sendConfirmTitle = title;
    this.popupRecipients = list;
    this.popupSearchQuery = '';
    this.popupPage = 1;
    this.popupCheckedIds = new Set(
      list.filter((r) => !this.isNovelPatternsEmail(r.email)).map((r) => r.id)
    );
    this.sendConfirmOpen = true;
  }

  onPopupSearchChange(): void {
    this.popupPage = 1;
  }

  get pagedPopupRecipients(): RecruiterContact[] {
    return paginateList(this.filteredPopupRecipients, this.popupPage, this.popupPageSize).items;
  }

  get popupRowOffset(): number {
    return paginateList(this.filteredPopupRecipients, this.popupPage, this.popupPageSize).offset;
  }

  closeSendConfirmPopup(): void {
    this.sendConfirmOpen = false;
    this.popupSearchQuery = '';
  }

  isNovelPatternsEmail(email: string | null | undefined): boolean {
    if (!email) return true;
    const lower = email.trim().toLowerCase();
    const atIndex = lower.lastIndexOf('@');
    const domainPart = atIndex >= 0 ? lower.substring(atIndex + 1) : lower;
    if (domainPart.includes('novelpatterns.com')) {
      return true;
    }
    const companyDom = (this.auth.currentUser?.currentCompanyDomain || '').trim().toLowerCase();
    if (companyDom) {
      for (const rule of companyDom.split(/[,;\s]+/)) {
        const clean = rule.trim().replace(/^@/, '');
        if (clean && (domainPart === clean || domainPart.endsWith('.' + clean) || domainPart.includes(clean))) {
          return true;
        }
      }
    }
    return false;
  }

  get filteredPopupRecipients(): RecruiterContact[] {
    const q = this.popupSearchQuery.trim().toLowerCase();
    if (!q) return this.popupRecipients;
    return this.popupRecipients.filter((r) =>
      (r.email || '').toLowerCase().includes(q)
      || (r.firstName || '').toLowerCase().includes(q)
      || (r.companyName || '').toLowerCase().includes(q)
      || (r.location || '').toLowerCase().includes(q)
      || (r.jobCategory || '').toLowerCase().includes(q)
      || (r.datewiseimport || '').toLowerCase().includes(q)
      || (r.status || '').toLowerCase().includes(q)
    );
  }

  get activePopupSendIds(): number[] {
    return this.popupRecipients
      .filter((r) => this.popupCheckedIds.has(r.id) && !this.isNovelPatternsEmail(r.email))
      .map((r) => r.id);
  }

  get blockedPopupCount(): number {
    return this.popupRecipients.filter((r) => this.isNovelPatternsEmail(r.email)).length;
  }

  get allFilteredPopupChecked(): boolean {
    const selectable = this.filteredPopupRecipients.filter((r) => !this.isNovelPatternsEmail(r.email));
    return selectable.length > 0 && selectable.every((r) => this.popupCheckedIds.has(r.id));
  }

  togglePopupRecipient(r: RecruiterContact): void {
    if (this.isNovelPatternsEmail(r.email)) return;
    if (this.popupCheckedIds.has(r.id)) {
      this.popupCheckedIds.delete(r.id);
    } else {
      this.popupCheckedIds.add(r.id);
    }
  }

  toggleSelectAllFilteredPopup(checked: boolean): void {
    for (const r of this.filteredPopupRecipients) {
      if (this.isNovelPatternsEmail(r.email)) continue;
      if (checked) {
        this.popupCheckedIds.add(r.id);
      } else {
        this.popupCheckedIds.delete(r.id);
      }
    }
  }

  confirmAndSendBatch(): void {
    const ids = this.activePopupSendIds;
    if (ids.length === 0) return;
    this.sendConfirmOpen = false;
    this.popupSearchQuery = '';
    this.triggerBatch({
      recruiterIds: ids,
      sendAllPending: false,
      delayMs: Math.max(500, this.delaySeconds * 1000)
    });
  }

  private triggerBatch(req: {
    recruiterIds?: number[];
    sendAllPending: boolean;
    maxCount?: number | null;
    delayMs?: number | null;
  }): void {
    this.api.sendBatch(req).subscribe({
      next: (res) => {
        this.notify.emit({ success: res.success, message: res.message });
        this.batchStarted.emit();
      },
      error: (err) => {
        this.notify.emit({ success: false, message: err?.error?.message || 'Could not start batch.' });
      }
    });
  }

  badgeClass(status: ContactStatus): string {
    switch (status) {
      case 'SENT': return 'badge badge-sent';
      case 'FAILED': return 'badge badge-failed';
      case 'SKIPPED': return 'badge badge-skipped';
      default: return 'badge badge-pending';
    }
  }
}

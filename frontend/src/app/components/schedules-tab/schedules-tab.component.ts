import { Component, EventEmitter, Input, OnInit, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  MailSchedule,
  ScheduleRequestPayload,
  ScheduleTargetMode,
  ScheduleType
} from '../../models/email-system.models';
import { EmailApiService } from '../../services/email-api.service';
import { PaginationComponent, paginateList } from '../pagination/pagination.component';

@Component({
  selector: 'app-schedules-tab',
  standalone: true,
  imports: [CommonModule, FormsModule, PaginationComponent],
  templateUrl: './schedules-tab.component.html',
  styleUrl: './schedules-tab.component.css'
})
export class SchedulesTabComponent implements OnInit {
  @Input() dryRunMode = true;
  @Output() notify = new EventEmitter<{ success: boolean; message: string }>();
  @Output() dataChanged = new EventEmitter<void>();
  @Output() batchStarted = new EventEmitter<void>();

  schedules: MailSchedule[] = [];
  loading = false;
  saving = false;
  editingId: number | null = null;

  currentPage = 1;
  pageSize = 25;

  scheduleName = '';
  targetMode: ScheduleTargetMode = 'ALL_PENDING';
  locationFilter = '';
  jobCategoryFilter = '';
  datewiseimportFilter = '';
  maxCount = 50;
  delaySeconds = 3;
  scheduleType: ScheduleType = 'DAILY';
  oneTimeLocal = this.defaultDateTimeLocal();
  timeOfDay = '09:30';
  cronExpression = '0 30 9 * * MON-FRI';
  zoneId = 'Asia/Kolkata';
  dryRunChoice: 'INHERIT' | 'DRY_RUN' | 'LIVE' = 'INHERIT';
  enabled = true;

  readonly weekDays = [
    { key: 'MON', label: 'Mon', checked: true },
    { key: 'TUE', label: 'Tue', checked: true },
    { key: 'WED', label: 'Wed', checked: true },
    { key: 'THU', label: 'Thu', checked: true },
    { key: 'FRI', label: 'Fri', checked: true },
    { key: 'SAT', label: 'Sat', checked: false },
    { key: 'SUN', label: 'Sun', checked: false }
  ];

  constructor(private api: EmailApiService) {}

  ngOnInit(): void {
    this.loadSchedules();
  }

  loadSchedules(): void {
    this.loading = true;
    this.api.getSchedules().subscribe({
      next: (list) => {
        this.schedules = list;
        this.currentPage = paginateList(list, this.currentPage, this.pageSize).page;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.notify.emit({ success: false, message: err?.error?.message || 'Failed to load mail schedules.' });
      }
    });
  }

  get pagedSchedules(): MailSchedule[] {
    return paginateList(this.schedules, this.currentPage, this.pageSize).items;
  }

  saveSchedule(): void {
    if (!this.scheduleName.trim()) {
      this.notify.emit({ success: false, message: 'Schedule name is required.' });
      return;
    }

    const days = this.weekDays.filter((d) => d.checked).map((d) => d.key).join(',');
    const scheduledAtIso = this.scheduleType === 'ONE_TIME' && this.oneTimeLocal
      ? new Date(this.oneTimeLocal).toISOString()
      : null;

    const dryRunOverride = this.dryRunChoice === 'INHERIT'
      ? null
      : this.dryRunChoice === 'DRY_RUN';

    const payload: ScheduleRequestPayload = {
      scheduleName: this.scheduleName.trim(),
      targetMode: this.targetMode,
      locationFilter: this.locationFilter.trim(),
      jobCategoryFilter: this.jobCategoryFilter.trim(),
      datewiseimportFilter: this.datewiseimportFilter ? this.datewiseimportFilter : null,
      selectedRecruiterIds: [],
      maxCount: this.maxCount > 0 ? this.maxCount : 50,
      delayMs: Math.max(500, this.delaySeconds * 1000),
      scheduleType: this.scheduleType,
      scheduledAt: scheduledAtIso,
      timeOfDay: this.timeOfDay,
      daysOfWeek: days || 'MON,TUE,WED,THU,FRI',
      cronExpression: this.cronExpression.trim(),
      zoneId: this.zoneId.trim() || 'Asia/Kolkata',
      dryRunOverride,
      enabled: this.enabled
    };

    this.saving = true;
    const req$ = this.editingId
      ? this.api.updateSchedule(this.editingId, payload)
      : this.api.createSchedule(payload);

    req$.subscribe({
      next: (saved) => {
        this.saving = false;
        this.notify.emit({
          success: true,
          message: this.editingId
            ? `Updated schedule "${saved.scheduleName}".`
            : `Scheduled "${saved.scheduleName}".`
        });
        this.resetForm();
        this.loadSchedules();
      },
      error: (err) => {
        this.saving = false;
        this.notify.emit({ success: false, message: err?.error?.message || 'Could not save schedule.' });
      }
    });
  }

  startEdit(s: MailSchedule): void {
    this.editingId = s.id;
    this.scheduleName = s.scheduleName;
    this.targetMode = s.targetMode;
    this.locationFilter = s.locationFilter || '';
    this.jobCategoryFilter = s.jobCategoryFilter || '';
    this.datewiseimportFilter = s.datewiseimportFilter || '';
    this.maxCount = s.maxCount || 50;
    this.delaySeconds = Math.max(1, Math.round((s.delayMs || 3000) / 1000));
    this.scheduleType = s.scheduleType;
    this.timeOfDay = s.timeOfDay || '09:30';
    this.cronExpression = s.cronExpression || '0 30 9 * * MON-FRI';
    this.zoneId = s.zoneId || 'Asia/Kolkata';
    this.enabled = s.enabled;
    this.dryRunChoice = s.dryRunOverride === null || s.dryRunOverride === undefined
      ? 'INHERIT'
      : (s.dryRunOverride ? 'DRY_RUN' : 'LIVE');
    if (s.scheduledAt) {
      this.oneTimeLocal = this.toLocalDateTimeInput(s.scheduledAt);
    }
    const daySet = new Set((s.daysOfWeek || '').split(',').map((d) => d.trim().toUpperCase()));
    this.weekDays.forEach((d) => (d.checked = daySet.has(d.key)));
  }

  resetForm(): void {
    this.editingId = null;
    this.scheduleName = '';
    this.targetMode = 'ALL_PENDING';
    this.locationFilter = '';
    this.jobCategoryFilter = '';
    this.datewiseimportFilter = '';
    this.maxCount = 50;
    this.delaySeconds = 3;
    this.scheduleType = 'DAILY';
    this.oneTimeLocal = this.defaultDateTimeLocal();
    this.timeOfDay = '09:30';
    this.cronExpression = '0 30 9 * * MON-FRI';
    this.zoneId = 'Asia/Kolkata';
    this.dryRunChoice = 'INHERIT';
    this.enabled = true;
    this.weekDays.forEach((d) => (d.checked = !['SAT', 'SUN'].includes(d.key)));
  }

  toggleEnabled(s: MailSchedule): void {
    this.api.toggleSchedule(s.id, !s.enabled).subscribe({
      next: (updated) => {
        this.notify.emit({
          success: true,
          message: `${updated.scheduleName}: ${updated.enabled ? 'Activated' : 'Paused'}.`
        });
        this.loadSchedules();
      },
      error: (err) => {
        this.notify.emit({ success: false, message: err?.error?.message || 'Failed to update schedule.' });
      }
    });
  }

  runNow(s: MailSchedule): void {
    this.api.runScheduleNow(s.id).subscribe({
      next: (res) => {
        this.notify.emit(res);
        if (res.success) {
          this.batchStarted.emit();
        }
        this.loadSchedules();
      },
      error: (err) => {
        this.notify.emit({ success: false, message: err?.error?.message || 'Could not trigger schedule.' });
      }
    });
  }

  deleteSchedule(s: MailSchedule): void {
    this.api.deleteSchedule(s.id).subscribe({
      next: (res) => {
        this.notify.emit(res);
        if (this.editingId === s.id) this.resetForm();
        this.loadSchedules();
      },
      error: (err) => {
        this.notify.emit({ success: false, message: err?.error?.message || 'Delete failed.' });
      }
    });
  }

  statusBadge(status: string): string {
    switch (status) {
      case 'ACTIVE': return 'badge badge-sent';
      case 'COMPLETED': return 'badge badge-simulated';
      case 'FAILED': return 'badge badge-failed';
      case 'RUNNING': return 'badge badge-pending';
      default: return 'badge badge-skipped';
    }
  }

  private defaultDateTimeLocal(): string {
    const d = new Date(Date.now() + 15 * 60 * 1000);
    return this.toLocalDateTimeInput(d.toISOString());
  }

  private toLocalDateTimeInput(iso: string): string {
    const d = new Date(iso);
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
  }
}

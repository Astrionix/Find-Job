import { Component, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Subscription, interval } from 'rxjs';
import {
  BatchProgressResponse,
  DashboardStats,
  SmtpSettings
} from './models/email-system.models';
import { AuthService } from './services/auth.service';
import { EmailApiService } from './services/email-api.service';
import { RecruitersTabComponent } from './components/recruiters-tab/recruiters-tab.component';
import { ComposerTabComponent } from './components/composer-tab/composer-tab.component';
import { LogsTabComponent } from './components/logs-tab/logs-tab.component';
import { SettingsTabComponent } from './components/settings-tab/settings-tab.component';
import { SchedulesTabComponent } from './components/schedules-tab/schedules-tab.component';
import { AdminUsersTabComponent } from './components/admin-users-tab/admin-users-tab.component';
import { LoginComponent } from './components/login/login.component';

type ActiveTab = 'recruiters' | 'composer' | 'schedules' | 'logs' | 'settings' | 'admin';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    CommonModule,
    LoginComponent,
    RecruitersTabComponent,
    ComposerTabComponent,
    SchedulesTabComponent,
    LogsTabComponent,
    SettingsTabComponent,
    AdminUsersTabComponent
  ],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit, OnDestroy {
  @ViewChild(RecruitersTabComponent) recruitersTab?: RecruitersTabComponent;
  @ViewChild(LogsTabComponent) logsTab?: LogsTabComponent;
  @ViewChild(SchedulesTabComponent) schedulesTab?: SchedulesTabComponent;
  @ViewChild(AdminUsersTabComponent) adminUsersTab?: AdminUsersTabComponent;

  activeTab: ActiveTab = 'recruiters';
  stats: DashboardStats = {
    totalContacts: 0,
    pendingContacts: 0,
    sentContacts: 0,
    failedContacts: 0,
    skippedContacts: 0,
    totalLogs: 0
  };
  progress: BatchProgressResponse | null = null;
  dryRunMode = true;

  toast: { success: boolean; message: string } | null = null;
  private toastTimer?: ReturnType<typeof setTimeout>;
  private pollSub?: Subscription;
  private authSub?: Subscription;

  constructor(private api: EmailApiService, public auth: AuthService) {}

  ngOnInit(): void {
    this.authSub = this.auth.currentUser$.subscribe((user) => {
      if (user) {
        this.loadAuthenticatedDashboard();
      } else {
        this.stopPolling();
        this.activeTab = 'recruiters';
      }
    });
    if (this.auth.isLoggedIn) {
      this.auth.refreshMe().subscribe({ error: () => {} });
    }
  }

  ngOnDestroy(): void {
    this.stopPolling();
    this.authSub?.unsubscribe();
    if (this.toastTimer) clearTimeout(this.toastTimer);
  }

  onLoggedIn(): void {
    this.activeTab = 'recruiters';
  }

  logout(): void {
    this.stopPolling();
    this.auth.logout();
    this.stats = {
      totalContacts: 0,
      pendingContacts: 0,
      sentContacts: 0,
      failedContacts: 0,
      skippedContacts: 0,
      totalLogs: 0
    };
    this.progress = null;
    this.dryRunMode = true;
    this.toast = null;
  }

  private loadAuthenticatedDashboard(): void {
    this.refreshStats();
    this.loadSmtpMode();
    this.fetchProgress();
  }

  switchTab(tab: ActiveTab): void {
    this.activeTab = tab;
    if (tab === 'logs') {
      this.logsTab?.loadLogs();
    } else if (tab === 'recruiters') {
      this.recruitersTab?.loadRecruiters();
    } else if (tab === 'schedules') {
      this.schedulesTab?.loadSchedules();
    } else if (tab === 'admin') {
      this.adminUsersTab?.loadUsers();
    }
  }

  refreshStats(): void {
    if (!this.auth.isLoggedIn) return;
    this.api.getStats().subscribe({
      next: (s) => (this.stats = s)
    });
  }

  loadSmtpMode(): void {
    if (!this.auth.isLoggedIn) return;
    this.api.getSmtpSettings().subscribe({
      next: (s) => (this.dryRunMode = s.dryRunMode)
    });
  }

  onSettingsUpdated(settings: SmtpSettings): void {
    this.dryRunMode = settings.dryRunMode;
  }

  onBatchStarted(): void {
    this.startPolling();
  }

  cancelBatch(): void {
    this.api.cancelBatch().subscribe({
      next: (res) => this.showToast(res)
    });
  }

  showToast(evt: { success: boolean; message: string }): void {
    this.toast = evt;
    if (this.toastTimer) clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(() => {
      this.toast = null;
    }, 5500);
  }

  get progressPercent(): number {
    if (!this.progress || !this.progress.total) return 0;
    return Math.round((this.progress.processed / this.progress.total) * 100);
  }

  private fetchProgress(): void {
    if (!this.auth.isLoggedIn) return;
    this.api.getProgress().subscribe({
      next: (p) => {
        this.progress = p;
        if (p.running) {
          this.startPolling();
        }
      }
    });
  }

  private startPolling(): void {
    if (this.pollSub) return;
    this.pollSub = interval(1000).subscribe(() => {
      if (!this.auth.isLoggedIn) {
        this.stopPolling();
        return;
      }
      this.api.getProgress().subscribe({
        next: (p) => {
          this.progress = p;
          if (!p.running) {
            this.stopPolling();
            this.refreshStats();
            this.recruitersTab?.loadRecruiters();
            this.logsTab?.loadLogs();
            this.schedulesTab?.loadSchedules();
            if (p.lastMessage) {
              this.showToast({ success: p.failedCount === 0, message: p.lastMessage });
            }
          }
        }
      });
    });
  }

  private stopPolling(): void {
    this.pollSub?.unsubscribe();
    this.pollSub = undefined;
  }
}

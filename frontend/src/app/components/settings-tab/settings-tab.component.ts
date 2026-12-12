import { Component, EventEmitter, OnInit, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { SmtpSettings } from '../../models/email-system.models';
import { AuthService } from '../../services/auth.service';
import { EmailApiService } from '../../services/email-api.service';

@Component({
  selector: 'app-settings-tab',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './settings-tab.component.html',
  styleUrl: './settings-tab.component.css'
})
export class SettingsTabComponent implements OnInit {
  @Output() notify = new EventEmitter<{ success: boolean; message: string }>();
  @Output() settingsUpdated = new EventEmitter<SmtpSettings>();

  settings: SmtpSettings = {
    host: 'smtp.gmail.com',
    port: 587,
    username: '',
    password: '',
    hasPassword: false,
    senderDisplayName: '',
    startTlsEnabled: true,
    sslEnabled: false,
    dryRunMode: true,
    delayBetweenEmailsMs: 3000,
    blockedDomains: 'novelpatterns.com'
  };

  fullName = '';
  currentCompany = '';
  currentCompanyDomain = '';
  newPassword = '';
  savingProfile = false;

  saving = false;
  testing = false;

  constructor(private api: EmailApiService, public auth: AuthService) {}

  ngOnInit(): void {
    this.loadSettings();
    const u = this.auth.currentUser;
    if (u) {
      this.fullName = u.fullName || '';
      this.currentCompany = u.currentCompany || '';
      this.currentCompanyDomain = u.currentCompanyDomain || '';
    }
  }

  saveProfile(): void {
    this.savingProfile = true;
    this.auth.updateOwnProfile({
      fullName: this.fullName,
      currentCompany: this.currentCompany,
      currentCompanyDomain: this.currentCompanyDomain,
      newPassword: this.newPassword || undefined
    }).subscribe({
      next: () => {
        this.savingProfile = false;
        this.newPassword = '';
        this.loadSettings();
        this.notify.emit({ success: true, message: 'Account & current company protection saved.' });
      },
      error: (err) => {
        this.savingProfile = false;
        this.notify.emit({ success: false, message: err?.error?.message || 'Failed to save profile.' });
      }
    });
  }

  loadSettings(): void {
    this.api.getSmtpSettings().subscribe({
      next: (s) => (this.settings = s),
      error: () => this.notify.emit({ success: false, message: 'Failed to load SMTP settings.' })
    });
  }

  save(): void {
    this.saving = true;
    this.api.saveSmtpSettings(this.settings).subscribe({
      next: (saved) => {
        this.settings = saved;
        this.saving = false;
        this.settingsUpdated.emit(saved);
        this.notify.emit({ success: true, message: 'SMTP settings saved.' });
      },
      error: (err) => {
        this.saving = false;
        this.notify.emit({ success: false, message: err?.error?.message || 'Failed to save settings.' });
      }
    });
  }

  testConnection(): void {
    this.testing = true;
    this.api.testSmtpConnection().subscribe({
      next: (res) => {
        this.testing = false;
        this.notify.emit({ success: res.success, message: res.message });
      },
      error: (err) => {
        this.testing = false;
        this.notify.emit({ success: false, message: err?.error?.message || 'Connection test failed.' });
      }
    });
  }

  applyGmailPreset(): void {
    this.settings.host = 'smtp.gmail.com';
    this.settings.port = 587;
    this.settings.startTlsEnabled = true;
    this.settings.sslEnabled = false;
  }
}

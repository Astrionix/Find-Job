import { Component, EventEmitter, Input, OnInit, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  EmailTemplateConfig,
  PreviewResponse,
  ResumeInfoResponse
} from '../../models/email-system.models';
import { EmailApiService } from '../../services/email-api.service';

@Component({
  selector: 'app-composer-tab',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './composer-tab.component.html',
  styleUrl: './composer-tab.component.css'
})
export class ComposerTabComponent implements OnInit {
  @Input() dryRunMode = true;
  @Output() notify = new EventEmitter<{ success: boolean; message: string }>();
  @Output() openSettings = new EventEmitter<void>();

  template: EmailTemplateConfig = {
    subjectTemplate: '',
    bodyTemplate: '',
    targetRole: 'Java Developer',
    yearsExperience: '4 years',
    senderName: 'Rajesh Kumar Chaudhari',
    senderPhone: '+91-8503042474',
    senderEmail: 'rajeshkumar76249@gmail.com',
    attachResume: true
  };

  resumeInfo: ResumeInfoResponse | null = null;
  preview: PreviewResponse | null = null;

  sampleFirstName = 'Shubham';
  sampleCompanyName = 'I-qode.com';
  testRecipientEmail = 'rajeshkumar76249@gmail.com';

  saving = false;
  sendingTest = false;
  uploadingResume = false;

  readonly placeholders = [
    '{{name}}',
    '{{company}}',
    '{{companyPhrase}}',
    '{{role}}',
    '{{experience}}',
    '{{senderName}}',
    '{{senderPhone}}',
    '{{senderEmail}}'
  ];

  constructor(private api: EmailApiService) {}

  ngOnInit(): void {
    this.loadTemplate();
    this.loadResumeInfo();
  }

  loadTemplate(): void {
    this.api.getTemplate().subscribe({
      next: (cfg) => {
        this.template = cfg;
        this.refreshPreview();
      },
      error: () => this.notify.emit({ success: false, message: 'Failed to load email template.' })
    });
  }

  loadResumeInfo(): void {
    this.api.getResumeInfo().subscribe({
      next: (info) => (this.resumeInfo = info)
    });
  }

  refreshPreview(): void {
    this.api.previewTemplate({
      firstName: this.sampleFirstName,
      companyName: this.sampleCompanyName,
      email: 'shubham@i-qode.com',
      subjectTemplate: this.template.subjectTemplate,
      bodyTemplate: this.template.bodyTemplate,
      targetRole: this.template.targetRole,
      yearsExperience: this.template.yearsExperience,
      senderName: this.template.senderName,
      senderPhone: this.template.senderPhone,
      senderEmail: this.template.senderEmail
    }).subscribe({
      next: (res) => (this.preview = res)
    });
  }

  saveTemplate(): void {
    this.saving = true;
    this.api.saveTemplate(this.template).subscribe({
      next: (saved) => {
        this.template = saved;
        this.saving = false;
        this.refreshPreview();
        this.notify.emit({ success: true, message: 'Email template saved.' });
      },
      error: (err) => {
        this.saving = false;
        this.notify.emit({ success: false, message: err?.error?.message || 'Failed to save template.' });
      }
    });
  }

  resetToDefault(): void {
    this.api.resetTemplate().subscribe({
      next: (cfg) => {
        this.template = cfg;
        this.refreshPreview();
        this.notify.emit({ success: true, message: 'Template reset to default Java Developer format.' });
      }
    });
  }

  onResumeSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    this.uploadingResume = true;
    this.api.uploadResume(file).subscribe({
      next: (info) => {
        this.resumeInfo = info;
        this.uploadingResume = false;
        input.value = '';
        this.notify.emit({ success: true, message: `Resume uploaded: ${info.fileName}` });
      },
      error: (err) => {
        this.uploadingResume = false;
        this.notify.emit({ success: false, message: err?.error?.message || 'Resume upload failed.' });
      }
    });
  }

  sendTestEmail(): void {
    if (!this.testRecipientEmail.trim()) return;
    this.sendingTest = true;
    this.api.sendTestEmail(
      this.testRecipientEmail.trim(),
      this.sampleFirstName,
      this.sampleCompanyName
    ).subscribe({
      next: (res) => {
        this.sendingTest = false;
        this.notify.emit({ success: res.success, message: res.message });
      },
      error: (err) => {
        this.sendingTest = false;
        this.notify.emit({ success: false, message: err?.error?.message || 'Failed to send test email.' });
      }
    });
  }

  formatBytes(bytes: number): string {
    if (!bytes) return '0 B';
    if (bytes < 1024) return `${bytes} B`;
    return `${(bytes / 1024).toFixed(1)} KB`;
  }
}

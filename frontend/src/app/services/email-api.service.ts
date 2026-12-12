import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  ActionStatusResponse,
  AdminUserRequest,
  BatchProgressResponse,
  BulkImportResponse,
  ContactStatus,
  DashboardStats,
  EmailSendLog,
  EmailTemplateConfig,
  MailSchedule,
  PdfImportResponse,
  PreviewRequest,
  PreviewResponse,
  RecruiterContact,
  ResumeInfoResponse,
  ScheduleRequestPayload,
  SendBatchRequest,
  SmtpSettings,
  UserProfile
} from '../models/email-system.models';

@Injectable({
  providedIn: 'root'
})
export class EmailApiService {
  private readonly baseUrl = '/api';

  constructor(private http: HttpClient) {}

  // Recruiters
  getRecruiters(
    status?: ContactStatus | '',
    query?: string,
    location?: string,
    datewiseimport?: string
  ): Observable<RecruiterContact[]> {
    let params = new HttpParams();
    if (status) params = params.set('status', status);
    if (location && location.trim()) params = params.set('location', location.trim());
    if (datewiseimport && datewiseimport.trim()) params = params.set('datewiseimport', datewiseimport.trim());
    if (query && query.trim()) params = params.set('query', query.trim());
    return this.http.get<RecruiterContact[]>(`${this.baseUrl}/recruiters`, { params });
  }

  bulkImport(rawText: string): Observable<BulkImportResponse> {
    return this.http.post<BulkImportResponse>(`${this.baseUrl}/recruiters/bulk-import`, { rawText });
  }

  importSampleSheet(): Observable<BulkImportResponse> {
    return this.http.post<BulkImportResponse>(`${this.baseUrl}/recruiters/import-sample`, {});
  }

  updateRecruiter(id: number, patch: Partial<RecruiterContact>): Observable<RecruiterContact> {
    return this.http.put<RecruiterContact>(`${this.baseUrl}/recruiters/${id}`, patch);
  }

  resetStatus(fromStatus: ContactStatus): Observable<ActionStatusResponse> {
    return this.http.post<ActionStatusResponse>(`${this.baseUrl}/recruiters/reset-status`, null, {
      params: new HttpParams().set('fromStatus', fromStatus)
    });
  }

  deleteRecruiter(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/recruiters/${id}`);
  }

  deleteSelected(ids: number[]): Observable<ActionStatusResponse> {
    return this.http.post<ActionStatusResponse>(`${this.baseUrl}/recruiters/delete-selected`, ids);
  }

  refreshCompanies(): Observable<ActionStatusResponse> {
    return this.http.post<ActionStatusResponse>(`${this.baseUrl}/recruiters/refresh-companies`, {});
  }

  // Daily Jobs PDF Import
  getPdfFolderFiles(): Observable<string[]> {
    return this.http.get<string[]>(`${this.baseUrl}/pdf-import/folder-files`);
  }

  uploadDailyPdf(file: File, categories: string[]): Observable<PdfImportResponse> {
    const formData = new FormData();
    formData.append('file', file);
    categories.forEach((c) => formData.append('categories', c));
    return this.http.post<PdfImportResponse>(`${this.baseUrl}/pdf-import/upload`, formData);
  }

  importPdfFromFolder(fileName: string, categories: string[]): Observable<PdfImportResponse> {
    return this.http.post<PdfImportResponse>(`${this.baseUrl}/pdf-import/from-folder`, {
      fileName,
      categories
    });
  }

  // Template
  getTemplate(): Observable<EmailTemplateConfig> {
    return this.http.get<EmailTemplateConfig>(`${this.baseUrl}/template`);
  }

  saveTemplate(config: EmailTemplateConfig): Observable<EmailTemplateConfig> {
    return this.http.put<EmailTemplateConfig>(`${this.baseUrl}/template`, config);
  }

  resetTemplate(): Observable<EmailTemplateConfig> {
    return this.http.post<EmailTemplateConfig>(`${this.baseUrl}/template/reset`, {});
  }

  previewTemplate(req: PreviewRequest): Observable<PreviewResponse> {
    return this.http.post<PreviewResponse>(`${this.baseUrl}/template/preview`, req);
  }

  // Resume
  getResumeInfo(): Observable<ResumeInfoResponse> {
    return this.http.get<ResumeInfoResponse>(`${this.baseUrl}/resume`);
  }

  uploadResume(file: File): Observable<ResumeInfoResponse> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<ResumeInfoResponse>(`${this.baseUrl}/resume/upload`, formData);
  }

  // SMTP
  getSmtpSettings(): Observable<SmtpSettings> {
    return this.http.get<SmtpSettings>(`${this.baseUrl}/smtp`);
  }

  saveSmtpSettings(settings: SmtpSettings): Observable<SmtpSettings> {
    return this.http.put<SmtpSettings>(`${this.baseUrl}/smtp`, settings);
  }

  testSmtpConnection(): Observable<ActionStatusResponse> {
    return this.http.post<ActionStatusResponse>(`${this.baseUrl}/smtp/test-connection`, {});
  }

  // Campaign & Logs
  getStats(): Observable<DashboardStats> {
    return this.http.get<DashboardStats>(`${this.baseUrl}/campaign/stats`);
  }

  sendBatch(req: SendBatchRequest): Observable<ActionStatusResponse> {
    return this.http.post<ActionStatusResponse>(`${this.baseUrl}/campaign/send-batch`, req);
  }

  sendTestEmail(testRecipientEmail: string, sampleFirstName: string, sampleCompanyName: string): Observable<ActionStatusResponse> {
    return this.http.post<ActionStatusResponse>(`${this.baseUrl}/campaign/send-test`, {
      testRecipientEmail,
      sampleFirstName,
      sampleCompanyName
    });
  }

  getProgress(): Observable<BatchProgressResponse> {
    return this.http.get<BatchProgressResponse>(`${this.baseUrl}/campaign/progress`);
  }

  cancelBatch(): Observable<ActionStatusResponse> {
    return this.http.post<ActionStatusResponse>(`${this.baseUrl}/campaign/cancel`, {});
  }

  getLogs(): Observable<EmailSendLog[]> {
    return this.http.get<EmailSendLog[]>(`${this.baseUrl}/campaign/logs`);
  }

  clearLogs(): Observable<ActionStatusResponse> {
    return this.http.delete<ActionStatusResponse>(`${this.baseUrl}/campaign/logs`);
  }

  // Mail Schedules
  getSchedules(): Observable<MailSchedule[]> {
    return this.http.get<MailSchedule[]>(`${this.baseUrl}/schedules`);
  }

  createSchedule(payload: ScheduleRequestPayload): Observable<MailSchedule> {
    return this.http.post<MailSchedule>(`${this.baseUrl}/schedules`, payload);
  }

  updateSchedule(id: number, payload: ScheduleRequestPayload): Observable<MailSchedule> {
    return this.http.put<MailSchedule>(`${this.baseUrl}/schedules/${id}`, payload);
  }

  toggleSchedule(id: number, enabled: boolean): Observable<MailSchedule> {
    return this.http.post<MailSchedule>(`${this.baseUrl}/schedules/${id}/toggle`, null, {
      params: new HttpParams().set('enabled', String(enabled))
    });
  }

  runScheduleNow(id: number): Observable<ActionStatusResponse> {
    return this.http.post<ActionStatusResponse>(`${this.baseUrl}/schedules/${id}/run-now`, {});
  }

  deleteSchedule(id: number): Observable<ActionStatusResponse> {
    return this.http.delete<ActionStatusResponse>(`${this.baseUrl}/schedules/${id}`);
  }

  // Admin User Management
  getAdminUsers(): Observable<UserProfile[]> {
    return this.http.get<UserProfile[]>(`${this.baseUrl}/admin/users`);
  }

  createAdminUser(payload: AdminUserRequest): Observable<UserProfile> {
    return this.http.post<UserProfile>(`${this.baseUrl}/admin/users`, payload);
  }

  updateAdminUser(id: number, payload: AdminUserRequest): Observable<UserProfile> {
    return this.http.put<UserProfile>(`${this.baseUrl}/admin/users/${id}`, payload);
  }

  suspendAdminUser(id: number): Observable<UserProfile> {
    return this.http.post<UserProfile>(`${this.baseUrl}/admin/users/${id}/suspend`, {});
  }

  activateAdminUser(id: number): Observable<UserProfile> {
    return this.http.post<UserProfile>(`${this.baseUrl}/admin/users/${id}/activate`, {});
  }

  deleteAdminUser(id: number): Observable<ActionStatusResponse> {
    return this.http.delete<ActionStatusResponse>(`${this.baseUrl}/admin/users/${id}`);
  }
}

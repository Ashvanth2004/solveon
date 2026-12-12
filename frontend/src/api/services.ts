import { apiClient } from './client';
import {
  AdminStatsDto,
  ApiResponse,
  AttachmentDto,
  AuthResponse,
  CategoryDto,
  ChatMessageDto,
  CommentDto,
  ContextType,
  DashboardDto,
  DomainDto,
  LeaderboardEntryDto,
  NotificationDto,
  PagedResponse,
  ProblemDifficulty,
  ProblemDto,
  ProblemStatus,
  ReportDto,
  ReportStatus,
  ReportTargetType,
  SimilarProblemDto,
  SolutionDto,
  UserProfile,
  UserSummary,
} from '@/types';

export const authApi = {
  register: async (payload: {
    username: string;
    email: string;
    password: string;
    fullName?: string;
    skills?: string;
  }) => {
    const { data } = await apiClient.post<ApiResponse<AuthResponse>>('/auth/register', payload);
    return data.data;
  },
  login: async (payload: { identifier: string; password: string }) => {
    const { data } = await apiClient.post<ApiResponse<AuthResponse>>('/auth/login', payload);
    return data.data;
  },
  me: async () => {
    const { data } = await apiClient.get<ApiResponse<UserProfile>>('/auth/me');
    return data.data;
  },
  guest: async () => {
    const { data } = await apiClient.post<ApiResponse<AuthResponse>>('/auth/guest');
    return data.data;
  },
  logout: async () => {
    await apiClient.post('/auth/logout');
  },
};

export interface PhoneEntryDto {
  id: number;
  phoneNumber: string;
  displayName?: string;
  syncedToSheet: boolean;
  sheetSyncStatus?: string;
  lastSeenAt: string;
}

export interface GoogleSheetStatusDto {
  configured: boolean;
  webhookUrl: string;
  spreadsheetUrl: string;
  recentNumbers: PhoneEntryDto[];
}

export interface PhoneAuthResult {
  auth: AuthResponse;
  phoneNumber: string;
  syncedToSheet: boolean;
  sheetSyncStatus: string;
}

export const phoneAuthApi = {
  enterPhone: async (phoneNumber: string, displayName?: string) => {
    const { data } = await apiClient.post<ApiResponse<PhoneAuthResult>>('/auth/phone', {
      phoneNumber,
      displayName,
    });
    return data.data;
  },
  getStatus: async () => {
    const { data } = await apiClient.get<ApiResponse<GoogleSheetStatusDto>>('/auth/phone/status');
    return data.data;
  },
  updateConfig: async (webhookUrl: string, spreadsheetUrl: string) => {
    const { data } = await apiClient.put<ApiResponse<GoogleSheetStatusDto>>('/auth/phone/config', {
      webhookUrl,
      spreadsheetUrl,
    });
    return data.data;
  },
  exportCsvUrl: `${import.meta.env.VITE_API_URL || '/api'}/auth/phone/export.csv`,
};

export interface WebSourceDto {
  title: string;
  url: string;
  snippet: string;
  provider: string;
}

export const aiApi = {
  chat: async (message: string, domainSlug?: string, searchWeb = true) => {
    const { data } = await apiClient.post<
      ApiResponse<{
        reply: string;
        domainSlug: string;
        modelUsed: string;
        webAnalyzedCount: number;
        sources: WebSourceDto[];
        timestamp: string;
      }>
    >('/ai/chat', { message, domainSlug, searchWeb });
    return data.data;
  },
};

export const userApi = {
  getProfile: async (username: string) => {
    const { data } = await apiClient.get<ApiResponse<UserProfile>>(`/users/profile/${username}`);
    return data.data;
  },
  updateProfile: async (payload: {
    fullName?: string;
    bio?: string;
    avatarUrl?: string;
    skills?: string[];
  }) => {
    const { data } = await apiClient.put<ApiResponse<UserProfile>>('/users/me/profile', payload);
    return data.data;
  },
  updateSettings: async (payload: {
    themePreference?: string;
    notifySolutions?: boolean;
    notifyComments?: boolean;
    notifyMessages?: boolean;
    notifyUpvotes?: boolean;
    primaryDomainSlug?: string;
    aiAutoTriage?: boolean;
  }) => {
    const { data } = await apiClient.put<ApiResponse<UserProfile>>('/users/me/settings', payload);
    return data.data;
  },
  changePassword: async (payload: { currentPassword: string; newPassword: string }) => {
    await apiClient.put('/users/me/password', payload);
  },
  getLeaderboard: async (
    period: 'weekly' | 'all-time' = 'all-time',
    domain?: string,
    limit = 20
  ) => {
    const { data } = await apiClient.get<ApiResponse<LeaderboardEntryDto[]>>('/leaderboard', {
      params: { period, ...(domain && domain !== 'all' ? { domain } : {}), limit },
    });
    return data.data;
  },
};

export const dashboardApi = {
  getDashboard: async (domain?: string) => {
    const { data } = await apiClient.get<ApiResponse<DashboardDto>>('/dashboard', {
      params: domain && domain !== 'all' ? { domain } : {},
    });
    return data.data;
  },
};

export const problemApi = {
  list: async (params: {
    q?: string;
    language?: string;
    categoryId?: number | string;
    domain?: string;
    tag?: string;
    difficulty?: ProblemDifficulty | '';
    status?: ProblemStatus | '';
    sort?: string;
    page?: number;
    size?: number;
  }) => {
    const cleanParams = Object.fromEntries(
      Object.entries(params).filter(([, v]) => v !== '' && v !== undefined && v !== null && v !== 'all')
    );
    const { data } = await apiClient.get<ApiResponse<PagedResponse<ProblemDto>>>('/problems', {
      params: cleanParams,
    });
    return data.data;
  },
  findSimilar: async (q: string, domain?: string, limit = 5) => {
    const { data } = await apiClient.get<ApiResponse<SimilarProblemDto[]>>('/problems/similar', {
      params: { q, ...(domain && domain !== 'all' ? { domain } : {}), limit },
    });
    return data.data;
  },
  myProblems: async (page = 0, size = 12) => {
    const { data } = await apiClient.get<ApiResponse<PagedResponse<ProblemDto>>>('/problems/my', {
      params: { page, size },
    });
    return data.data;
  },
  getById: async (id: number | string, incrementView = true) => {
    const { data } = await apiClient.get<ApiResponse<ProblemDto>>(`/problems/${id}`, {
      params: { incrementView },
    });
    return data.data;
  },
  create: async (payload: {
    title: string;
    description: string;
    codeSnippet?: string;
    programmingLanguage?: string;
    contextType?: ContextType;
    domainSlug?: string;
    difficulty: ProblemDifficulty;
    categoryId?: number;
    tags: string[];
    isUrgent: boolean;
    attachmentIds?: number[];
    triggerAiTriage?: boolean;
  }) => {
    const { data } = await apiClient.post<ApiResponse<ProblemDto>>('/problems', payload);
    return data.data;
  },
  triggerAiTriage: async (id: number | string) => {
    const { data } = await apiClient.post<ApiResponse<SolutionDto>>(`/problems/${id}/ai-triage`);
    return data.data;
  },
  update: async (
    id: number | string,
    payload: {
      title?: string;
      description?: string;
      codeSnippet?: string;
      programmingLanguage?: string;
      contextType?: ContextType;
      domainSlug?: string;
      difficulty?: ProblemDifficulty;
      status?: ProblemStatus;
      categoryId?: number;
      tags?: string[];
      isUrgent?: boolean;
    }
  ) => {
    const { data } = await apiClient.put<ApiResponse<ProblemDto>>(`/problems/${id}`, payload);
    return data.data;
  },
  remove: async (id: number | string) => {
    await apiClient.delete(`/problems/${id}`);
  },
  getCategories: async () => {
    const { data } = await apiClient.get<ApiResponse<CategoryDto[]>>('/categories');
    return data.data;
  },
  getDomains: async () => {
    const { data } = await apiClient.get<ApiResponse<DomainDto[]>>('/domains');
    return data.data;
  },
  getTags: async () => {
    const { data } = await apiClient.get<ApiResponse<string[]>>('/tags');
    return data.data;
  },
  uploadAttachment: async (file: File) => {
    const formData = new FormData();
    formData.append('file', file);
    const { data } = await apiClient.post<ApiResponse<AttachmentDto>>('/attachments/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data.data;
  },
};

export const solutionApi = {
  listForProblem: async (problemId: number | string) => {
    const { data } = await apiClient.get<ApiResponse<SolutionDto[]>>(`/problems/${problemId}/solutions`);
    return data.data;
  },
  mySolutions: async (page = 0, size = 12) => {
    const { data } = await apiClient.get<ApiResponse<PagedResponse<SolutionDto>>>('/solutions/my', {
      params: { page, size },
    });
    return data.data;
  },
  create: async (
    problemId: number | string,
    payload: { content: string; codeSnippet?: string; programmingLanguage?: string }
  ) => {
    const { data } = await apiClient.post<ApiResponse<SolutionDto>>(
      `/problems/${problemId}/solutions`,
      payload
    );
    return data.data;
  },
  update: async (
    solutionId: number,
    payload: { content: string; codeSnippet?: string; programmingLanguage?: string }
  ) => {
    const { data } = await apiClient.put<ApiResponse<SolutionDto>>(`/solutions/${solutionId}`, payload);
    return data.data;
  },
  remove: async (solutionId: number) => {
    await apiClient.delete(`/solutions/${solutionId}`);
  },
  toggleVote: async (solutionId: number) => {
    const { data } = await apiClient.post<ApiResponse<SolutionDto>>(`/solutions/${solutionId}/vote`);
    return data.data;
  },
  accept: async (solutionId: number) => {
    const { data } = await apiClient.post<ApiResponse<SolutionDto>>(`/solutions/${solutionId}/accept`);
    return data.data;
  },
  verifyAiDraft: async (solutionId: number) => {
    const { data } = await apiClient.post<ApiResponse<SolutionDto>>(`/solutions/${solutionId}/verify`);
    return data.data;
  },
  listProblemComments: async (problemId: number | string) => {
    const { data } = await apiClient.get<ApiResponse<CommentDto[]>>(`/problems/${problemId}/comments`);
    return data.data;
  },
  addProblemComment: async (problemId: number | string, content: string) => {
    const { data } = await apiClient.post<ApiResponse<CommentDto>>(`/problems/${problemId}/comments`, {
      content,
    });
    return data.data;
  },
  addSolutionComment: async (solutionId: number, content: string) => {
    const { data } = await apiClient.post<ApiResponse<CommentDto>>(`/solutions/${solutionId}/comments`, {
      content,
    });
    return data.data;
  },
};

export const discussionApi = {
  getMessages: async (problemId: number | string) => {
    const { data } = await apiClient.get<ApiResponse<ChatMessageDto[]>>(
      `/problems/${problemId}/messages`
    );
    return data.data;
  },
  getPresence: async (problemId: number | string) => {
    const { data } = await apiClient.get<ApiResponse<UserSummary[]>>(
      `/problems/${problemId}/presence`
    );
    return data.data;
  },
};

export const notificationApi = {
  list: async (page = 0, size = 20) => {
    const { data } = await apiClient.get<ApiResponse<PagedResponse<NotificationDto>>>('/notifications', {
      params: { page, size },
    });
    return data.data;
  },
  unreadCount: async () => {
    const { data } = await apiClient.get<ApiResponse<{ count: number }>>('/notifications/unread-count');
    return data.data.count;
  },
  markRead: async (id: number) => {
    await apiClient.patch(`/notifications/${id}/read`);
  },
  markAllRead: async () => {
    await apiClient.patch('/notifications/read-all');
  },
};

export const reportApi = {
  create: async (payload: {
    targetType: ReportTargetType;
    targetId: number;
    reason: string;
    details?: string;
  }) => {
    const { data } = await apiClient.post<ApiResponse<ReportDto>>('/reports', payload);
    return data.data;
  },
};

export const adminApi = {
  getStats: async () => {
    const { data } = await apiClient.get<ApiResponse<AdminStatsDto>>('/admin/stats');
    return data.data;
  },
  listUsers: async (q = '', page = 0, size = 15) => {
    const { data } = await apiClient.get<ApiResponse<PagedResponse<UserProfile>>>('/admin/users', {
      params: { q, page, size },
    });
    return data.data;
  },
  toggleSuspend: async (userId: number, suspended: boolean, reason?: string) => {
    const { data } = await apiClient.patch<ApiResponse<UserProfile>>(`/admin/users/${userId}/suspend`, {
      suspended,
      reason,
    });
    return data.data;
  },
  listReports: async (status?: ReportStatus | '', page = 0, size = 15) => {
    const { data } = await apiClient.get<ApiResponse<PagedResponse<ReportDto>>>('/admin/reports', {
      params: status ? { status, page, size } : { page, size },
    });
    return data.data;
  },
  resolveReport: async (reportId: number, status: ReportStatus, resolutionNotes?: string) => {
    const { data } = await apiClient.patch<ApiResponse<ReportDto>>(`/admin/reports/${reportId}`, {
      status,
      resolutionNotes,
    });
    return data.data;
  },
  deleteProblem: async (problemId: number) => {
    await apiClient.delete(`/admin/problems/${problemId}`);
  },
};

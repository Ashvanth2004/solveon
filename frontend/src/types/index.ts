export type RoleName = 'ROLE_USER' | 'ROLE_DOMAIN_EXPERT' | 'ROLE_ADMIN';

export type ProblemDifficulty = 'EASY' | 'MEDIUM' | 'HARD' | 'EXPERT';
export type ProblemStatus = 'OPEN' | 'AI_DRAFTED' | 'IN_PROGRESS' | 'SOLVED' | 'CLOSED';
export type ContextType = 'CODE' | 'FORMULA' | 'DATA_TABLE' | 'SCENARIO';
export type SolutionAuthorType = 'HUMAN' | 'AI_AGENT';
export type NotificationType =
  | 'NEW_SOLUTION'
  | 'NEW_COMMENT'
  | 'NEW_MESSAGE'
  | 'ACCEPTED_SOLUTION'
  | 'UPVOTE'
  | 'AI_DRAFT_READY'
  | 'AI_MENTION'
  | 'SYSTEM';
export type ReportStatus = 'PENDING' | 'REVIEWED' | 'RESOLVED' | 'DISMISSED';
export type ReportTargetType = 'PROBLEM' | 'SOLUTION' | 'USER' | 'AI_GUARDRAIL';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  errors?: Record<string, string>;
  timestamp: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface UserSummary {
  id: number;
  username: string;
  fullName?: string;
  avatarUrl?: string;
  reputationPoints: number;
  skills?: string[];
}

export interface UserProfile {
  id: number;
  username: string;
  email?: string;
  fullName?: string;
  bio?: string;
  avatarUrl?: string;
  skills: string[];
  reputationPoints: number;
  roles: string[];
  isSuspended: boolean;
  themePreference: string;
  notifySolutions: boolean;
  notifyComments: boolean;
  notifyMessages: boolean;
  notifyUpvotes: boolean;
  primaryDomainSlug?: string;
  aiAutoTriage?: boolean;
  problemsPostedCount: number;
  problemsSolvedCount: number;
  solutionsSubmittedCount: number;
  acceptedSolutionsCount: number;
  aiVerifiedCount?: number;
  createdAt: string;
  recentContributions: ReputationTransactionDto[];
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresIn: number;
  user: UserProfile;
}

export interface CategoryDto {
  id: number;
  name: string;
  slug: string;
  description?: string;
  icon?: string;
  color?: string;
  problemCount?: number;
}

export interface DomainDto {
  id: number;
  slug: string;
  name: string;
  shortLabel: string;
  description?: string;
  icon?: string;
  color?: string;
  problemCount?: number;
}

export interface SimilarProblemDto {
  id: number;
  title: string;
  status: ProblemStatus;
  domainLabel: string;
  solutionCount: number;
  similarityScore: number;
}

export interface AttachmentDto {
  id: number;
  fileName: string;
  contentType: string;
  fileSize: number;
  url: string;
  createdAt: string;
}

export interface ProblemDto {
  id: number;
  title: string;
  slug: string;
  description: string;
  codeSnippet?: string;
  programmingLanguage?: string;
  contextType?: ContextType;
  aiTriageSummary?: string;
  difficulty: ProblemDifficulty;
  status: ProblemStatus;
  isUrgent: boolean;
  viewCount: number;
  solutionCount: number;
  acceptedSolutionId?: number;
  author: UserSummary;
  category?: CategoryDto;
  domain?: DomainDto;
  tags: string[];
  attachments: AttachmentDto[];
  createdAt: string;
  updatedAt: string;
}

export interface CommentDto {
  id: number;
  problemId?: number;
  solutionId?: number;
  author: UserSummary;
  content: string;
  createdAt: string;
  updatedAt: string;
}

export interface SolutionDto {
  id: number;
  problemId: number;
  problemTitle?: string;
  author: UserSummary;
  authorType?: SolutionAuthorType;
  isAiVerified?: boolean;
  verifiedByUsername?: string;
  content: string;
  codeSnippet?: string;
  programmingLanguage?: string;
  upvoteCount: number;
  isAccepted: boolean;
  upvotedByCurrentUser: boolean;
  comments: CommentDto[];
  createdAt: string;
  updatedAt: string;
}

export interface ChatMessageDto {
  id?: number;
  problemId: number;
  senderId: number;
  senderUsername: string;
  senderAvatarUrl?: string;
  content: string;
  messageType: 'CHAT' | 'JOIN' | 'LEAVE' | 'SYSTEM' | 'AI_RESPONSE';
  createdAt: string;
}

export interface PresenceEventDto {
  problemId: number;
  onlineUsers: UserSummary[];
  eventType: 'JOIN' | 'LEAVE' | 'SYNC';
  username?: string;
}

export interface NotificationDto {
  id: number;
  type: NotificationType;
  title: string;
  message: string;
  linkUrl?: string;
  referenceId?: number;
  isRead: boolean;
  actorUsername?: string;
  actorAvatarUrl?: string;
  createdAt: string;
}

export interface ReputationTransactionDto {
  id: number;
  points: number;
  reason: string;
  sourceType: string;
  sourceId: number;
  description?: string;
  createdAt: string;
}

export interface LeaderboardEntryDto {
  rank: number;
  user: UserSummary;
  points: number;
  acceptedSolutionsCount: number;
  solutionsCount: number;
}

export interface DashboardDto {
  totalProblems: number;
  activeDiscussions: number;
  solvedProblems: number;
  unansweredProblems: number;
  aiAssistedProblems: number;
  humanSolvedProblems: number;
  domains: DomainDto[];
  trendingProblems: ProblemDto[];
  recentProblems: ProblemDto[];
  recommendedProblems: ProblemDto[];
  popularCategories: CategoryDto[];
  activeContributors: UserSummary[];
}

export interface ReportDto {
  id: number;
  reporterUsername: string;
  targetType: ReportTargetType;
  targetId: number;
  reason: string;
  details?: string;
  status: ReportStatus;
  resolutionNotes?: string;
  resolvedByUsername?: string;
  resolvedAt?: string;
  createdAt: string;
}

export interface AdminStatsDto {
  totalUsers: number;
  activeUsers: number;
  suspendedUsers: number;
  totalProblems: number;
  solvedProblems: number;
  totalSolutions: number;
  pendingReports: number;
}

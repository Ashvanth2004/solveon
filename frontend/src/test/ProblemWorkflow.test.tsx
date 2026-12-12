import React from 'react';
import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { ThemeProvider } from '@/contexts/ThemeContext';
import { ToastProvider } from '@/contexts/ToastContext';
import { AuthProvider } from '@/contexts/AuthContext';
import { LandingPage } from '@/pages/LandingPage';
import { ExploreProblemsPage } from '@/pages/ExploreProblemsPage';
import { CreateProblemPage } from '@/pages/CreateProblemPage';
import { ProblemDetailsPage } from '@/pages/ProblemDetailsPage';
import { NotificationsPage } from '@/pages/NotificationsPage';
import { ProblemCard } from '@/components/problems/ProblemCard';
import { authApi, notificationApi, problemApi, solutionApi } from '@/api/services';
import { ProblemDto, SolutionDto, UserProfile } from '@/types';

vi.mock('@/api/services', () => ({
  authApi: {
    me: vi.fn(),
  },
  problemApi: {
    getCategories: vi.fn().mockResolvedValue([]),
    getDomains: vi.fn().mockResolvedValue([]),
    findSimilar: vi.fn().mockResolvedValue([]),
    list: vi.fn(),
    getById: vi.fn(),
    create: vi.fn(),
  },
  solutionApi: {
    listForProblem: vi.fn(),
    listProblemComments: vi.fn(),
    toggleVote: vi.fn(),
    accept: vi.fn(),
    create: vi.fn(),
  },
  notificationApi: {
    list: vi.fn(),
    markRead: vi.fn(),
    markAllRead: vi.fn(),
  },
  reportApi: {
    create: vi.fn(),
  },
  discussionApi: {
    getMessages: vi.fn().mockResolvedValue([]),
    getPresence: vi.fn().mockResolvedValue([]),
  },
  aiApi: {
    chat: vi.fn().mockResolvedValue({
      reply: 'Test AI response',
      domainSlug: 'tech',
      modelUsed: 'solveon-local-ai',
      timestamp: new Date().toISOString(),
    }),
  },
}));

const sampleProblem: ProblemDto = {
  id: 1,
  title: 'Fix Spring Boot WebSocket CORS Issue',
  slug: 'fix-spring-boot-websocket-cors',
  description: 'SockJS handshake returns 403 when allowed origins are configured.',
  programmingLanguage: 'Java',
  difficulty: 'MEDIUM',
  status: 'OPEN',
  isUrgent: true,
  viewCount: 42,
  solutionCount: 1,
  author: {
    id: 5,
    username: 'alex_dev',
    reputationPoints: 35,
  },
  category: {
    id: 1,
    name: 'Backend & APIs',
    slug: 'backend-apis',
  },
  tags: ['java', 'websocket'],
  attachments: [],
  createdAt: new Date().toISOString(),
  updatedAt: new Date().toISOString(),
};

const ownerProfile: UserProfile = {
  id: 5,
  username: 'alex_dev',
  email: 'alex@solveon.dev',
  skills: ['Java'],
  reputationPoints: 35,
  roles: ['ROLE_USER'],
  isSuspended: false,
  themePreference: 'dark',
  notifySolutions: true,
  notifyComments: true,
  notifyMessages: true,
  notifyUpvotes: true,
  problemsPostedCount: 1,
  problemsSolvedCount: 0,
  solutionsSubmittedCount: 0,
  acceptedSolutionsCount: 0,
  createdAt: new Date().toISOString(),
  recentContributions: [],
};

const sampleSolution: SolutionDto = {
  id: 11,
  problemId: 1,
  author: { id: 8, username: 'priya_sys', reputationPoints: 20 },
  content: 'Use setAllowedOriginPatterns in StompEndpointRegistry.',
  codeSnippet: 'registry.addEndpoint("/ws").setAllowedOriginPatterns("*").withSockJS();',
  programmingLanguage: 'Java',
  upvoteCount: 3,
  upvotedByCurrentUser: false,
  isAccepted: false,
  comments: [],
  createdAt: new Date().toISOString(),
  updatedAt: new Date().toISOString(),
};

function renderInApp(initialPath: string, element: React.ReactElement, routePath: string) {
  return render(
    <MemoryRouter initialEntries={[initialPath]}>
      <ThemeProvider>
        <ToastProvider>
          <AuthProvider>
            <Routes>
              <Route path={routePath} element={element} />
            </Routes>
          </AuthProvider>
        </ToastProvider>
      </ThemeProvider>
    </MemoryRouter>
  );
}

describe('UI Components & Community Workflows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  it('renders LandingPage branding and tagline', () => {
    render(
      <MemoryRouter>
        <ThemeProvider>
          <LandingPage />
        </ThemeProvider>
      </MemoryRouter>
    );
    expect(screen.getByRole('link', { name: 'SOLVEON' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 1, name: /Any Domain\. Any Problem\./i })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /explore open problems/i })).toBeInTheDocument();
  });

  it('renders ProblemCard metadata, urgent badge, and tags', () => {
    render(
      <MemoryRouter>
        <ProblemCard problem={sampleProblem} />
      </MemoryRouter>
    );
    expect(screen.getByText('Fix Spring Boot WebSocket CORS Issue')).toBeInTheDocument();
    expect(screen.getByText('Urgent')).toBeInTheDocument();
    expect(screen.getByText('#websocket')).toBeInTheDocument();
    expect(screen.getByText('alex_dev')).toBeInTheDocument();
  });

  it('queries backend problems API from ExploreProblemsPage and resets filters cleanly', async () => {
    const user = userEvent.setup();
    vi.mocked(problemApi.list).mockResolvedValue({
      content: [sampleProblem],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
      last: true,
    });

    renderInApp('/explore', <ExploreProblemsPage />, '/explore');

    expect(await screen.findByText('Fix Spring Boot WebSocket CORS Issue')).toBeInTheDocument();

    const searchInput = screen.getByPlaceholderText(/search by problem title/i);
    await user.type(searchInput, 'WebSocket');
    await user.click(screen.getByRole('button', { name: /search/i }));

    await waitFor(() => {
      expect(problemApi.list).toHaveBeenCalledWith(
        expect.objectContaining({ q: 'WebSocket' })
      );
    });

    await user.click(screen.getByRole('button', { name: /reset/i }));
    await waitFor(() => {
      expect(problemApi.list).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 0, sort: 'newest' })
      );
    });
  });

  it('validates CreateProblemPage required title and description lengths', async () => {
    const user = userEvent.setup();
    localStorage.setItem('solveon_token', 'fake-jwt');
    vi.mocked(authApi.me).mockResolvedValue(ownerProfile);

    renderInApp('/problems/new', <CreateProblemPage />, '/problems/new');

    await user.click(await screen.findByRole('button', { name: /publish problem/i }));

    expect(await screen.findByText(/title must be at least 5 characters/i)).toBeInTheDocument();
    expect(screen.getByText(/description must be at least 20 characters/i)).toBeInTheDocument();
    expect(problemApi.create).not.toHaveBeenCalled();
  });

  it('allows problem owner to upvote and accept a solution on ProblemDetailsPage', async () => {
    const user = userEvent.setup();
    localStorage.setItem('solveon_token', 'fake-jwt');
    vi.mocked(authApi.me).mockResolvedValue(ownerProfile);
    vi.mocked(problemApi.getById).mockResolvedValue(sampleProblem);
    vi.mocked(solutionApi.listForProblem).mockResolvedValue([sampleSolution]);
    vi.mocked(solutionApi.listProblemComments).mockResolvedValue([]);
    vi.mocked(solutionApi.toggleVote).mockResolvedValue({
      ...sampleSolution,
      upvoteCount: 4,
      upvotedByCurrentUser: true,
    });
    vi.mocked(solutionApi.accept).mockResolvedValue({
      ...sampleSolution,
      isAccepted: true,
    });

    renderInApp('/problems/1', <ProblemDetailsPage />, '/problems/:id');

    expect(await screen.findByText('Fix Spring Boot WebSocket CORS Issue')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /upvote \(3\)/i }));
    expect(await screen.findByRole('button', { name: /upvote \(4\)/i })).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /accept solution/i }));
    await waitFor(() => {
      expect(solutionApi.accept).toHaveBeenCalledWith(11);
    });
  });

  it('marks notifications as read on NotificationsPage', async () => {
    const user = userEvent.setup();
    localStorage.setItem('solveon_token', 'fake-jwt');
    vi.mocked(authApi.me).mockResolvedValue(ownerProfile);
    vi.mocked(notificationApi.list).mockResolvedValue({
      content: [
        {
          id: 77,
          type: 'NEW_SOLUTION',
          title: 'New solution submitted',
          message: 'priya_sys proposed a solution',
          isRead: false,
          createdAt: new Date().toISOString(),
        },
      ],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
      last: true,
    });
    vi.mocked(notificationApi.markRead).mockResolvedValue();

    renderInApp('/notifications', <NotificationsPage />, '/notifications');

    expect(await screen.findByText('New solution submitted')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /mark read/i }));
    await waitFor(() => {
      expect(notificationApi.markRead).toHaveBeenCalledWith(77);
    });
  });
});

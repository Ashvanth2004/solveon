import React from 'react';
import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { ThemeProvider } from '@/contexts/ThemeContext';
import { ToastProvider } from '@/contexts/ToastContext';
import { AuthProvider } from '@/contexts/AuthContext';
import { LoginPage } from '@/pages/LoginPage';
import { RegisterPage } from '@/pages/RegisterPage';
import { authApi } from '@/api/services';

vi.mock('@/api/services', () => ({
  authApi: {
    login: vi.fn(),
    register: vi.fn(),
    me: vi.fn(),
    logout: vi.fn(),
  },
}));

function renderWithProviders(ui: React.ReactElement) {
  return render(
    <MemoryRouter>
      <ThemeProvider>
        <ToastProvider>
          <AuthProvider>{ui}</AuthProvider>
        </ToastProvider>
      </ThemeProvider>
    </MemoryRouter>
  );
}

describe('Auth Forms & Validation', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  it('shows validation errors on empty Login form submit', async () => {
    const user = userEvent.setup();
    renderWithProviders(<LoginPage />);

    await user.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findByText(/username or email is required/i)).toBeInTheDocument();
    expect(screen.getByText(/password is required/i)).toBeInTheDocument();
    expect(authApi.login).not.toHaveBeenCalled();
  });

  it('validates password mismatch and email format on Register form', async () => {
    const user = userEvent.setup();
    renderWithProviders(<RegisterPage />);

    await user.type(screen.getByLabelText(/username/i), 'tester1');
    await user.type(screen.getByLabelText(/email address/i), 'not-an-email');
    await user.type(screen.getByLabelText(/^password$/i), 'Secret123!');
    await user.type(screen.getByLabelText(/confirm password/i), 'Different123!');
    await user.click(screen.getByRole('button', { name: /create free account/i }));

    expect(await screen.findByText(/please enter a valid email address/i)).toBeInTheDocument();
    expect(screen.getByText(/passwords do not match/i)).toBeInTheDocument();
    expect(authApi.register).not.toHaveBeenCalled();
  });

  it('submits valid login credentials via authApi', async () => {
    const user = userEvent.setup();
    vi.mocked(authApi.login).mockResolvedValue({
      token: 'jwt-token',
      tokenType: 'Bearer',
      expiresIn: 3600000,
      user: {
        id: 1,
        username: 'alex_dev',
        email: 'alex@solveon.dev',
        skills: ['Java'],
        reputationPoints: 10,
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
      },
    });

    renderWithProviders(<LoginPage />);
    await user.type(screen.getByLabelText(/username or email/i), 'alex_dev');
    await user.type(screen.getByLabelText(/^password$/i), 'Solveon123!');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => {
      expect(authApi.login).toHaveBeenCalledWith({
        identifier: 'alex_dev',
        password: 'Solveon123!',
      });
    });
  });
});

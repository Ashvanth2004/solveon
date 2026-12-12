import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { ThemeProvider } from '@/contexts/ThemeContext';
import { ToastProvider } from '@/contexts/ToastContext';
import { AuthProvider } from '@/contexts/AuthContext';
import { ProtectedRoute } from '@/components/auth/ProtectedRoute';
import { AppLayout } from '@/components/layout/AppLayout';
import { LandingPage } from '@/pages/LandingPage';
import { LoginPage } from '@/pages/LoginPage';
import { RegisterPage } from '@/pages/RegisterPage';
import { DashboardPage } from '@/pages/DashboardPage';
import { ExploreProblemsPage } from '@/pages/ExploreProblemsPage';
import { CreateProblemPage } from '@/pages/CreateProblemPage';
import { ProblemDetailsPage } from '@/pages/ProblemDetailsPage';
import { LiveDiscussionPage } from '@/pages/LiveDiscussionPage';
import { MyProblemsPage } from '@/pages/MyProblemsPage';
import { MySolutionsPage } from '@/pages/MySolutionsPage';
import { NotificationsPage } from '@/pages/NotificationsPage';
import { UserProfilePage } from '@/pages/UserProfilePage';
import { EditProfilePage } from '@/pages/EditProfilePage';
import { LeaderboardPage } from '@/pages/LeaderboardPage';
import { SettingsPage } from '@/pages/SettingsPage';
import { AdminDashboardPage } from '@/pages/AdminDashboardPage';
import { NotFoundPage } from '@/pages/NotFoundPage';

export function App() {
  return (
    <ThemeProvider>
      <ToastProvider>
        <AuthProvider>
          <BrowserRouter>
            <Routes>
              {/* Direct entry into Workspace + AI Chatbot (no login wall) */}
              <Route element={<AppLayout />}>
                <Route path="/" element={<DashboardPage />} />
                <Route path="/dashboard" element={<DashboardPage />} />
                <Route path="/explore" element={<ExploreProblemsPage />} />
                <Route path="/problems/new" element={<CreateProblemPage />} />
                <Route path="/problems/:id" element={<ProblemDetailsPage />} />
                <Route path="/problems/:id/edit" element={<CreateProblemPage />} />
                <Route path="/problems/:id/discuss" element={<LiveDiscussionPage />} />
                <Route path="/my-problems" element={<MyProblemsPage />} />
                <Route path="/my-solutions" element={<MySolutionsPage />} />
                <Route path="/notifications" element={<NotificationsPage />} />
                <Route path="/leaderboard" element={<LeaderboardPage />} />
                <Route path="/profile" element={<UserProfilePage />} />
                <Route path="/profile/edit" element={<EditProfilePage />} />
                <Route path="/profile/:username" element={<UserProfilePage />} />
                <Route path="/settings" element={<SettingsPage />} />
                <Route
                  path="/admin"
                  element={
                    <ProtectedRoute requireAdmin>
                      <AdminDashboardPage />
                    </ProtectedRoute>
                  }
                />
              </Route>

              {/* Redirect old login/register URLs directly to Workspace (phone login is inline) */}
              <Route path="/landing" element={<LandingPage />} />
              <Route path="/login" element={<Navigate to="/" replace />} />
              <Route path="/register" element={<Navigate to="/" replace />} />

              <Route path="/404" element={<NotFoundPage />} />
              <Route path="*" element={<Navigate to="/404" replace />} />
            </Routes>
          </BrowserRouter>
        </AuthProvider>
      </ToastProvider>
    </ThemeProvider>
  );
}

export default App;

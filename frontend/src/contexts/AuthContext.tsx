import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authApi, phoneAuthApi, PhoneAuthResult } from '@/api/services';
import { UserProfile } from '@/types';

interface AuthContextValue {
  user: UserProfile | null;
  token: string | null;
  phoneNumber: string | null;
  sheetSyncStatus: string | null;
  loading: boolean;
  isAuthenticated: boolean;
  isAdmin: boolean;
  login: (identifier: string, password: string) => Promise<UserProfile>;
  loginWithPhone: (phoneNumber: string, displayName?: string) => Promise<PhoneAuthResult>;
  register: (payload: {
    username: string;
    email: string;
    password: string;
    fullName?: string;
    skills?: string;
  }) => Promise<UserProfile>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
  setUser: React.Dispatch<React.SetStateAction<UserProfile | null>>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [token, setToken] = useState<string | null>(() => localStorage.getItem('solveon_token'));
  const [phoneNumber, setPhoneNumber] = useState<string | null>(() =>
    localStorage.getItem('solveon_phone')
  );
  const [sheetSyncStatus, setSheetSyncStatus] = useState<string | null>(null);
  const [loading, setLoading] = useState<boolean>(true);

  const refreshUser = useCallback(async () => {
    const currentToken = localStorage.getItem('solveon_token');
    if (currentToken) {
      try {
        const me = await authApi.me();
        setUser(me);
        setLoading(false);
        return;
      } catch {
        localStorage.removeItem('solveon_token');
        setToken(null);
      }
    }

    if (typeof authApi.guest === 'function') {
      try {
        const guest = await authApi.guest();
        localStorage.setItem('solveon_token', guest.token);
        setToken(guest.token);
        setUser(guest.user);
      } catch {
        setUser(null);
      }
    } else {
      setUser(null);
    }
    setLoading(false);
  }, []);

  useEffect(() => {
    refreshUser();
  }, [refreshUser]);

  const login = async (identifier: string, password: string) => {
    const res = await authApi.login({ identifier, password });
    localStorage.setItem('solveon_token', res.token);
    setToken(res.token);
    setUser(res.user);
    return res.user;
  };

  const loginWithPhone = async (rawPhone: string, displayName?: string) => {
    const res = await phoneAuthApi.enterPhone(rawPhone, displayName);
    localStorage.setItem('solveon_token', res.auth.token);
    localStorage.setItem('solveon_phone', res.phoneNumber);
    setToken(res.auth.token);
    setPhoneNumber(res.phoneNumber);
    setSheetSyncStatus(res.sheetSyncStatus);
    setUser(res.auth.user);
    return res;
  };

  const register = async (payload: {
    username: string;
    email: string;
    password: string;
    fullName?: string;
    skills?: string;
  }) => {
    const res = await authApi.register(payload);
    localStorage.setItem('solveon_token', res.token);
    setToken(res.token);
    setUser(res.user);
    return res.user;
  };

  const logout = async () => {
    try {
      if (token) {
        await authApi.logout();
      }
    } catch {
      // ignore
    } finally {
      localStorage.removeItem('solveon_token');
      localStorage.removeItem('solveon_phone');
      setToken(null);
      setPhoneNumber(null);
      setUser(null);
    }
  };

  const isAdmin = Boolean(user?.roles?.includes('ROLE_ADMIN'));

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        phoneNumber,
        sheetSyncStatus,
        loading,
        isAuthenticated: Boolean(user && token),
        isAdmin,
        login,
        loginWithPhone,
        register,
        logout,
        refreshUser,
        setUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}

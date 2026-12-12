import React, { useEffect, useState } from 'react';
import { Link, NavLink, Outlet } from 'react-router-dom';
import {
  Bell,
  Compass,
  FileCode2,
  FileSpreadsheet,
  FolderGit2,
  LayoutDashboard,
  Menu,
  Moon,
  Phone,
  PlusCircle,
  Settings,
  ShieldAlert,
  Sun,
  Trophy,
  User,
  X,
} from 'lucide-react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { useAuth } from '@/contexts/AuthContext';
import { useTheme } from '@/contexts/ThemeContext';
import { useToast } from '@/contexts/ToastContext';
import { notificationApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import { NotificationDto } from '@/types';
import { Avatar } from '@/components/ui/Avatar';
import { SolveonLogo } from '@/components/ui/SolveonLogo';
import { PhoneConnectModal } from '@/components/auth/PhoneConnectModal';

export function AppLayout() {
  const { user, token, phoneNumber, isAuthenticated, isAdmin, loginWithPhone } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const toast = useToast();

  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [quickPhone, setQuickPhone] = useState('');
  const [connectingPhone, setConnectingPhone] = useState(false);
  const [sheetModalOpen, setSheetModalOpen] = useState(false);

  useEffect(() => {
    if (!isAuthenticated) {
      setUnreadCount(0);
      return;
    }

    let cancelled = false;
    notificationApi
      .unreadCount()
      .then((count) => {
        if (!cancelled) setUnreadCount(count);
      })
      .catch(() => {});

    const wsUrl = import.meta.env.VITE_WS_URL || '/ws';
    const client = new Client({
      webSocketFactory: () => new SockJS(wsUrl),
      connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe('/user/queue/notifications', (msg) => {
          try {
            const payload = JSON.parse(msg.body) as NotificationDto;
            setUnreadCount((c) => c + 1);
            toast.info(payload.title || 'New notification');
          } catch {}
        });
      },
    });
    client.activate();

    return () => {
      cancelled = true;
      client.deactivate();
    };
  }, [isAuthenticated, token]);

  const handleQuickPhoneConnect = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!quickPhone.trim()) return;
    setConnectingPhone(true);
    try {
      const res = await loginWithPhone(quickPhone.trim());
      setQuickPhone('');
      toast.success(`Phone ${res.phoneNumber} connected! ${res.sheetSyncStatus}`);
    } catch (err) {
      toast.error(getErrorMessage(err, 'Enter a valid phone number'));
    } finally {
      setConnectingPhone(false);
    }
  };

  const navItems = [
    { to: '/', label: 'AI Chat', icon: LayoutDashboard },
    { to: '/explore', label: 'Explore', icon: Compass },
    { to: '/problems/new', label: 'New Problem', icon: PlusCircle },
    { to: '/my-problems', label: 'My Problems', icon: FolderGit2 },
    { to: '/my-solutions', label: 'My Solutions', icon: FileCode2 },
    { to: '/leaderboard', label: 'Leaderboard', icon: Trophy },
    { to: '/notifications', label: 'Notifications', icon: Bell, badge: unreadCount },
    { to: '/settings', label: 'Settings', icon: Settings },
    ...(isAdmin ? [{ to: '/admin', label: 'Admin', icon: ShieldAlert }] : []),
  ];

  const linkClass = ({ isActive }: { isActive: boolean }) =>
    `flex items-center justify-between gap-2.5 rounded-lg px-3 py-2 text-[13px] font-medium transition-colors ${
      isActive
        ? 'bg-slate-200/80 text-slate-900 dark:bg-white/[0.08] dark:text-white'
        : 'text-slate-600 dark:text-slate-400 hover:bg-slate-100/80 dark:hover:bg-white/[0.04] hover:text-slate-900 dark:hover:text-slate-200'
    }`;

  return (
    <div className="min-h-screen bg-[#FAFAFC] dark:bg-[#07090E] text-slate-900 dark:text-slate-100 flex flex-col relative">
      <div className="pointer-events-none fixed inset-0 dark:antigravity-spotlight" />

      {/* Clean Minimal Top Bar */}
      <header className="sticky top-0 z-30 h-14 border-b border-slate-200/70 dark:border-white/[0.06] bg-white/80 dark:bg-[#07090E]/80 backdrop-blur-xl">
        <div className="flex h-full items-center justify-between gap-3 px-4 lg:px-6">
          <div className="flex items-center gap-3 shrink-0">
            <button
              onClick={() => setSidebarOpen((v) => !v)}
              className="lg:hidden rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-white/[0.06]"
              aria-label="Toggle navigation menu"
            >
              {sidebarOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
            </button>
            <Link to="/" className="flex items-center">
              <SolveonLogo size="sm" uppercase />
            </Link>
          </div>

          <div className="flex items-center gap-2">
            {phoneNumber ? (
              <button
                type="button"
                onClick={() => setSheetModalOpen(true)}
                className="inline-flex items-center gap-2 rounded-full border border-emerald-500/25 bg-emerald-500/10 px-3 py-1.5 text-xs font-medium text-emerald-600 dark:text-emerald-300 hover:bg-emerald-500/15 transition-colors"
                title="Connected Phone & Google Sheet Sync"
              >
                <span className="h-1.5 w-1.5 rounded-full bg-emerald-400" />
                <span className="font-mono">{phoneNumber}</span>
                <FileSpreadsheet className="h-3.5 w-3.5 opacity-75" />
              </button>
            ) : (
              <form
                onSubmit={handleQuickPhoneConnect}
                className="hidden sm:flex items-center rounded-full border border-slate-200 dark:border-white/[0.08] bg-white/80 dark:bg-white/[0.03] pl-3 pr-1 py-1 focus-within:border-indigo-500/50 transition-colors"
              >
                <Phone className="h-3.5 w-3.5 text-slate-400 mr-2 shrink-0" />
                <input
                  type="tel"
                  value={quickPhone}
                  onChange={(e) => setQuickPhone(e.target.value)}
                  placeholder="Enter phone number"
                  className="w-36 md:w-44 bg-transparent text-xs text-slate-800 dark:text-slate-200 placeholder:text-slate-400 focus:outline-none"
                />
                <button
                  type="submit"
                  disabled={connectingPhone || !quickPhone.trim()}
                  className="rounded-full bg-slate-900 dark:bg-white/10 hover:bg-indigo-600 dark:hover:bg-indigo-500 text-white px-2.5 py-1 text-[11px] font-medium disabled:opacity-40 transition-colors"
                >
                  {connectingPhone ? '...' : 'Connect'}
                </button>
              </form>
            )}

            <button
              type="button"
              onClick={() => setSheetModalOpen(true)}
              className="rounded-lg p-2 text-slate-500 hover:bg-slate-100 hover:text-emerald-500 dark:text-slate-400 dark:hover:bg-white/[0.06] dark:hover:text-emerald-400 transition-colors"
              title="Phone & Google Sheet Sync"
              aria-label="Phone and Google Sheet sync"
            >
              <FileSpreadsheet className="h-4 w-4" />
            </button>

            <button
              onClick={toggleTheme}
              className="rounded-lg p-2 text-slate-500 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-white/[0.06] transition-colors"
              aria-label="Toggle theme"
            >
              {theme === 'dark' ? <Sun className="h-4 w-4 text-amber-400" /> : <Moon className="h-4 w-4" />}
            </button>

            <Link
              to="/notifications"
              className="relative rounded-lg p-2 text-slate-500 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-white/[0.06] transition-colors"
              aria-label="Notifications"
            >
              <Bell className="h-4 w-4" />
              {unreadCount > 0 && (
                <span className="absolute top-1 right-1 h-2 w-2 rounded-full bg-indigo-500" />
              )}
            </Link>

            {user && (
              <Link
                to={`/profile/${user.username}`}
                className="flex items-center gap-2 rounded-full pl-1 pr-2.5 py-1 hover:bg-slate-100 dark:hover:bg-white/[0.05] transition-colors"
              >
                <Avatar username={user.username} avatarUrl={user.avatarUrl} size="xs" online />
                <span className="hidden md:inline text-xs font-medium text-slate-700 dark:text-slate-300">
                  {phoneNumber || user.username}
                </span>
              </Link>
            )}
          </div>
        </div>
      </header>

      <div className="flex flex-1 relative z-10">
        {/* Clean Minimal Sidebar */}
        <aside className="hidden lg:flex w-56 shrink-0 flex-col border-r border-slate-200/70 dark:border-white/[0.05] bg-white/40 dark:bg-transparent p-3 justify-between">
          <nav className="space-y-0.5">
            {navItems.map((item) => (
              <NavLink key={item.to} to={item.to} end={item.to === '/'} className={linkClass}>
                <span className="flex items-center gap-2.5">
                  <item.icon className="h-4 w-4 shrink-0 opacity-80" />
                  <span>{item.label}</span>
                </span>
                {item.badge !== undefined && item.badge > 0 && (
                  <span className="rounded-full bg-indigo-500/20 text-indigo-500 dark:text-indigo-300 px-1.5 py-0.5 text-[10px] font-semibold">
                    {item.badge}
                  </span>
                )}
              </NavLink>
            ))}

            {user && (
              <NavLink to={`/profile/${user.username}`} className={linkClass}>
                <span className="flex items-center gap-2.5">
                  <User className="h-4 w-4 shrink-0 opacity-80" />
                  <span>Profile</span>
                </span>
              </NavLink>
            )}
          </nav>

          <button
            type="button"
            onClick={() => setSheetModalOpen(true)}
            className="flex items-center gap-2.5 rounded-lg px-3 py-2 text-xs font-medium text-slate-500 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-white/[0.04] dark:hover:text-slate-200 transition-colors text-left"
          >
            <FileSpreadsheet className="h-4 w-4 text-emerald-400 shrink-0" />
            <span className="truncate">{phoneNumber ? `Synced: ${phoneNumber}` : 'Phone & Sheet Sync'}</span>
          </button>
        </aside>

        {/* Mobile Drawer */}
        {sidebarOpen && (
          <div className="fixed inset-0 z-40 lg:hidden flex">
            <div className="fixed inset-0 bg-black/60 backdrop-blur-sm" onClick={() => setSidebarOpen(false)} />
            <aside className="relative z-50 w-64 bg-white dark:bg-[#0A0D14] p-4 flex flex-col justify-between border-r border-slate-200 dark:border-white/[0.07]">
              <div className="space-y-4">
                <div className="flex items-center justify-between pb-3 border-b border-slate-200 dark:border-white/[0.06]">
                  <SolveonLogo size="sm" uppercase />
                  <button onClick={() => setSidebarOpen(false)} className="p-1 text-slate-400">
                    <X className="h-5 w-5" />
                  </button>
                </div>
                <nav className="space-y-1" onClick={() => setSidebarOpen(false)}>
                  {navItems.map((item) => (
                    <NavLink key={item.to} to={item.to} end={item.to === '/'} className={linkClass}>
                      <span className="flex items-center gap-2.5">
                        <item.icon className="h-4 w-4" />
                        <span>{item.label}</span>
                      </span>
                    </NavLink>
                  ))}
                </nav>
              </div>
              <button
                type="button"
                onClick={() => {
                  setSidebarOpen(false);
                  setSheetModalOpen(true);
                }}
                className="flex items-center gap-2 rounded-lg border border-slate-200 dark:border-white/10 px-3 py-2 text-xs font-medium"
              >
                <Phone className="h-4 w-4 text-emerald-400" />
                <span>{phoneNumber || 'Connect Phone & Sheet'}</span>
              </button>
            </aside>
          </div>
        )}

        {/* Main Content */}
        <main className="flex-1 min-w-0 px-4 py-5 sm:px-6 lg:px-8 max-w-6xl w-full mx-auto">
          <Outlet />
        </main>
      </div>

      <PhoneConnectModal open={sheetModalOpen} onClose={() => setSheetModalOpen(false)} />
    </div>
  );
}

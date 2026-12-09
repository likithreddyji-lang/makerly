import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  Bell,
  Compass,
  Heart,
  Home,
  LogOut,
  Package,
  ShieldCheck,
  ShoppingBag,
  Store,
  User as UserIcon,
} from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api } from '../api/client';
import { useAuth } from '../context/useAuth';
import type { CartDto, NotificationListResponse } from '../types/api';
import { LanguageSwitcher } from './LanguageSwitcher';
import { ChatbotWidget } from './ChatbotWidget';

export function Layout() {
  const { t } = useTranslation();
  const { user, isAuthenticated, logout } = useAuth();
  const navigate = useNavigate();

  const { data: cart } = useQuery({
    queryKey: ['cart'],
    queryFn: async () => (await api.get<CartDto>('/api/cart')).data,
    enabled: isAuthenticated,
  });

  const { data: notifData } = useQuery({
    queryKey: ['notifications'],
    queryFn: async () => (await api.get<NotificationListResponse>('/api/notifications')).data,
    enabled: isAuthenticated,
  });

  const cartCount = cart?.items.reduce((sum, item) => sum + item.quantity, 0) ?? 0;
  const unreadNotifs = notifData?.unreadCount ?? 0;

  async function handleLogout() {
    await logout();
    navigate('/');
  }

  const navClass = ({ isActive }: { isActive: boolean }) =>
    `inline-flex items-center gap-1.5 px-3 py-2 rounded-xl text-sm font-medium transition-colors ${
      isActive ? 'bg-[#F1EAE0] text-[#C2593F]' : 'text-[#5A4E45] hover:bg-[#F5EFE6]'
    }`;

  return (
    <div className="min-h-screen flex flex-col bg-[#FAF7F2] pb-20 md:pb-0">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:top-2 focus:left-2 focus:z-50 focus:px-4 focus:py-2 focus:rounded-xl focus:bg-[#C2593F] focus:text-white focus:text-sm focus:font-semibold"
      >
        Skip to content
      </a>
      <header className="sticky top-0 z-30 border-b border-[#E7DDD1] bg-[#FAF7F2]/95 backdrop-blur-xs">
        <div className="max-w-5xl mx-auto px-4 h-16 flex items-center justify-between gap-2">
          <Link to="/" className="flex items-center gap-2 shrink-0">
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-[#C2593F] text-white font-bold text-lg">
              M
            </span>
            <span className="text-xl font-bold tracking-tight text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
              {t('brand')}
            </span>
          </Link>

          <nav className="hidden md:flex items-center gap-1" aria-label="Main navigation">
            <NavLink to="/" end className={navClass}>
              <Home className="h-4 w-4" />
              {t('nav.feed')}
            </NavLink>
            <NavLink to="/explore" className={navClass}>
              <Compass className="h-4 w-4" />
              {t('nav.search')}
            </NavLink>
            {isAuthenticated && (
              <>
                <NavLink to="/wishlist" className={navClass}>
                  <Heart className="h-4 w-4" />
                  {t('nav.wishlist')}
                </NavLink>
                <NavLink to="/orders" className={navClass}>
                  <Package className="h-4 w-4" />
                  {t('nav.orders')}
                </NavLink>
                <NavLink to="/seller" className={navClass}>
                  <Store className="h-4 w-4" />
                  {t('nav.sell')}
                </NavLink>
              </>
            )}
            {user?.role === 'ADMIN' && (
              <NavLink to="/admin" className={navClass}>
                <ShieldCheck className="h-4 w-4" />
                {t('nav.admin')}
              </NavLink>
            )}
          </nav>

          <div className="flex items-center gap-2">
            <LanguageSwitcher />

            {isAuthenticated ? (
              <>
                <Link
                  to="/notifications"
                  aria-label={t('nav.notifications')}
                  className="relative inline-flex items-center justify-center h-11 w-11 rounded-xl hover:bg-[#F1EAE0] text-[#5A4E45]"
                >
                  <Bell className="h-5 w-5" />
                  {unreadNotifs > 0 && (
                    <span className="absolute top-1.5 right-1.5 h-4 min-w-4 px-1 rounded-full bg-[#C2593F] text-white text-[10px] font-bold flex items-center justify-center">
                      {unreadNotifs}
                    </span>
                  )}
                </Link>
                <Link
                  to="/cart"
                  aria-label={t('nav.cart')}
                  className="relative hidden sm:inline-flex items-center justify-center h-11 w-11 rounded-xl hover:bg-[#F1EAE0] text-[#5A4E45]"
                >
                  <ShoppingBag className="h-5 w-5" />
                  {cartCount > 0 && (
                    <span className="absolute top-1.5 right-1.5 h-4 min-w-4 px-1 rounded-full bg-[#2F5D50] text-white text-[10px] font-bold flex items-center justify-center">
                      {cartCount}
                    </span>
                  )}
                </Link>
                <Link
                  to="/account"
                  aria-label={t('nav.account')}
                  title={t('nav.account')}
                  className="inline-flex items-center justify-center h-11 w-11 rounded-xl hover:bg-[#F1EAE0] text-[#5A4E45]"
                >
                  <UserIcon className="h-5 w-5" />
                </Link>
                <button
                  type="button"
                  onClick={handleLogout}
                  title={t('nav.logout')}
                  className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border border-[#DFD2C3] bg-white text-xs font-semibold text-[#5A4E45] hover:bg-[#F1EAE0] cursor-pointer"
                >
                  <LogOut className="h-4 w-4" />
                  <span className="hidden sm:inline">{t('nav.logout')}</span>
                </button>
              </>
            ) : (
              <div className="flex items-center gap-1.5">
                <Link
                  to="/login"
                  className="inline-flex items-center px-3 py-2 rounded-xl text-sm font-semibold text-[#5A4E45] hover:bg-[#F1EAE0]"
                >
                  {t('nav.login')}
                </Link>
                <Link
                  to="/register"
                  className="inline-flex items-center px-3.5 py-2 rounded-xl bg-[#C2593F] text-white text-sm font-semibold hover:bg-[#A1442D]"
                >
                  {t('nav.register')}
                </Link>
              </div>
            )}
          </div>
        </div>
      </header>

      <main id="main-content" className="flex-1 max-w-5xl w-full mx-auto px-4 py-5">
        <Outlet />
      </main>

      <footer className="border-t border-[#E7DDD1] bg-white/70 py-6 px-4 text-sm text-[#6B5E54]">
        <div className="max-w-5xl mx-auto flex flex-col sm:flex-row items-center justify-between gap-3">
          <p>{t('footer.builtForMakers')}</p>
          <div className="flex flex-wrap items-center justify-center gap-4 text-xs font-medium">
            <Link to="/how-ranking-works" className="tap-sm inline-flex items-center hover:text-[#C2593F]">
              {t('footer.howRanking')}
            </Link>
            <Link to="/return-policy" className="tap-sm inline-flex items-center hover:text-[#C2593F]">
              {t('footer.returns')}
            </Link>
            <Link to="/contact" className="tap-sm inline-flex items-center hover:text-[#C2593F]">
              {t('footer.contact')}
            </Link>
            <Link to="/terms" className="tap-sm inline-flex items-center hover:text-[#C2593F]">
              {t('footer.terms')}
            </Link>
            <Link to="/privacy" className="tap-sm inline-flex items-center hover:text-[#C2593F]">
              {t('footer.privacy')}
            </Link>
          </div>
        </div>
      </footer>

      {/* Mobile Bottom Navigation */}
      <nav
        className="md:hidden fixed bottom-0 inset-x-0 z-30 border-t border-[#E7DDD1] bg-white/95 backdrop-blur-xs grid grid-cols-5"
        aria-label="Mobile navigation"
      >
        <NavLink
          to="/"
          end
          className={({ isActive }) =>
            `flex flex-col items-center justify-center py-2 text-[11px] font-medium ${
              isActive ? 'text-[#C2593F]' : 'text-[#6B5E54]'
            }`
          }
        >
          <Home className="h-5 w-5 mb-0.5" />
          {t('nav.feed')}
        </NavLink>
        <NavLink
          to="/explore"
          className={({ isActive }) =>
            `flex flex-col items-center justify-center py-2 text-[11px] font-medium ${
              isActive ? 'text-[#C2593F]' : 'text-[#6B5E54]'
            }`
          }
        >
          <Compass className="h-5 w-5 mb-0.5" />
          {t('nav.search')}
        </NavLink>
        <NavLink
          to="/cart"
          className={({ isActive }) =>
            `relative flex flex-col items-center justify-center py-2 text-[11px] font-medium ${
              isActive ? 'text-[#C2593F]' : 'text-[#6B5E54]'
            }`
          }
        >
          <ShoppingBag className="h-5 w-5 mb-0.5" />
          {cartCount > 0 && (
            <span className="absolute top-1.5 right-4 h-4 min-w-4 px-1 rounded-full bg-[#2F5D50] text-white text-[10px] font-bold flex items-center justify-center">
              {cartCount}
            </span>
          )}
          {t('nav.cart')}
        </NavLink>
        <NavLink
          to="/orders"
          className={({ isActive }) =>
            `flex flex-col items-center justify-center py-2 text-[11px] font-medium ${
              isActive ? 'text-[#C2593F]' : 'text-[#6B5E54]'
            }`
          }
        >
          <Package className="h-5 w-5 mb-0.5" />
          {t('nav.orders')}
        </NavLink>
        <NavLink
          to={user?.role === 'ADMIN' ? '/admin' : isAuthenticated ? '/seller' : '/login'}
          className={({ isActive }) =>
            `flex flex-col items-center justify-center py-2 text-[11px] font-medium ${
              isActive ? 'text-[#C2593F]' : 'text-[#6B5E54]'
            }`
          }
        >
          {user?.role === 'ADMIN' ? (
            <>
              <ShieldCheck className="h-5 w-5 mb-0.5" />
              {t('nav.admin')}
            </>
          ) : isAuthenticated ? (
            <>
              <Store className="h-5 w-5 mb-0.5" />
              {t('nav.sell')}
            </>
          ) : (
            <>
              <UserIcon className="h-5 w-5 mb-0.5" />
              {t('nav.login')}
            </>
          )}
        </NavLink>
      </nav>

      <ChatbotWidget />
    </div>
  );
}

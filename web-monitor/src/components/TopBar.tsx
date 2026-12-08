import { ArrowLeft, Download, LogIn, LogOut } from 'lucide-react';
import { THEME_PALETTES, type ThemeId } from '../types/kasku';

interface TopBarProps {
  themeId: ThemeId;
  onSelectTheme: (id: ThemeId) => void;
  subtitle?: string;
  showHomeButton?: boolean;
  onGoHome?: () => void;
  userDisplayName?: string | null;
  onGoogleSignIn?: () => void;
  onSignOut?: () => void;
  onOpenInstallGuide?: () => void;
  showInstallAction?: boolean;
}

export function TopBar({
  themeId,
  onSelectTheme,
  subtitle = 'Kas kelas & komunitas lintas OS (iOS, Android, Windows, Mac)',
  showHomeButton = false,
  onGoHome,
  userDisplayName,
  onGoogleSignIn,
  onSignOut,
  onOpenInstallGuide,
  showInstallAction = true,
}: TopBarProps) {
  const palette = THEME_PALETTES[themeId];
  return (
    <header className="no-print glass-topbar sticky top-0 z-30">
      <div className="mx-auto flex max-w-6xl items-center justify-between gap-2.5 px-4 py-2.5 sm:px-6">
        <div className="flex min-w-0 items-center gap-2.5">
          <div className="glass-card-subtle flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl p-1">
            <img
              src="/favicon.svg"
              alt="Logo KasKU"
              className="h-full w-full rounded-xl object-contain"
            />
          </div>
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <span className="text-lg font-extrabold tracking-tight text-slate-900">KasKU</span>
              <span
                className={`rounded-full border border-white/70 px-2.5 py-0.5 text-[11px] font-bold backdrop-blur-sm ${palette.badgeBg} ${palette.badgeText}`}
              >
                PWA Lintas OS
              </span>
            </div>
            <p className="truncate text-xs text-slate-600">{subtitle}</p>
          </div>
        </div>

        <div className="flex shrink-0 items-center gap-2">
          <div
            className="glass-pill hidden items-center gap-1.5 rounded-full px-2.5 py-1.5 md:flex"
            role="group"
            aria-label="Pilih tema warna"
          >
            {(Object.keys(THEME_PALETTES) as ThemeId[]).map((id) => {
              const item = THEME_PALETTES[id];
              const active = id === themeId;
              return (
                <button
                  key={id}
                  type="button"
                  title={`Tema ${item.label}`}
                  aria-label={`Tema ${item.label}`}
                  onClick={() => onSelectTheme(id)}
                  style={{ backgroundColor: item.dotColor }}
                  className={`h-4.5 w-4.5 rounded-full border border-white/80 transition-transform duration-150 ${
                    active ? 'scale-110 ring-2 ring-slate-900/80 ring-offset-1' : 'opacity-80 hover:opacity-100'
                  }`}
                />
              );
            })}
          </div>

          {showInstallAction && onOpenInstallGuide && (
            <button
              type="button"
              onClick={onOpenInstallGuide}
              className="glass-pill inline-flex h-9 items-center gap-1.5 rounded-xl px-3 text-xs font-bold text-emerald-800"
              title="Pasang Aplikasi KasKU"
            >
              <Download className="h-3.5 w-3.5" />
              <span className="hidden sm:inline">Pasang App</span>
            </button>
          )}

          {userDisplayName ? (
            onSignOut && (
              <button
                type="button"
                onClick={onSignOut}
                title={`Keluar (${userDisplayName})`}
                className="glass-pill inline-flex h-9 items-center gap-1.5 rounded-xl px-3 text-xs font-bold text-slate-700"
              >
                <span className="hidden max-w-24 truncate sm:inline">{userDisplayName}</span>
                <LogOut className="h-3.5 w-3.5 text-rose-600" />
              </button>
            )
          ) : (
            onGoogleSignIn && (
              <button
                type="button"
                onClick={onGoogleSignIn}
                className="inline-flex h-9 items-center gap-1.5 rounded-xl bg-emerald-700 px-3 text-xs font-bold text-white shadow-xs hover:bg-emerald-800"
              >
                <LogIn className="h-3.5 w-3.5" />
                <span className="hidden sm:inline">Masuk</span>
              </button>
            )
          )}

          {showHomeButton && onGoHome && (
            <button
              type="button"
              onClick={onGoHome}
              className="glass-pill inline-flex h-9 items-center gap-1.5 rounded-xl px-3 text-xs font-semibold text-slate-800"
            >
              <ArrowLeft className="h-3.5 w-3.5" />
              <span className="hidden sm:inline">Beranda</span>
            </button>
          )}
        </div>
      </div>
    </header>
  );
}

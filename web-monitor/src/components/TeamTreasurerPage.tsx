import { Copy, Crown, LogOut, ShieldCheck, Trash2, UserPlus } from 'lucide-react';
import type { LiveClassRoom } from '../types/kasku';

interface TeamTreasurerPageProps {
  classRoom: LiveClassRoom;
  currentUid: string;
  userEmail: string;
  isDemo: boolean;
  isOwner: boolean;
  onOpenAddTreasurer: () => void;
  onRemoveCoTreasurer: (uid: string) => void;
  onOpenGoogleSignIn: () => void;
  onSignOut: () => void;
  onToast: (msg: string, isError?: boolean) => void;
}

export function TeamTreasurerPage({
  classRoom,
  currentUid,
  userEmail,
  isDemo,
  isOwner,
  onOpenAddTreasurer,
  onRemoveCoTreasurer,
  onOpenGoogleSignIn,
  onSignOut,
  onToast,
}: TeamTreasurerPageProps) {
  const effectiveUid = isDemo ? 'demo_treasurer' : currentUid || 'Belum Login';
  const coProfiles = classRoom.coTreasurerProfiles || [];

  const copyUid = async () => {
    try {
      await navigator.clipboard.writeText(effectiveUid);
      onToast('User ID Anda berhasil disalin.');
    } catch {
      onToast('Gagal menyalin User ID.', true);
    }
  };

  return (
    <div className="space-y-5">
      {/* User ID Card */}
      <div className="glass-card rounded-3xl p-5 sm:p-6">
        <div className="flex items-start justify-between gap-3">
          <div>
            <h1 className="text-xl font-extrabold text-slate-900">Tim Bendahara</h1>
            <p className="mt-0.5 text-xs text-slate-600">
              Kelola wakil atau tim bendahara untuk membantu mencatat iuran dan memverifikasi bukti transfer.
            </p>
          </div>
          {isOwner && (
            <button
              type="button"
              onClick={onOpenAddTreasurer}
              className="inline-flex h-10 shrink-0 items-center gap-1.5 rounded-xl bg-emerald-700 px-3.5 text-xs font-bold text-white shadow-sm hover:bg-emerald-800"
            >
              <UserPlus className="h-4 w-4" />
              Tambah
            </button>
          )}
        </div>

        <div className="glass-card-subtle mt-4 rounded-2xl p-4">
          <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">
            User ID Anda {userEmail ? `(${userEmail})` : ''}
          </p>
          <div className="mt-1.5 flex items-center justify-between gap-2">
            <code className="min-w-0 truncate rounded-lg bg-white/80 px-2.5 py-1.5 font-mono text-xs font-bold text-slate-800">
              {effectiveUid}
            </code>
            <button
              type="button"
              onClick={copyUid}
              className="inline-flex h-9 shrink-0 items-center gap-1.5 rounded-xl bg-slate-900 px-3 text-xs font-bold text-white hover:bg-slate-800"
            >
              <Copy className="h-3.5 w-3.5" />
              Salin
            </button>
          </div>
        </div>
      </div>

      {/* Anggota Pengelola List */}
      <div className="glass-card rounded-3xl p-5">
        <div className="flex items-center justify-between">
          <h2 className="text-sm font-extrabold text-slate-900">
            Anggota Pengelola ({1 + coProfiles.length})
          </h2>
          {isOwner && (
            <button
              type="button"
              onClick={onOpenAddTreasurer}
              className="text-xs font-bold text-emerald-700 hover:underline"
            >
              + Tambah Bendahara
            </button>
          )}
        </div>

        <div className="mt-3 space-y-2.5">
          {/* Owner Card */}
          <div className="glass-card-subtle flex items-center justify-between gap-3 rounded-2xl p-3.5">
            <div className="flex min-w-0 items-center gap-3">
              <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-emerald-700 text-white">
                <Crown className="h-5 w-5" />
              </span>
              <div className="min-w-0">
                <p className="truncate text-sm font-bold text-slate-900">
                  {classRoom.treasurerName}
                </p>
                <p className="truncate font-mono text-[11px] text-slate-500">
                  Owner • {classRoom.treasurerUid}
                </p>
              </div>
            </div>
            <span className="shrink-0 rounded-full bg-emerald-100 px-3 py-1 text-[11px] font-bold text-emerald-800">
              Bendahara Utama
            </span>
          </div>

          {/* Co-Treasurers */}
          {coProfiles.map((co) => (
            <div
              key={co.uid}
              className="glass-card-subtle flex items-center justify-between gap-3 rounded-2xl p-3.5"
            >
              <div className="flex min-w-0 items-center gap-3">
                <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-violet-100 text-violet-700">
                  <ShieldCheck className="h-5 w-5" />
                </span>
                <div className="min-w-0">
                  <p className="truncate text-sm font-bold text-slate-900">{co.name}</p>
                  <p className="truncate font-mono text-[11px] text-slate-500">
                    {co.email || co.uid}
                  </p>
                </div>
              </div>
              <div className="flex shrink-0 items-center gap-1.5">
                <span className="rounded-full bg-violet-100 px-2.5 py-1 text-[11px] font-bold text-violet-800">
                  Pendamping
                </span>
                {isOwner && (
                  <button
                    type="button"
                    onClick={() => onRemoveCoTreasurer(co.uid)}
                    aria-label={`Hapus ${co.name}`}
                    className="glass-pill flex h-8 w-8 items-center justify-center rounded-lg text-rose-600"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>

        {isOwner && (
          <button
            type="button"
            onClick={onOpenAddTreasurer}
            className="mt-4 inline-flex h-12 w-full items-center justify-center gap-2 rounded-2xl bg-emerald-700 text-xs font-bold text-white shadow-md hover:bg-emerald-800"
          >
            <UserPlus className="h-4 w-4" />
            Tambahkan Bendahara Pendamping
          </button>
        )}
      </div>

      {/* Account Controls */}
      <div className="glass-card flex flex-wrap items-center justify-between gap-3 rounded-3xl p-4">
        <div className="text-xs text-slate-600">
          {isDemo
            ? 'Anda berada di Mode Demo Lokal. Masuk dengan akun Google untuk sinkronisasi cloud lintas perangkat.'
            : `Terhubung sebagai ${userEmail || 'Akun Google'}`}
        </div>
        {isDemo ? (
          <button
            type="button"
            onClick={onOpenGoogleSignIn}
            className="rounded-xl bg-slate-900 px-4 py-2 text-xs font-bold text-white hover:bg-slate-800"
          >
            Masuk dengan Google
          </button>
        ) : (
          <button
            type="button"
            onClick={onSignOut}
            className="inline-flex items-center gap-1.5 rounded-xl bg-rose-50 px-3.5 py-2 text-xs font-bold text-rose-700 hover:bg-rose-100"
          >
            <LogOut className="h-3.5 w-3.5" />
            Keluar Akun
          </button>
        )}
      </div>
    </div>
  );
}

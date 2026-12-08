import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import axios from 'axios';
import { BadgeCheck, Clock, Edit3, PlusCircle, XCircle } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, formatRupees, getApiErrorMessage } from '../../api/client';
import { EmptyState, ErrorState, LoadingState } from '../../components/StateViews';
import { useAuth } from '../../context/useAuth';
import type { ProductDto, SellerProfileDto } from '../../types/api';
import { SellerDashboardTab } from './SellerDashboardTab';
import { SellerProductForm } from './SellerProductForm';
import { MakerStoryEditor } from './MakerStoryEditor';

type SellerTab = 'dashboard' | 'products' | 'add' | 'story';

export function SellerPortalPage() {
  const { t } = useTranslation();
  const { user, refreshUser } = useAuth();
  const queryClient = useQueryClient();

  const [activeTab, setActiveTab] = useState<SellerTab>('dashboard');
  const [editingProduct, setEditingProduct] = useState<ProductDto | null>(null);
  const [reapplying, setReapplying] = useState(false);

  const {
    data: profile,
    isLoading,
    isError,
    error,
    refetch,
  } = useQuery({
    queryKey: ['seller-me'],
    queryFn: async (): Promise<SellerProfileDto | null> => {
      try {
        return (await api.get<SellerProfileDto>('/api/sellers/me')).data;
      } catch (err) {
        if (axios.isAxiosError(err) && err.response?.status === 404) {
          return null;
        }
        throw err;
      }
    },
  });

  useEffect(() => {
    if (profile?.status === 'APPROVED' && user?.role === 'BUYER') {
      void refreshUser();
    }
  }, [profile?.status, user?.role, refreshUser]);

  const { data: myProducts, isLoading: prodsLoading } = useQuery({
    queryKey: ['seller-products'],
    queryFn: async () => (await api.get<ProductDto[]>('/api/seller/products')).data,
    enabled: profile?.status === 'APPROVED',
  });

  if (isLoading) return <LoadingState />;
  if (isError) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;

  if (!profile || (profile.status === 'REJECTED' && reapplying)) {
    return (
      <SellerApplicationForm
        initialProfile={profile ?? null}
        onSubmitted={() => {
          setReapplying(false);
          void queryClient.invalidateQueries({ queryKey: ['seller-me'] });
        }}
      />
    );
  }

  if (profile.status === 'PENDING') {
    return (
      <div className="max-w-lg mx-auto py-6">
        <div className="rounded-2xl border border-amber-200 bg-white p-6 text-center space-y-3">
          <Clock className="h-11 w-11 text-amber-600 mx-auto" />
          <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
            {t('seller.pendingTitle')}
          </h1>
          <p className="text-sm text-[#6B5E54]">{t('seller.pendingBody')}</p>
          <div className="rounded-xl bg-[#FAF7F2] p-4 text-left text-sm space-y-1">
            <p className="font-semibold">{profile.businessName}</p>
            <p className="text-xs text-[#6B5E54]">
              {profile.craftType} • {profile.city}, {profile.state}
            </p>
          </div>
          <button
            type="button"
            onClick={() => refetch()}
            className="px-4 py-2 rounded-xl border border-[#DFD2C3] text-xs font-semibold hover:bg-[#F1EAE0] cursor-pointer"
          >
            {t('common.retry')}
          </button>
        </div>
      </div>
    );
  }

  if (profile.status === 'REJECTED') {
    return (
      <div className="max-w-lg mx-auto py-6">
        <div className="rounded-2xl border border-red-200 bg-white p-6 text-center space-y-3">
          <XCircle className="h-11 w-11 text-red-600 mx-auto" />
          <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
            {t('seller.rejectedTitle')}
          </h1>
          {profile.rejectionReason && (
            <p className="text-sm text-red-800 bg-red-50 rounded-xl p-3">{profile.rejectionReason}</p>
          )}
          <button
            type="button"
            onClick={() => setReapplying(true)}
            className="px-5 py-2.5 rounded-xl bg-[#C2593F] text-white text-sm font-semibold cursor-pointer"
          >
            {t('seller.reapply')}
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
              {profile.businessName}
            </h1>
            {profile.verified && <BadgeCheck className="h-5 w-5 text-[#2F5D50]" />}
          </div>
          <p className="text-xs text-[#6B5E54]">
            {profile.craftType} • {profile.city}, {profile.state}
          </p>
        </div>

        <div className="flex flex-wrap gap-1.5">
          {(
            [
              ['dashboard', t('seller.dashboardTitle')],
              ['products', t('seller.myProducts')],
              ['add', t('seller.addProduct')],
              ['story', t('seller.storyEditorTitle')],
            ] as Array<[SellerTab, string]>
          ).map(([tab, label]) => (
            <button
              key={tab}
              type="button"
              onClick={() => {
                setEditingProduct(null);
                setActiveTab(tab);
              }}
              className={`px-3.5 py-2 rounded-xl text-xs font-semibold cursor-pointer ${
                activeTab === tab
                  ? 'bg-[#C2593F] text-white'
                  : 'bg-white border border-[#DFD2C3] text-[#5A4E45] hover:bg-[#F1EAE0]'
              }`}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      {activeTab === 'dashboard' && <SellerDashboardTab />}

      {activeTab === 'products' && (
        <div className="space-y-4">
          {editingProduct ? (
            <SellerProductForm
              initialProduct={editingProduct}
              onSaved={() => setEditingProduct(null)}
              onCancel={() => setEditingProduct(null)}
            />
          ) : prodsLoading ? (
            <LoadingState />
          ) : !myProducts || myProducts.length === 0 ? (
            <EmptyState
              title={t('seller.noProducts')}
              action={
                <button
                  type="button"
                  onClick={() => setActiveTab('add')}
                  className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-[#C2593F] text-white text-sm font-semibold cursor-pointer"
                >
                  <PlusCircle className="h-4 w-4" />
                  {t('seller.addProduct')}
                </button>
              }
            />
          ) : (
            <div className="space-y-3">
              {myProducts.map((p) => (
                <div
                  key={p.id}
                  className="rounded-2xl border border-[#E7DDD1] bg-white p-4 flex items-center justify-between gap-3"
                >
                  <div>
                    <h3 className="font-semibold text-sm text-[#1F1A17]">{p.title}</h3>
                    <p className="text-xs text-[#6B5E54] mt-0.5">
                      {formatRupees(p.pricePaise)} • Stock: {p.stock} •{' '}
                      <span className="font-semibold">{p.status}</span>
                    </p>
                  </div>
                  {p.status !== 'REMOVED' && (
                    <button
                      type="button"
                      onClick={() => setEditingProduct(p)}
                      className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl border border-[#DFD2C3] text-xs font-semibold hover:bg-[#F1EAE0] cursor-pointer"
                    >
                      <Edit3 className="h-3.5 w-3.5" />
                      {t('seller.editProduct')}
                    </button>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {activeTab === 'add' && (
        <SellerProductForm onSaved={() => setActiveTab('products')} />
      )}

      {activeTab === 'story' && <MakerStoryEditor sellerId={profile.id} />}
    </div>
  );
}

function SellerApplicationForm({
  initialProfile,
  onSubmitted,
}: {
  initialProfile: SellerProfileDto | null;
  onSubmitted: () => void;
}) {
  const { t } = useTranslation();
  const [businessName, setBusinessName] = useState(initialProfile?.businessName ?? '');
  const [city, setCity] = useState(initialProfile?.city ?? '');
  const [state, setState] = useState(initialProfile?.state ?? '');
  const [craftType, setCraftType] = useState(initialProfile?.craftType ?? '');
  const [bio, setBio] = useState(initialProfile?.bio ?? '');
  const [declarationAccepted, setDeclarationAccepted] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setErrorMsg(null);
    setSubmitting(true);
    try {
      await api.post('/api/sellers/apply', {
        businessName: businessName.trim(),
        city: city.trim(),
        state: state.trim(),
        craftType: craftType.trim(),
        bio: bio.trim() || undefined,
        declarationAccepted,
      });
      onSubmitted();
    } catch (err) {
      setErrorMsg(getApiErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="max-w-lg mx-auto py-4">
      <form onSubmit={handleSubmit} className="rounded-2xl border border-[#E7DDD1] bg-white p-6 space-y-4">
        <div>
          <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
            {t('seller.applyTitle')}
          </h1>
          <p className="text-sm text-[#6B5E54] mt-1">{t('seller.applySubtitle')}</p>
        </div>

        {errorMsg && (
          <div className="rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-800">{errorMsg}</div>
        )}

        <label className="block space-y-1">
          <span className="text-xs font-medium text-[#5A4E45]">{t('seller.businessName')}</span>
          <input
            type="text"
            required
            minLength={2}
            value={businessName}
            onChange={(e) => setBusinessName(e.target.value)}
            className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
          />
        </label>

        <div className="grid grid-cols-2 gap-3">
          <label className="block space-y-1">
            <span className="text-xs font-medium text-[#5A4E45]">{t('buying.city')}</span>
            <input
              type="text"
              required
              value={city}
              onChange={(e) => setCity(e.target.value)}
              className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
            />
          </label>
          <label className="block space-y-1">
            <span className="text-xs font-medium text-[#5A4E45]">{t('buying.state')}</span>
            <input
              type="text"
              required
              value={state}
              onChange={(e) => setState(e.target.value)}
              className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
            />
          </label>
        </div>

        <label className="block space-y-1">
          <span className="text-xs font-medium text-[#5A4E45]">{t('seller.craftType')}</span>
          <input
            type="text"
            required
            value={craftType}
            onChange={(e) => setCraftType(e.target.value)}
            className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
          />
        </label>

        <label className="block space-y-1">
          <span className="text-xs font-medium text-[#5A4E45]">{t('seller.bio')}</span>
          <textarea
            rows={3}
            value={bio}
            onChange={(e) => setBio(e.target.value)}
            className="w-full rounded-xl border border-[#DFD2C3] p-3 text-sm"
          />
        </label>

        <label className="flex items-start gap-2.5 rounded-xl border border-[#E7DDD1] bg-[#FAF7F2] p-3 cursor-pointer">
          <input
            type="checkbox"
            required
            checked={declarationAccepted}
            onChange={(e) => setDeclarationAccepted(e.target.checked)}
            className="mt-1 h-5 w-5 accent-[#C2593F]"
          />
          <span className="text-xs text-[#3F3630]">{t('seller.declarationText')}</span>
        </label>

        <button
          type="submit"
          disabled={submitting}
          className="w-full px-5 py-3 rounded-xl bg-[#C2593F] text-white text-sm font-semibold hover:bg-[#A1442D] disabled:opacity-60 cursor-pointer"
        >
          {submitting ? t('common.loading') : t('seller.submitApplication')}
        </button>
      </form>
    </div>
  );
}

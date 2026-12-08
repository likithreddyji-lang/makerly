import { useState } from 'react';
import type { FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Check, Sparkles, Trash2, X } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, formatRupees, getApiErrorMessage } from '../../api/client';
import { EmptyState, ErrorState, LoadingState } from '../../components/StateViews';
import type {
  CategoryDto,
  ChatLogDto,
  CollectionDto,
  PolicyIngestResponse,
  ProductDto,
  ReportDto,
  SellerProfileDto,
} from '../../types/api';

type AdminTab = 'sellers' | 'products' | 'reports' | 'categories' | 'collections' | 'chatbot';

export function AdminConsolePage() {
  const { t } = useTranslation();
  const [tab, setTab] = useState<AdminTab>('sellers');

  const tabs: Array<[AdminTab, string]> = [
    ['sellers', t('admin.sellersTab')],
    ['products', t('admin.productsTab')],
    ['reports', t('admin.reportsTab')],
    ['categories', t('admin.categoriesTab')],
    ['collections', t('admin.collectionsTab')],
    ['chatbot', t('admin.chatbotTab')],
  ];

  return (
    <div className="space-y-5">
      <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
        {t('admin.title')}
      </h1>

      <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-1">
        {tabs.map(([key, label]) => (
          <button
            key={key}
            type="button"
            onClick={() => setTab(key)}
            className={`px-4 py-2 rounded-xl text-xs font-semibold whitespace-nowrap cursor-pointer ${
              tab === key
                ? 'bg-[#1F1A17] text-white'
                : 'bg-white border border-[#DFD2C3] text-[#5A4E45] hover:bg-[#F1EAE0]'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {tab === 'sellers' && <AdminSellersTab />}
      {tab === 'products' && <AdminProductsTab />}
      {tab === 'reports' && <AdminReportsTab />}
      {tab === 'categories' && <AdminCategoriesTab />}
      {tab === 'collections' && <AdminCollectionsTab />}
      {tab === 'chatbot' && <AdminChatbotTab />}
    </div>
  );
}

function AdminSellersTab() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [rejectId, setRejectId] = useState<number | null>(null);
  const [rejectReason, setRejectReason] = useState('');
  const [actionError, setActionError] = useState<string | null>(null);

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['admin-sellers'],
    queryFn: async () => (await api.get<SellerProfileDto[]>('/api/admin/sellers')).data,
  });

  const approve = useMutation({
    mutationFn: (id: number) => api.post(`/api/admin/sellers/${id}/approve`),
    onSuccess: () => {
      setActionError(null);
      void queryClient.invalidateQueries({ queryKey: ['admin-sellers'] });
    },
    onError: (err) => setActionError(getApiErrorMessage(err)),
  });

  const reject = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) =>
      api.post(`/api/admin/sellers/${id}/reject`, { reason }),
    onSuccess: () => {
      setRejectId(null);
      setRejectReason('');
      setActionError(null);
      void queryClient.invalidateQueries({ queryKey: ['admin-sellers'] });
    },
    onError: (err) => setActionError(getApiErrorMessage(err)),
  });

  if (isLoading) return <LoadingState />;
  if (isError) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;
  if (!data || data.length === 0) return <EmptyState title={t('common.empty')} />;

  return (
    <div className="space-y-3">
      {actionError && <ErrorState message={actionError} />}
      {data.map((s) => (
        <div key={s.id} className="rounded-2xl border border-[#E7DDD1] bg-white p-4 space-y-3">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div>
              <h2 className="font-semibold text-sm text-[#1F1A17]">
                {s.businessName} <span className="text-xs font-normal text-[#6B5E54]">({s.ownerName})</span>
              </h2>
              <p className="text-xs text-[#6B5E54]">
                {s.craftType} • {s.city}, {s.state}
              </p>
              {s.bio && <p className="text-xs text-[#3F3630] mt-1">{s.bio}</p>}
            </div>
            <span className="px-2.5 py-1 rounded-full bg-[#F1EAE0] text-xs font-bold">{s.status}</span>
          </div>

          <div className="flex flex-wrap gap-2">
            {s.status !== 'APPROVED' && (
              <button
                type="button"
                onClick={() => approve.mutate(s.id)}
                disabled={approve.isPending}
                className="inline-flex items-center gap-1 px-3.5 py-2 rounded-xl bg-[#2F5D50] text-white text-xs font-semibold cursor-pointer"
              >
                <Check className="h-3.5 w-3.5" />
                {t('admin.approve')}
              </button>
            )}
            {s.status !== 'REJECTED' && (
              <button
                type="button"
                onClick={() => setRejectId(rejectId === s.id ? null : s.id)}
                className="inline-flex items-center gap-1 px-3.5 py-2 rounded-xl border border-red-200 text-red-700 text-xs font-semibold cursor-pointer"
              >
                <X className="h-3.5 w-3.5" />
                {t('admin.reject')}
              </button>
            )}
          </div>

          {rejectId === s.id && (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                reject.mutate({ id: s.id, reason: rejectReason.trim() });
              }}
              className="flex gap-2"
            >
              <input
                type="text"
                required
                value={rejectReason}
                onChange={(e) => setRejectReason(e.target.value)}
                placeholder={t('admin.reasonPrompt')}
                className="flex-1 rounded-xl border border-[#DFD2C3] px-3 py-2 text-xs"
              />
              <button
                type="submit"
                disabled={reject.isPending}
                className="px-4 py-2 rounded-xl bg-red-600 text-white text-xs font-semibold cursor-pointer"
              >
                {t('common.submit')}
              </button>
            </form>
          )}
        </div>
      ))}
    </div>
  );
}

function AdminProductsTab() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [removeId, setRemoveId] = useState<number | null>(null);
  const [removeReason, setRemoveReason] = useState('');
  const [actionError, setActionError] = useState<string | null>(null);

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['admin-products'],
    queryFn: async () => (await api.get<ProductDto[]>('/api/admin/products')).data,
  });

  const approve = useMutation({
    mutationFn: (id: number) => api.post(`/api/admin/products/${id}/approve`),
    onSuccess: () => {
      setActionError(null);
      void queryClient.invalidateQueries({ queryKey: ['admin-products'] });
      void queryClient.invalidateQueries({ queryKey: ['feed'] });
    },
    onError: (err) => setActionError(getApiErrorMessage(err)),
  });

  const remove = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) =>
      api.post(`/api/admin/products/${id}/remove`, { reason }),
    onSuccess: () => {
      setRemoveId(null);
      setRemoveReason('');
      setActionError(null);
      void queryClient.invalidateQueries({ queryKey: ['admin-products'] });
      void queryClient.invalidateQueries({ queryKey: ['feed'] });
    },
    onError: (err) => setActionError(getApiErrorMessage(err)),
  });

  if (isLoading) return <LoadingState />;
  if (isError) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;
  if (!data || data.length === 0) return <EmptyState title={t('common.empty')} />;

  return (
    <div className="space-y-3">
      {actionError && <ErrorState message={actionError} />}
      {data.map((p) => (
        <div key={p.id} className="rounded-2xl border border-[#E7DDD1] bg-white p-4 space-y-3">
          <div className="flex flex-wrap items-start justify-between gap-2">
            <div>
              <h2 className="font-semibold text-sm text-[#1F1A17]">
                #{p.id} {p.title}
              </h2>
              <p className="text-xs text-[#6B5E54]">
                {p.sellerName} • {p.categoryName} • {formatRupees(p.pricePaise)} • Stock: {p.stock}
              </p>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-[#F1EAE0] text-xs font-bold">{p.status}</span>
          </div>

          <div className="flex flex-wrap gap-2">
            {p.status !== 'LIVE' && (
              <button
                type="button"
                onClick={() => approve.mutate(p.id)}
                disabled={approve.isPending}
                className="inline-flex items-center gap-1 px-3.5 py-2 rounded-xl bg-[#2F5D50] text-white text-xs font-semibold cursor-pointer"
              >
                <Check className="h-3.5 w-3.5" />
                {t('admin.approve')}
              </button>
            )}
            {p.status !== 'REMOVED' && (
              <button
                type="button"
                onClick={() => setRemoveId(removeId === p.id ? null : p.id)}
                className="inline-flex items-center gap-1 px-3.5 py-2 rounded-xl border border-red-200 text-red-700 text-xs font-semibold cursor-pointer"
              >
                <Trash2 className="h-3.5 w-3.5" />
                {t('admin.remove')}
              </button>
            )}
          </div>

          {removeId === p.id && (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                remove.mutate({ id: p.id, reason: removeReason.trim() });
              }}
              className="flex gap-2"
            >
              <input
                type="text"
                required
                value={removeReason}
                onChange={(e) => setRemoveReason(e.target.value)}
                placeholder={t('admin.reasonPrompt')}
                className="flex-1 rounded-xl border border-[#DFD2C3] px-3 py-2 text-xs"
              />
              <button
                type="submit"
                disabled={remove.isPending}
                className="px-4 py-2 rounded-xl bg-red-600 text-white text-xs font-semibold cursor-pointer"
              >
                {t('common.submit')}
              </button>
            </form>
          )}
        </div>
      ))}
    </div>
  );
}

function AdminReportsTab() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const [notes, setNotes] = useState<Record<number, string>>({});

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['admin-reports'],
    queryFn: async () => (await api.get<ReportDto[]>('/api/admin/reports')).data,
  });

  const resolve = useMutation({
    mutationFn: ({ id, status, removeProduct }: { id: number; status: 'DISMISSED' | 'RESOLVED'; removeProduct: boolean }) =>
      api.post(`/api/admin/reports/${id}/resolve`, {
        status,
        adminNotes: notes[id]?.trim() || undefined,
        removeProduct,
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['admin-reports'] });
      void queryClient.invalidateQueries({ queryKey: ['admin-products'] });
    },
  });

  if (isLoading) return <LoadingState />;
  if (isError) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;
  if (!data || data.length === 0) return <EmptyState title={t('common.empty')} />;

  return (
    <div className="space-y-3">
      {data.map((r) => (
        <div key={r.id} className="rounded-2xl border border-[#E7DDD1] bg-white p-4 space-y-2.5">
          <div className="flex items-start justify-between gap-2">
            <div>
              <h2 className="font-semibold text-sm text-[#1F1A17]">
                {r.productTitle} (#{r.productId})
              </h2>
              <p className="text-xs text-[#6B5E54]">Reported by {r.reporterName}</p>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-[#F1EAE0] text-xs font-bold">{r.status}</span>
          </div>
          <p className="text-sm text-[#3F3630]">{r.reason}</p>

          {r.status === 'OPEN' && (
            <div className="space-y-2 pt-1">
              <input
                type="text"
                value={notes[r.id] ?? ''}
                onChange={(e) => setNotes((prev) => ({ ...prev, [r.id]: e.target.value }))}
                placeholder="Admin notes (optional)"
                className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-xs"
              />
              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => resolve.mutate({ id: r.id, status: 'DISMISSED', removeProduct: false })}
                  className="px-3.5 py-2 rounded-xl border border-[#DFD2C3] text-xs font-semibold cursor-pointer"
                >
                  {t('admin.dismiss')}
                </button>
                <button
                  type="button"
                  onClick={() => resolve.mutate({ id: r.id, status: 'RESOLVED', removeProduct: true })}
                  className="px-3.5 py-2 rounded-xl bg-red-600 text-white text-xs font-semibold cursor-pointer"
                >
                  {t('admin.removeAndResolve')}
                </button>
              </div>
            </div>
          )}
        </div>
      ))}
    </div>
  );
}

function AdminCategoriesTab() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();

  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [defaultReturnable, setDefaultReturnable] = useState(true);
  const [defaultDays, setDefaultDays] = useState(7);
  const [maxDays, setMaxDays] = useState(14);
  const [formError, setFormError] = useState<string | null>(null);

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['admin-categories'],
    queryFn: async () => (await api.get<CategoryDto[]>('/api/admin/categories')).data,
  });

  const createCat = useMutation({
    mutationFn: () =>
      api.post('/api/admin/categories', {
        name: name.trim(),
        description: description.trim() || undefined,
        defaultReturnable,
        defaultDays: defaultReturnable ? defaultDays : 0,
        maxDays: defaultReturnable ? maxDays : 0,
      }),
    onSuccess: () => {
      setName('');
      setDescription('');
      setFormError(null);
      void queryClient.invalidateQueries({ queryKey: ['admin-categories'] });
      void queryClient.invalidateQueries({ queryKey: ['categories'] });
    },
    onError: (err) => setFormError(getApiErrorMessage(err)),
  });

  const updateDefaults = useMutation({
    mutationFn: (c: CategoryDto) =>
      api.put(`/api/admin/categories/${c.id}/return-defaults`, {
        defaultReturnable: !c.defaultReturnable,
        defaultDays: !c.defaultReturnable ? 7 : 0,
        maxDays: !c.defaultReturnable ? 14 : 0,
      }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['admin-categories'] });
      void queryClient.invalidateQueries({ queryKey: ['categories'] });
    },
  });

  function handleCreate(e: FormEvent) {
    e.preventDefault();
    createCat.mutate();
  }

  return (
    <div className="space-y-6">
      <form onSubmit={handleCreate} className="rounded-2xl border border-[#E7DDD1] bg-white p-5 space-y-3">
        <h2 className="font-semibold text-base text-[#1F1A17]">{t('admin.createCategory')}</h2>
        {formError && <p className="text-xs text-red-700">{formError}</p>}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <input
            type="text"
            required
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder={t('admin.categoryName')}
            className="rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
          />
          <input
            type="text"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder={t('seller.productDescription')}
            className="rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
          />
        </div>

        <div className="flex flex-wrap items-center gap-4 text-xs">
          <label className="inline-flex items-center gap-2 cursor-pointer">
            <input
              type="checkbox"
              checked={defaultReturnable}
              onChange={(e) => setDefaultReturnable(e.target.checked)}
              className="h-4 w-4 accent-[#C2593F]"
            />
            {t('admin.defaultReturnable')}
          </label>
          {defaultReturnable && (
            <>
              <label className="flex items-center gap-1.5">
                <span>{t('admin.defaultDays')}</span>
                <input
                  type="number"
                  min={1}
                  max={60}
                  value={defaultDays}
                  onChange={(e) => setDefaultDays(Number(e.target.value))}
                  className="w-16 rounded-lg border border-[#DFD2C3] px-2 py-1"
                />
              </label>
              <label className="flex items-center gap-1.5">
                <span>{t('admin.maxDays')}</span>
                <input
                  type="number"
                  min={1}
                  max={60}
                  value={maxDays}
                  onChange={(e) => setMaxDays(Number(e.target.value))}
                  className="w-16 rounded-lg border border-[#DFD2C3] px-2 py-1"
                />
              </label>
            </>
          )}
        </div>

        <button
          type="submit"
          disabled={createCat.isPending}
          className="px-4 py-2 rounded-xl bg-[#C2593F] text-white text-xs font-semibold cursor-pointer"
        >
          {t('admin.createCategory')}
        </button>
      </form>

      {isLoading ? (
        <LoadingState />
      ) : isError ? (
        <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />
      ) : !data || data.length === 0 ? (
        <EmptyState title={t('common.empty')} />
      ) : (
        <div className="space-y-2.5">
          {data.map((c) => (
            <div key={c.id} className="rounded-2xl border border-[#E7DDD1] bg-white p-4 flex flex-wrap items-center justify-between gap-3">
              <div>
                <h3 className="font-semibold text-sm text-[#1F1A17]">{c.name}</h3>
                <p className="text-xs text-[#6B5E54]">
                  {c.defaultReturnable
                    ? `Returnable default: ${c.defaultReturnDays}d (max ${c.maxReturnDays}d)`
                    : 'Non-returnable by default'}
                </p>
              </div>
              <button
                type="button"
                onClick={() => updateDefaults.mutate(c)}
                className="px-3 py-1.5 rounded-xl border border-[#DFD2C3] text-xs font-semibold hover:bg-[#F1EAE0] cursor-pointer"
              >
                Toggle default returnable
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

function AdminCollectionsTab() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();

  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [productIdsRaw, setProductIdsRaw] = useState('');
  const [formError, setFormError] = useState<string | null>(null);

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['admin-collections'],
    queryFn: async () => (await api.get<CollectionDto[]>('/api/admin/collections')).data,
  });

  const createCollection = useMutation({
    mutationFn: () => {
      const ids = productIdsRaw
        .split(',')
        .map((s) => Number(s.trim()))
        .filter((n) => Number.isFinite(n) && n > 0);
      return api.post('/api/admin/collections', {
        name: name.trim(),
        description: description.trim() || undefined,
        startDate: new Date(startDate).toISOString(),
        endDate: new Date(endDate).toISOString(),
        active: true,
        productIds: ids,
      });
    },
    onSuccess: () => {
      setName('');
      setDescription('');
      setProductIdsRaw('');
      setFormError(null);
      void queryClient.invalidateQueries({ queryKey: ['admin-collections'] });
      void queryClient.invalidateQueries({ queryKey: ['collections', 'active'] });
    },
    onError: (err) => setFormError(getApiErrorMessage(err)),
  });

  return (
    <div className="space-y-6">
      <form
        onSubmit={(e) => {
          e.preventDefault();
          createCollection.mutate();
        }}
        className="rounded-2xl border border-[#E7DDD1] bg-white p-5 space-y-3"
      >
        <h2 className="font-semibold text-base text-[#1F1A17]">{t('admin.createCollection')}</h2>
        {formError && <p className="text-xs text-red-700">{formError}</p>}

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <input
            type="text"
            required
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder={t('admin.collectionName')}
            className="rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
          />
          <input
            type="text"
            value={productIdsRaw}
            onChange={(e) => setProductIdsRaw(e.target.value)}
            placeholder={t('admin.productIdsComma')}
            className="rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
          />
        </div>

        <input
          type="text"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          placeholder={t('seller.productDescription')}
          className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
        />

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <label className="block space-y-1 text-xs">
            <span>{t('admin.startDate')}</span>
            <input
              type="datetime-local"
              required
              value={startDate}
              onChange={(e) => setStartDate(e.target.value)}
              className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
            />
          </label>
          <label className="block space-y-1 text-xs">
            <span>{t('admin.endDate')}</span>
            <input
              type="datetime-local"
              required
              value={endDate}
              onChange={(e) => setEndDate(e.target.value)}
              className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
            />
          </label>
        </div>

        <button
          type="submit"
          disabled={createCollection.isPending}
          className="px-4 py-2 rounded-xl bg-[#C2593F] text-white text-xs font-semibold cursor-pointer"
        >
          {t('admin.createCollection')}
        </button>
      </form>

      {isLoading ? (
        <LoadingState />
      ) : isError ? (
        <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />
      ) : !data || data.length === 0 ? (
        <EmptyState title={t('common.empty')} />
      ) : (
        <div className="space-y-3">
          {data.map((col) => (
            <div key={col.id} className="rounded-2xl border border-[#E7DDD1] bg-white p-4">
              <div className="flex items-center justify-between">
                <h3 className="font-semibold text-sm text-[#1F1A17]">{col.name}</h3>
                <span className="text-xs font-semibold px-2.5 py-0.5 rounded-full bg-[#F1EAE0]">
                  {col.products.length} items
                </span>
              </div>
              <p className="text-xs text-[#6B5E54] mt-1">
                {new Date(col.startDate).toLocaleDateString()} → {new Date(col.endDate).toLocaleDateString()}
              </p>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

function AdminChatbotTab() {
  const { t } = useTranslation();
  const [ingestResult, setIngestResult] = useState<PolicyIngestResponse | null>(null);
  const [ingestError, setIngestError] = useState<string | null>(null);

  const ingest = useMutation({
    mutationFn: async () => (await api.post<PolicyIngestResponse>('/api/admin/chatbot/ingest')).data,
    onSuccess: (res) => {
      setIngestResult(res);
      setIngestError(null);
    },
    onError: (err) => setIngestError(getApiErrorMessage(err)),
  });

  const { data: logs, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['admin-chat-logs'],
    queryFn: async () => (await api.get<ChatLogDto[]>('/api/admin/chatbot/logs')).data,
  });

  return (
    <div className="space-y-6">
      <div className="rounded-2xl border border-[#E7DDD1] bg-white p-5 space-y-3">
        <button
          type="button"
          onClick={() => ingest.mutate()}
          disabled={ingest.isPending}
          className="inline-flex items-center gap-2 px-5 py-3 rounded-xl bg-[#2F5D50] text-white text-sm font-semibold hover:bg-[#24493F] disabled:opacity-60 cursor-pointer"
        >
          <Sparkles className="h-4 w-4" />
          {ingest.isPending ? t('common.loading') : t('admin.ingestPolicies')}
        </button>

        {ingestResult && (
          <p className="text-sm font-medium text-[#2F5D50]">
            {t('admin.ingestSuccess', { files: ingestResult.filesProcessed, chunks: ingestResult.chunksIndexed })}
          </p>
        )}
        {ingestError && <p className="text-sm font-medium text-red-700">{ingestError}</p>}
      </div>

      {isLoading ? (
        <LoadingState />
      ) : isError ? (
        <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />
      ) : !logs || logs.length === 0 ? (
        <EmptyState title={t('common.empty')} />
      ) : (
        <div className="space-y-2.5">
          {logs.map((log) => (
            <div key={log.id} className="rounded-2xl border border-[#E7DDD1] bg-white p-4 space-y-1 text-xs">
              <div className="flex justify-between text-[#6B5E54]">
                <span className="font-bold">
                  {log.intent} {log.refused ? '• REFUSED' : ''}
                </span>
                <span>{new Date(log.createdAt).toLocaleString()}</span>
              </div>
              <p className="font-semibold text-[#1F1A17]">Q: {log.question}</p>
              <p className="text-[#5A4E45]">A: {log.answer}</p>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

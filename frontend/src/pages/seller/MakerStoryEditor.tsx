import { useState } from 'react';
import type { FormEvent } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { api, getApiErrorMessage } from '../../api/client';
import { ErrorState, LoadingState } from '../../components/StateViews';
import type { MakerStoryDto } from '../../types/api';

export function MakerStoryEditor({ sellerId }: { sellerId: number }) {
  const queryClient = useQueryClient();

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['maker-story', sellerId],
    queryFn: async () => (await api.get<MakerStoryDto>(`/api/sellers/${sellerId}/story`)).data,
  });

  if (isLoading) return <LoadingState />;
  if (isError || !data) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;

  return (
    <MakerStoryForm
      initialStory={data}
      onSaved={() => void queryClient.invalidateQueries({ queryKey: ['maker-story', sellerId] })}
    />
  );
}

function MakerStoryForm({
  initialStory,
  onSaved,
}: {
  initialStory: MakerStoryDto;
  onSaved: () => void;
}) {
  const { t } = useTranslation();
  const [place, setPlace] = useState(initialStory.place ?? '');
  const [photoUrl, setPhotoUrl] = useState(initialStory.photoUrl ?? '');
  const [story, setStory] = useState(initialStory.story ?? '');
  const [howMade, setHowMade] = useState(initialStory.howMade ?? '');
  const [saving, setSaving] = useState(false);
  const [statusMsg, setStatusMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setSaving(true);
    setStatusMsg(null);
    setErrorMsg(null);
    try {
      await api.put('/api/sellers/me/story', {
        place: place.trim(),
        photoUrl: photoUrl.trim() || undefined,
        story: story.trim(),
        howMade: howMade.trim(),
      });
      setStatusMsg('Maker Story saved.');
      onSaved();
    } catch (err) {
      setErrorMsg(getApiErrorMessage(err));
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="rounded-2xl border border-[#E7DDD1] bg-white p-5 space-y-4">
      <h2 className="text-lg font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
        {t('seller.storyEditorTitle')}
      </h2>

      {statusMsg && <p className="text-sm font-medium text-[#2F5D50]">{statusMsg}</p>}
      {errorMsg && <p className="text-sm font-medium text-red-700">{errorMsg}</p>}

      <label className="block space-y-1">
        <span className="text-xs font-medium text-[#5A4E45]">{t('seller.storyPlace')}</span>
        <input
          type="text"
          required
          value={place}
          onChange={(e) => setPlace(e.target.value)}
          className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
        />
      </label>

      <label className="block space-y-1">
        <span className="text-xs font-medium text-[#5A4E45]">{t('seller.storyPhotoUrl')}</span>
        <input
          type="url"
          value={photoUrl}
          onChange={(e) => setPhotoUrl(e.target.value)}
          placeholder="https://..."
          className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
        />
      </label>

      <label className="block space-y-1">
        <span className="text-xs font-medium text-[#5A4E45]">{t('seller.storyText')}</span>
        <textarea
          required
          rows={4}
          value={story}
          onChange={(e) => setStory(e.target.value)}
          className="w-full rounded-xl border border-[#DFD2C3] p-3 text-sm"
        />
      </label>

      <label className="block space-y-1">
        <span className="text-xs font-medium text-[#5A4E45]">{t('seller.howMade')}</span>
        <textarea
          required
          rows={4}
          value={howMade}
          onChange={(e) => setHowMade(e.target.value)}
          className="w-full rounded-xl border border-[#DFD2C3] p-3 text-sm"
        />
      </label>

      <button
        type="submit"
        disabled={saving}
        className="px-5 py-2.5 rounded-xl bg-[#C2593F] text-white text-sm font-semibold hover:bg-[#A1442D] disabled:opacity-60 cursor-pointer"
      >
        {saving ? t('common.loading') : t('seller.saveStory')}
      </button>
    </form>
  );
}

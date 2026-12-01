import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { BrowserRouter, Route, Routes } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import './i18n';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      staleTime: 30_000,
    },
  },
});

function StageOneHome() {
  const { t } = useTranslation();
  return (
    <main className="min-h-screen flex items-center justify-center p-6">
      <div className="max-w-md w-full rounded-2xl bg-white p-6 shadow-sm border border-[#E7DDD1] text-center space-y-2">
        <h1 className="text-3xl font-bold text-[#C2593F]" style={{ fontFamily: 'var(--font-display)' }}>
          {t('brand')}
        </h1>
        <p className="text-sm text-[#6B5E54]">{t('tagline')}</p>
      </div>
    </main>
  );
}

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Routes>
          <Route path="*" element={<StageOneHome />} />
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  );
}

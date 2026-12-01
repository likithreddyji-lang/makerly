import { useTranslation } from 'react-i18next';
import { setAppLanguage } from '../i18n';

const LANGUAGES: Array<{ code: 'en' | 'te' | 'hi'; label: string }> = [
  { code: 'en', label: 'EN' },
  { code: 'te', label: 'తెలుగు' },
  { code: 'hi', label: 'हिन्दी' },
];

export function LanguageSwitcher() {
  const { i18n } = useTranslation();

  return (
    <div className="inline-flex items-center rounded-full bg-[#F1EAE0] p-1" role="group" aria-label="Language selector">
      {LANGUAGES.map((lang) => {
        const active = i18n.language === lang.code;
        return (
          <button
            key={lang.code}
            type="button"
            onClick={() => setAppLanguage(lang.code)}
            aria-pressed={active}
            className={`tap-sm px-2.5 py-1 rounded-full text-xs font-semibold transition-colors cursor-pointer ${
              active
                ? 'bg-[#C2593F] text-white shadow-xs'
                : 'text-[#5A4E45] hover:text-[#1F1A17]'
            }`}
          >
            {lang.label}
          </button>
        );
      })}
    </div>
  );
}

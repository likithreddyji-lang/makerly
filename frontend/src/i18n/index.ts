import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import { en } from './en';
import { te } from './te';
import { hi } from './hi';

const LANG_KEY = 'makerly_lang';

function detectInitialLang(): string {
  try {
    const saved = window.localStorage.getItem(LANG_KEY);
    if (saved === 'en' || saved === 'te' || saved === 'hi') {
      return saved;
    }
  } catch {
    // ignore storage errors
  }
  return 'en';
}

void i18n.use(initReactI18next).init({
  resources: {
    en: { translation: en },
    te: { translation: te },
    hi: { translation: hi },
  },
  lng: detectInitialLang(),
  fallbackLng: 'en',
  interpolation: {
    escapeValue: false,
  },
});

export function setAppLanguage(lng: 'en' | 'te' | 'hi') {
  void i18n.changeLanguage(lng);
  try {
    window.localStorage.setItem(LANG_KEY, lng);
  } catch {
    // ignore
  }
}

export default i18n;

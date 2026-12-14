import type { CardapioResponse } from '../types/api';

export type BeverageCategory = 'all' | 'coffee' | 'milk' | 'chocolate';

export interface CategoryOption {
  id: BeverageCategory;
  label: string;
}

export const BEVERAGE_CATEGORIES: CategoryOption[] = [
  { id: 'all', label: 'Todos' },
  { id: 'coffee', label: 'Cafés' },
  { id: 'milk', label: 'Com Leite' },
  { id: 'chocolate', label: 'Chocolate' },
];

/**
 * Classifies a beverage from the Spring Boot catalog into a display category
 * based on its name without altering backend contracts.
 */
export function getBeverageCategory(nome: string): Exclude<BeverageCategory, 'all'> {
  const normalized = nome.toLowerCase();
  if (normalized.includes('chocolate') && !normalized.includes('cappuccino')) {
    return 'chocolate';
  }
  if (normalized.includes('leite') || normalized.includes('cappuccino') || normalized.includes('latte')) {
    return 'milk';
  }
  return 'coffee';
}

export function filterBeveragesByCategory(
  cardapio: CardapioResponse[],
  category: BeverageCategory
): CardapioResponse[] {
  if (category === 'all') return cardapio;
  return cardapio.filter((item) => getBeverageCategory(item.nome) === category);
}

/**
 * Minimalist line icon for each category tab.
 */
export function CategoryIcon({ category }: { category: BeverageCategory }) {
  switch (category) {
    case 'all':
      return (
        <svg viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="1.4" aria-hidden="true">
          <rect x="2.5" y="2.5" width="4.5" height="4.5" rx="1" />
          <rect x="9" y="2.5" width="4.5" height="4.5" rx="1" />
          <rect x="2.5" y="9" width="4.5" height="4.5" rx="1" />
          <rect x="9" y="9" width="4.5" height="4.5" rx="1" />
        </svg>
      );
    case 'coffee':
      return (
        <svg viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="1.4" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
          <path d="M3 6h8v4.5a3.5 3.5 0 0 1-3.5 3.5h-1A3.5 3.5 0 0 1 3 10.5V6Z" />
          <path d="M11 7h1.25a1.75 1.75 0 0 1 0 3.5H11" />
          <path d="M5.5 2.5c0 .9-.7 1.2-.7 2M8.2 2.5c0 .9-.7 1.2-.7 2" />
        </svg>
      );
    case 'milk':
      return (
        <svg viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="1.4" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
          <path d="M4.5 5.5h7l-.7 7.2a1.2 1.2 0 0 1-1.2 1.1H6.4a1.2 1.2 0 0 1-1.2-1.1L4.5 5.5Z" />
          <path d="M4 5.5c.3-1.4 1.5-2.2 4-2.2s3.7.8 4 2.2" />
        </svg>
      );
    case 'chocolate':
      return (
        <svg viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="1.4" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
          <path d="M3.5 6.5h9v4a4 4 0 0 1-4 4h-1a4 4 0 0 1-4-4v-4Z" />
          <path d="M5 6.5c.5-1.5 1.7-2.2 3-2.2s2.5.7 3 2.2" />
          <path d="M6.5 2.3l1.5 1.2 1.5-1.2" />
        </svg>
      );
  }
}

/**
 * Clean, studio-lit minimalist product illustration for each beverage.
 */
export function BeverageIllustration({ nome }: { nome: string }) {
  const normalized = nome.toLowerCase();

  if (normalized.includes('expresso')) {
    return (
      <svg viewBox="0 0 40 40" fill="none" aria-hidden="true">
        <ellipse cx="20" cy="31.5" rx="11" ry="2.2" fill="#E8E4DC" />
        <path d="M12.5 17h13v7.5a6.5 6.5 0 0 1-13 0V17Z" fill="#FFFFFF" stroke="#1E1E1E" strokeWidth="1.3" />
        <path d="M25.5 18.5h2.2a2.3 2.3 0 0 1 0 4.6h-2.2" stroke="#1E1E1E" strokeWidth="1.3" strokeLinecap="round" />
        <ellipse cx="19" cy="17" rx="6.5" ry="1.8" fill="#5C3A21" stroke="#1E1E1E" strokeWidth="1.2" />
        <ellipse cx="19" cy="16.8" rx="4.2" ry="0.9" fill="#B88456" opacity="0.65" />
      </svg>
    );
  }

  if (normalized.includes('longo')) {
    return (
      <svg viewBox="0 0 40 40" fill="none" aria-hidden="true">
        <ellipse cx="20" cy="32.5" rx="10.5" ry="2" fill="#E8E4DC" />
        <path d="M12 13h14v12a6.5 6.5 0 0 1-6.5 6.5h-1A6.5 6.5 0 0 1 12 25V13Z" fill="#FFFFFF" stroke="#1E1E1E" strokeWidth="1.3" />
        <path d="M26 15.5h2.5a2.8 2.8 0 0 1 0 5.6H26" stroke="#1E1E1E" strokeWidth="1.3" strokeLinecap="round" />
        <ellipse cx="19" cy="13" rx="7" ry="2" fill="#472B17" stroke="#1E1E1E" strokeWidth="1.2" />
        <path d="M16.5 8.5c0 1.2-.8 1.6-.8 2.7M21.5 8.5c0 1.2-.8 1.6-.8 2.7" stroke="#9E988E" strokeWidth="1.2" strokeLinecap="round" />
      </svg>
    );
  }

  if (normalized.includes('leite')) {
    return (
      <svg viewBox="0 0 40 40" fill="none" aria-hidden="true">
        <ellipse cx="20" cy="33" rx="9.5" ry="1.9" fill="#E8E4DC" />
        <path d="M13 12h14l-1.3 17a2.5 2.5 0 0 1-2.5 2.3h-6.4a2.5 2.5 0 0 1-2.5-2.3L13 12Z" fill="#FFFFFF" stroke="#1E1E1E" strokeWidth="1.3" />
        <path d="M14.3 21.5h11.4l-.6 7.2a1.6 1.6 0 0 1-1.6 1.4h-7a1.6 1.6 0 0 1-1.6-1.4l-.6-7.2Z" fill="#C49A6C" opacity="0.55" />
        <path d="M13.7 15.5h12.6l-.5 6H14.2l-.5-6Z" fill="#F3EFE6" />
        <ellipse cx="20" cy="12" rx="7" ry="1.8" fill="#FAF8F5" stroke="#1E1E1E" strokeWidth="1.2" />
      </svg>
    );
  }

  if (normalized.includes('cappuccino')) {
    return (
      <svg viewBox="0 0 40 40" fill="none" aria-hidden="true">
        <ellipse cx="20" cy="32" rx="11.5" ry="2.2" fill="#E8E4DC" />
        <path d="M11.5 15h15v7.8a7.5 7.5 0 0 1-15 0V15Z" fill="#FFFFFF" stroke="#1E1E1E" strokeWidth="1.3" />
        <path d="M26.5 16.8h2.2a2.5 2.5 0 0 1 0 5h-2.2" stroke="#1E1E1E" strokeWidth="1.3" strokeLinecap="round" />
        <path d="M12 15c1-3.2 3.8-4.5 7-4.5s6 1.3 7 4.5" fill="#F5F1E9" stroke="#1E1E1E" strokeWidth="1.2" />
        <circle cx="17.5" cy="12.7" r="0.7" fill="#6F4E37" />
        <circle cx="20.2" cy="12" r="0.8" fill="#6F4E37" />
        <circle cx="19" cy="13.8" r="0.6" fill="#6F4E37" />
      </svg>
    );
  }

  // Chocolate quente / default specialty beverage
  return (
    <svg viewBox="0 0 40 40" fill="none" aria-hidden="true">
      <ellipse cx="20" cy="32.2" rx="10.5" ry="2" fill="#E8E4DC" />
      <path d="M12 15.5h14v9a6.5 6.5 0 0 1-6.5 6.5h-1A6.5 6.5 0 0 1 12 24.5v-9Z" fill="#FFFFFF" stroke="#1E1E1E" strokeWidth="1.3" />
      <path d="M26 17.5h2.2a2.4 2.4 0 0 1 0 4.8H26" stroke="#1E1E1E" strokeWidth="1.3" strokeLinecap="round" />
      <path d="M12.5 15.5c.8-2.8 3.3-4.2 6.5-4.2s5.7 1.4 6.5 4.2" fill="#5A3623" stroke="#1E1E1E" strokeWidth="1.2" />
      <ellipse cx="19" cy="13.2" rx="3.2" ry="1.4" fill="#FBF9F5" />
    </svg>
  );
}

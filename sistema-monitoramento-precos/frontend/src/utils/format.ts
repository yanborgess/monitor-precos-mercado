import { PriceClassification } from '../types';

export function formatCurrency(value: number | null | undefined): string {
  if (value === null || value === undefined) return '—';
  return value.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

export function formatPercent(value: number | null | undefined): string {
  if (value === null || value === undefined) return '—';
  const sign = value > 0 ? '+' : '';
  return `${sign}${value.toFixed(2).replace('.', ',')}%`;
}

export function getClassificationMeta(classification: PriceClassification): {
  label: string;
  symbol: string;
  badgeClass: string;
} {
  switch (classification) {
    case 'AUMENTOU':
      return { label: 'AUMENTOU', symbol: '▲', badgeClass: 'badge-up' };
    case 'DIMINUIU':
      return { label: 'DIMINUIU', symbol: '▼', badgeClass: 'badge-down' };
    case 'SEM_ALTERACAO':
      return { label: 'SEM ALTERAÇÃO', symbol: '●', badgeClass: 'badge-neutral' };
    case 'NOVO':
      return { label: 'NOVO', symbol: '★', badgeClass: 'badge-new' };
    case 'PENDENTE':
    default:
      return { label: 'PENDENTE', symbol: '⚠', badgeClass: 'badge-pending' };
  }
}

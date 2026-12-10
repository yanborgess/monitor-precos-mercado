import { describe, expect, it } from 'vitest';
import { formatCurrency, formatPercent, getClassificationMeta } from './format';

describe('format utilities', () => {
  it('formata valores monetários em BRL', () => {
    expect(formatCurrency(25.5)).toContain('25,50');
    expect(formatCurrency(null)).toBe('—');
  });

  it('formata percentual de variação com sinal', () => {
    expect(formatPercent(15)).toBe('+15,00%');
    expect(formatPercent(-8.5)).toBe('-8,50%');
    expect(formatPercent(null)).toBe('—');
  });

  it('retorna texto e ícone acessível para cada classificação', () => {
    expect(getClassificationMeta('AUMENTOU')).toEqual({
      label: 'AUMENTOU',
      symbol: '▲',
      badgeClass: 'badge-up',
    });
    expect(getClassificationMeta('DIMINUIU').symbol).toBe('▼');
    expect(getClassificationMeta('SEM_ALTERACAO').symbol).toBe('●');
    expect(getClassificationMeta('NOVO').symbol).toBe('★');
    expect(getClassificationMeta('PENDENTE').symbol).toBe('⚠');
  });
});

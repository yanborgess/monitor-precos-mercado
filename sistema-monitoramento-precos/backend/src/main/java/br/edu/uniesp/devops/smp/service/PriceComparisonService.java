package br.edu.uniesp.devops.smp.service;

import br.edu.uniesp.devops.smp.model.PriceClassification;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PriceComparisonService {

    public record ComparisonResult(
            PriceClassification classification,
            BigDecimal previousPrice,
            BigDecimal currentPrice,
            BigDecimal priceDifference,
            BigDecimal variationPercent
    ) {}

    /**
     * US-08, US-12, US-13, US-14:
     * Classifica o item em AUMENTOU, DIMINUIU, SEM_ALTERACAO, NOVO ou PENDENTE.
     * Variação % = ((atual - anterior) / anterior) * 100, somente com anterior > 0.
     */
    public ComparisonResult evaluate(BigDecimal currentPrice, BigDecimal previousValidPrice, boolean isAssociated) {
        if (!isAssociated || currentPrice == null || currentPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return new ComparisonResult(
                    PriceClassification.PENDENTE,
                    previousValidPrice,
                    currentPrice,
                    null,
                    null
            );
        }

        if (previousValidPrice == null || previousValidPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return new ComparisonResult(
                    PriceClassification.NOVO,
                    null,
                    currentPrice.setScale(2, RoundingMode.HALF_UP),
                    null,
                    null
            );
        }

        BigDecimal prev = previousValidPrice.setScale(2, RoundingMode.HALF_UP);
        BigDecimal curr = currentPrice.setScale(2, RoundingMode.HALF_UP);
        BigDecimal diff = curr.subtract(prev).setScale(2, RoundingMode.HALF_UP);

        BigDecimal variationPercent = diff
                .multiply(BigDecimal.valueOf(100))
                .divide(prev, 2, RoundingMode.HALF_UP);

        PriceClassification classification;
        int cmp = curr.compareTo(prev);
        if (cmp > 0) {
            classification = PriceClassification.AUMENTOU;
        } else if (cmp < 0) {
            classification = PriceClassification.DIMINUIU;
        } else {
            classification = PriceClassification.SEM_ALTERACAO;
        }

        return new ComparisonResult(classification, prev, curr, diff, variationPercent);
    }
}

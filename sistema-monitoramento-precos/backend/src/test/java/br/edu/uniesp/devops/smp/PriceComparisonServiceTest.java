package br.edu.uniesp.devops.smp;

import br.edu.uniesp.devops.smp.model.PriceClassification;
import br.edu.uniesp.devops.smp.service.PriceComparisonService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PriceComparisonServiceTest {

    private final PriceComparisonService service = new PriceComparisonService();

    @Test
    void deveClassificarAumentoECalcularVariacaoPercentual() {
        var res = service.evaluate(new BigDecimal("25.00"), new BigDecimal("20.00"), true);
        assertEquals(PriceClassification.AUMENTOU, res.classification());
        assertEquals(new BigDecimal("5.00"), res.priceDifference());
        assertEquals(new BigDecimal("25.00"), res.variationPercent());
    }

    @Test
    void deveClassificarReducaoECalcularVariacaoNegativa() {
        var res = service.evaluate(new BigDecimal("18.00"), new BigDecimal("20.00"), true);
        assertEquals(PriceClassification.DIMINUIU, res.classification());
        assertEquals(new BigDecimal("-2.00"), res.priceDifference());
        assertEquals(new BigDecimal("-10.00"), res.variationPercent());
    }

    @Test
    void deveClassificarSemAlteracaoQuandoPrecoIgual() {
        var res = service.evaluate(new BigDecimal("20.00"), new BigDecimal("20.00"), true);
        assertEquals(PriceClassification.SEM_ALTERACAO, res.classification());
        assertEquals(new BigDecimal("0.00"), res.priceDifference());
        assertEquals(new BigDecimal("0.00"), res.variationPercent());
    }

    @Test
    void deveClassificarNovoSemCalcularPercentualNaPrimeiraOcorrencia() {
        var res = service.evaluate(new BigDecimal("15.90"), null, true);
        assertEquals(PriceClassification.NOVO, res.classification());
        assertNull(res.previousPrice());
        assertNull(res.priceDifference());
        assertNull(res.variationPercent());
    }

    @Test
    void deveClassificarPendenteQuandoPrecoZeroOuAusente() {
        var resZero = service.evaluate(BigDecimal.ZERO, new BigDecimal("10.00"), true);
        assertEquals(PriceClassification.PENDENTE, resZero.classification());
        assertNull(resZero.variationPercent());

        var resNull = service.evaluate(null, new BigDecimal("10.00"), true);
        assertEquals(PriceClassification.PENDENTE, resNull.classification());
    }

    @Test
    void deveClassificarPendenteQuandoAssociacaoPendente() {
        var resUnassociated = service.evaluate(new BigDecimal("12.50"), null, false);
        assertEquals(PriceClassification.PENDENTE, resUnassociated.classification());
        assertNull(resUnassociated.variationPercent());
    }
}

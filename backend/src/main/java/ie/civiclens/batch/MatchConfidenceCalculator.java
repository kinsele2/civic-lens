package ie.civiclens.batch;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

@Component
public class MatchConfidenceCalculator {

    private static final BigDecimal TOLERANCE = new BigDecimal("0.15");
    private static final BigDecimal ONE = BigDecimal.ONE;
    private static final MathContext MC = new MathContext(10, RoundingMode.HALF_UP);

    /**
     * Computes a match confidence score [0.000, 1.000] between a contract award
     * and the proportional share of the AFS actual spend.
     *
     * @param contractAwarded  awarded amount on the single contract
     * @param afsActual        total AFS actual spend for the council/category/year
     * @param contractCount    number of contracts in this council/category/year
     */
    public BigDecimal compute(BigDecimal contractAwarded, BigDecimal afsActual, int contractCount) {
        if (contractAwarded == null || afsActual == null
                || contractAwarded.compareTo(BigDecimal.ZERO) == 0
                || afsActual.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal proportionalShare = afsActual.divide(
            BigDecimal.valueOf(contractCount), MC
        );

        BigDecimal ratio = contractAwarded.divide(proportionalShare, MC);
        BigDecimal deviation = ratio.subtract(ONE).abs();

        if (deviation.compareTo(TOLERANCE) > 0) {
            return BigDecimal.ZERO;
        }

        // confidence = 1 - (deviation / tolerance), scaled to [0, 1]
        BigDecimal confidence = ONE.subtract(deviation.divide(TOLERANCE, MC));
        return confidence.setScale(3, RoundingMode.HALF_UP);
    }
}

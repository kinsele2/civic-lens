package ie.civiclens.batch;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MatchConfidenceCalculatorTest {

    private final MatchConfidenceCalculator calc = new MatchConfidenceCalculator();

    @Test
    void perfectMatchYieldsHighConfidence() {
        // Contract awarded €500k, AFS shows €500k actual → identical
        BigDecimal confidence = calc.compute(
            new BigDecimal("500000"),   // contract awarded
            new BigDecimal("500000"),   // AFS actual
            1                           // contracts in year
        );
        assertThat(confidence).isEqualByComparingTo(new BigDecimal("1.000"));
    }

    @Test
    void contractJustInsideToleranceYieldsPositiveConfidence() {
        // 14% over: awarded = 114000, AFS = 100000 → just within 15% tolerance
        BigDecimal confidence = calc.compute(
            new BigDecimal("114000"),
            new BigDecimal("100000"),
            1
        );
        assertThat(confidence).isGreaterThan(BigDecimal.ZERO);
    }

    @Test
    void contractAtExactToleranceBoundaryYieldsZeroConfidence() {
        // exactly 15%: awarded = 115000, AFS = 100000 → confidence = 1-(0.15/0.15) = 0
        BigDecimal confidence = calc.compute(
            new BigDecimal("115000"),
            new BigDecimal("100000"),
            1
        );
        assertThat(confidence).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void contractJustOverToleranceYieldsZeroConfidence() {
        // 16% over: awarded = 116000, AFS = 100000 → outside tolerance
        BigDecimal confidence = calc.compute(
            new BigDecimal("116000"),
            new BigDecimal("100000"),
            1
        );
        assertThat(confidence).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void multipleContractsReduceProportionalShare() {
        // 3 contracts total, each ~€333k, AFS total €1M → each is a 1/3 share
        // Contract awarded €350k, proportional share = 1M/3 = 333k → within 15%
        BigDecimal confidence = calc.compute(
            new BigDecimal("350000"),
            new BigDecimal("1000000"),
            3
        );
        assertThat(confidence).isGreaterThan(BigDecimal.ZERO);
    }

    @Test
    void zeroAfsAmountYieldsZeroConfidence() {
        BigDecimal confidence = calc.compute(
            new BigDecimal("100000"),
            BigDecimal.ZERO,
            1
        );
        assertThat(confidence).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void zeroContractAmountYieldsZeroConfidence() {
        BigDecimal confidence = calc.compute(
            BigDecimal.ZERO,
            new BigDecimal("100000"),
            1
        );
        assertThat(confidence).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void confidenceScaleIsWithinZeroToOne() {
        BigDecimal[] testAmounts = {
            new BigDecimal("100000"),
            new BigDecimal("200000"),
            new BigDecimal("50000"),
            new BigDecimal("500000")
        };
        for (BigDecimal amount : testAmounts) {
            BigDecimal c = calc.compute(amount, new BigDecimal("300000"), 2);
            assertThat(c).isBetween(BigDecimal.ZERO, new BigDecimal("1.000"));
        }
    }

    @ParameterizedTest(name = "contract={0}, afs={1}, count={2} → withinTolerance={3}")
    @CsvSource({
        "100000, 100000, 1, true",
        "110000, 100000, 1, true",
        "86000,  100000, 1, true",
        "120000, 100000, 1, false",
        "80000,  100000, 1, false"
    })
    void toleranceBoundary(String contract, String afs, int count, boolean withinTolerance) {
        BigDecimal confidence = calc.compute(
            new BigDecimal(contract),
            new BigDecimal(afs),
            count
        );
        if (withinTolerance) {
            assertThat(confidence).isGreaterThan(BigDecimal.ZERO);
        } else {
            assertThat(confidence).isEqualByComparingTo(BigDecimal.ZERO);
        }
    }
}

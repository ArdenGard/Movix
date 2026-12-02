package movix.rl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ai.djl.ndarray.NDArray;
import ai.djl.ndarray.NDManager;
import ai.djl.ndarray.types.DataType;
import org.junit.jupiter.api.Test;

/** Valores esperados calculados à mão, com eps = 0.2, c1 = 0.5 e c2 = 0.01. */
class PpoLossTest {

    private static final float EPS = 1e-4f;
    private static final float LN2 = (float) Math.log(2);
    private static final PpoConfig CONFIG = PpoConfig.defaults();

    /** Política uniforme em 2 ações para N amostras. */
    private static NDArray uniformLogits(NDManager m, int n) {
        return m.zeros(new ai.djl.ndarray.types.Shape(n, 2));
    }

    private static PpoLoss.Result compute(
            NDManager m,
            NDArray logits,
            float[] values,
            long[] actions,
            float[] oldLogProbs,
            float[] advantages,
            float[] returns) {
        return PpoLoss.compute(
                logits,
                m.create(values),
                m.create(actions),
                m.create(oldLogProbs),
                m.create(advantages),
                m.create(returns),
                CONFIG);
    }

    /** Política uniforme (log-prob = ln 0.5) com log-prob antigo que produz a razão pedida. */
    private static float policyLossForRatio(float ratio, float advantage) {
        try (NDManager m = NDManager.newBaseManager()) {
            float oldLogProb = (float) (Math.log(0.5) - Math.log(ratio));
            return compute(
                            m,
                            uniformLogits(m, 1),
                            new float[] {0f},
                            new long[] {0},
                            new float[] {oldLogProb},
                            new float[] {advantage},
                            new float[] {0f})
                    .metrics()
                    .policyLoss();
        }
    }

    @Test
    void ratioOneGivesMinusMeanAdvantage() {
        try (NDManager m = NDManager.newBaseManager()) {
            float oldLogProb = -LN2;
            PpoLoss.Result result =
                    compute(
                            m,
                            uniformLogits(m, 2),
                            new float[] {0f, 1f},
                            new long[] {0, 1},
                            new float[] {oldLogProb, oldLogProb},
                            new float[] {1f, 3f},
                            new float[] {1f, 3f});

            assertEquals(-2f, result.metrics().policyLoss(), EPS);
            assertEquals(2.5f, result.metrics().valueLoss(), EPS); // (1 + 4) / 2
            assertEquals(LN2, result.metrics().entropy(), EPS);
            assertEquals(DataType.FLOAT32, result.total().getDataType());
            assertEquals(-2f + 0.5f * 2.5f - 0.01f * LN2, result.total().getFloat(), EPS);
            assertEquals(0f, result.metrics().approxKl(), EPS);
            assertEquals(0f, result.metrics().clipFraction(), EPS);
        }
    }

    @Test
    void largeRatioWithPositiveAdvantageIsClipped() {
        // min(2 * 1, 1.2 * 1) = 1.2
        assertEquals(-1.2f, policyLossForRatio(2f, 1f), EPS);
    }

    @Test
    void largeRatioWithNegativeAdvantageIsNotClipped() {
        // min(2 * -1, 1.2 * -1) = -2
        assertEquals(2f, policyLossForRatio(2f, -1f), EPS);
    }

    @Test
    void smallRatioWithPositiveAdvantageIsNotClipped() {
        // min(0.5 * 1, 0.8 * 1) = 0.5
        assertEquals(-0.5f, policyLossForRatio(0.5f, 1f), EPS);
    }

    @Test
    void smallRatioWithNegativeAdvantageIsClipped() {
        // min(0.5 * -1, 0.8 * -1) = -0.8
        assertEquals(0.8f, policyLossForRatio(0.5f, -1f), EPS);
    }

    @Test
    void selectsTheLogProbOfTheTakenAction() {
        try (NDManager m = NDManager.newBaseManager()) {
            NDArray logits =
                    m.create(new float[][] {{(float) Math.log(0.2), (float) Math.log(0.8)}});
            // se a ação errada fosse lida, a razão seria 0.25 e a loss, diferente de -1
            PpoLoss.Result result =
                    compute(
                            m,
                            logits,
                            new float[] {0f},
                            new long[] {1},
                            new float[] {(float) Math.log(0.8)},
                            new float[] {1f},
                            new float[] {0f});
            assertEquals(-1f, result.metrics().policyLoss(), EPS);
        }
    }

    @Test
    void entropyOfSkewedPolicy() {
        try (NDManager m = NDManager.newBaseManager()) {
            NDArray logits =
                    m.create(new float[][] {{(float) Math.log(0.2), (float) Math.log(0.8)}});
            PpoLoss.Result result =
                    compute(
                            m,
                            logits,
                            new float[] {0f},
                            new long[] {1},
                            new float[] {0f},
                            new float[] {1f},
                            new float[] {0f});
            double expected = -(0.2 * Math.log(0.2) + 0.8 * Math.log(0.8));
            assertEquals((float) expected, result.metrics().entropy(), EPS);
        }
    }

    @Test
    void clipFractionCountsRatiosOutsideTheBand() {
        try (NDManager m = NDManager.newBaseManager()) {
            float inside = -LN2;
            float outside = (float) (-LN2 - Math.log(2));
            PpoLoss.Result result =
                    compute(
                            m,
                            uniformLogits(m, 2),
                            new float[] {0f, 0f},
                            new long[] {0, 0},
                            new float[] {inside, outside},
                            new float[] {1f, 1f},
                            new float[] {0f, 0f});
            assertEquals(0.5f, result.metrics().clipFraction(), EPS);
        }
    }

    @Test
    void rejectsValuesWithExtraDimension() {
        try (NDManager m = NDManager.newBaseManager()) {
            assertThrows(
                    IllegalArgumentException.class,
                    () ->
                            PpoLoss.compute(
                                    uniformLogits(m, 2),
                                    m.create(new float[][] {{0f}, {0f}}),
                                    m.create(new long[] {0, 0}),
                                    m.create(new float[] {0f, 0f}),
                                    m.create(new float[] {0f, 0f}),
                                    m.create(new float[] {0f, 0f}),
                                    CONFIG));
        }
    }
}

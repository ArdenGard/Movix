package movix.rl;

import ai.djl.ndarray.NDArray;
import ai.djl.ndarray.NDArrays;
import ai.djl.ndarray.types.DataType;

/**
 * Objetivo do PPO:
 *
 * <pre>
 * r_t    = exp(log pi(a_t|s_t) - logp_antigo_t)
 * L_CLIP = media(min(r_t * A_t, clip(r_t, 1 - eps, 1 + eps) * A_t))
 * L_V    = media((V(s_t) - R_t)^2)
 * H      = media(-soma_a pi(a|s_t) * log pi(a|s_t))
 * L      = -L_CLIP + c1 * L_V - c2 * H
 * </pre>
 */
public final class PpoLoss {

    /** Loss diferenciável e métricas já convertidas para valores Java. */
    public record Result(NDArray total, PpoMetrics metrics) {}

    private PpoLoss() {}

    /**
     * @param logits forma (N, ações)
     * @param values forma (N)
     * @param actions forma (N), inteiros de 64 bits
     * @param oldLogProbs forma (N)
     * @param advantages forma (N)
     * @param returns forma (N)
     */
    public static Result compute(
            NDArray logits,
            NDArray values,
            NDArray actions,
            NDArray oldLogProbs,
            NDArray advantages,
            NDArray returns,
            PpoConfig config) {
        // Com (N, 1) contra (N), o broadcasting geraria silenciosamente uma matriz N x N.
        if (!values.getShape().equals(returns.getShape())) {
            throw new IllegalArgumentException(
                    "values " + values.getShape() + " difere de returns " + returns.getShape());
        }

        NDArray allLogProbs = logits.logSoftmax(1);
        NDArray logProbs = allLogProbs.gather(actions.expandDims(1), 1).squeeze(1);

        // Constantes em float: um Number double promoveria os tensores para float64.
        float epsilon = (float) config.clipEpsilon();
        NDArray logRatio = logProbs.sub(oldLogProbs);
        NDArray ratio = logRatio.exp();
        NDArray unclipped = ratio.mul(advantages);
        NDArray clipped = ratio.clip(1f - epsilon, 1f + epsilon).mul(advantages);
        NDArray policyLoss = NDArrays.minimum(unclipped, clipped).mean().neg();

        NDArray valueLoss = returns.sub(values).pow(2).mean();

        NDArray entropy = allLogProbs.exp().mul(allLogProbs).sum(new int[] {1}).mean().neg();

        NDArray total =
                policyLoss
                        .add(valueLoss.mul((float) config.valueCoefficient()))
                        .sub(entropy.mul((float) config.entropyCoefficient()));

        float approxKl = ratio.sub(1f).sub(logRatio).mean().getFloat();
        float clipFraction =
                ratio.sub(1f).abs().gt(epsilon).toType(DataType.FLOAT32, false).mean().getFloat();

        PpoMetrics metrics =
                new PpoMetrics(
                        policyLoss.getFloat(),
                        valueLoss.getFloat(),
                        entropy.getFloat(),
                        approxKl,
                        clipFraction,
                        Double.NaN);
        return new Result(total, metrics);
    }
}

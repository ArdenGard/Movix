package movix.rl;

/** Diagnósticos de uma atualização. */
public record PpoMetrics(
        float policyLoss,
        float valueLoss,
        float entropy,
        float approxKl,
        float clipFraction,
        double gradNorm) {

    PpoMetrics withGradNorm(double norm) {
        return new PpoMetrics(policyLoss, valueLoss, entropy, approxKl, clipFraction, norm);
    }
}

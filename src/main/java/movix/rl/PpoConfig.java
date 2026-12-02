package movix.rl;

/** Hiperparâmetros do PPO. */
public record PpoConfig(
        double gamma,
        double lambda,
        double clipEpsilon,
        double valueCoefficient,
        double entropyCoefficient,
        double learningRate,
        double maxGradNorm,
        int rolloutSize,
        int epochs,
        int minibatchSize,
        int hiddenSize) {

    public PpoConfig {
        requireInRange("gamma", gamma, 0, 1);
        requireInRange("lambda", lambda, 0, 1);
        requireInRange("clipEpsilon", clipEpsilon, 0, 1);
        if (learningRate <= 0 || maxGradNorm <= 0) {
            throw new IllegalArgumentException("learningRate e maxGradNorm devem ser positivos");
        }
        if (rolloutSize <= 0 || epochs <= 0 || minibatchSize <= 0 || hiddenSize <= 0) {
            throw new IllegalArgumentException("tamanhos devem ser positivos");
        }
    }

    public static PpoConfig defaults() {
        return new PpoConfig(0.99, 0.95, 0.2, 0.5, 0.01, 3e-4, 0.5, 2048, 10, 64, 64);
    }

    /** Com decisão a cada segundo, cada rollout precisa de mais passos para cobrir vários episódios. */
    public static PpoConfig trafficLight() {
        return new PpoConfig(0.99, 0.95, 0.2, 0.5, 0.01, 3e-4, 0.5, 8192, 10, 256, 64);
    }

    private static void requireInRange(String name, double value, double min, double max) {
        if (value < min || value > max) {
            throw new IllegalArgumentException(name + " fora do intervalo: " + value);
        }
    }
}

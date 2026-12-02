package movix.rl;

/** Dados de um rollout já prontos para as atualizações do PPO. */
public record RolloutBatch(
        float[][] observations,
        int[] actions,
        float[] oldLogProbs,
        float[] advantages,
        float[] returns) {

    public int size() {
        return actions.length;
    }

    /** Seleciona as amostras nas posições indicadas. */
    public RolloutBatch subset(int[] indices) {
        int n = indices.length;
        float[][] observationsOut = new float[n][];
        int[] actionsOut = new int[n];
        float[] logProbsOut = new float[n];
        float[] advantagesOut = new float[n];
        float[] returnsOut = new float[n];
        for (int i = 0; i < n; i++) {
            int index = indices[i];
            observationsOut[i] = observations[index];
            actionsOut[i] = actions[index];
            logProbsOut[i] = oldLogProbs[index];
            advantagesOut[i] = advantages[index];
            returnsOut[i] = returns[index];
        }
        return new RolloutBatch(observationsOut, actionsOut, logProbsOut, advantagesOut, returnsOut);
    }
}

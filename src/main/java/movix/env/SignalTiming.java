package movix.env;

/** Tempos do semáforo, em segundos. */
public record SignalTiming(int minGreen, int maxGreen, int yellow, int allRed) {

    public SignalTiming {
        if (minGreen <= 0 || maxGreen < minGreen || yellow <= 0 || allRed < 0) {
            throw new IllegalArgumentException("tempos inválidos");
        }
    }

    public static SignalTiming defaults() {
        return new SignalTiming(10, 60, 3, 2);
    }

    /** Tempo perdido em uma troca de fase. */
    public int clearance() {
        return yellow + allRed;
    }
}

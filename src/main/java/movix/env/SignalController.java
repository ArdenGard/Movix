package movix.env;

import java.util.List;

/**
 * Máquina de estados do semáforo, e único lugar que define o que pode acender.
 *
 * <p>A única forma de sair do verde é {@code requestSwitch}, que passa obrigatoriamente por
 * amarelo e all-red. Assim, nenhum controlador consegue produzir um estado inseguro.
 *
 * <p>Uma ligação com verde na fase atual e na próxima continua verde durante a troca.
 */
public final class SignalController {

    public static final int NORTH_SOUTH = 0;
    public static final int EAST_WEST = 1;

    private enum Mode {
        GREEN,
        YELLOW,
        ALL_RED
    }

    private final SignalTiming timing;
    private final List<String> greens;
    private Mode mode;
    private int phase;
    private int next;
    private int elapsed;

    public SignalController(SignalTiming timing) {
        this(timing, Intersection.synthetic().greens());
    }

    public SignalController(SignalTiming timing, List<String> greens) {
        this.timing = timing;
        this.greens = List.copyOf(greens);
        reset(0);
    }

    public void reset(int initialPhase) {
        mode = Mode.GREEN;
        phase = initialPhase;
        elapsed = 0;
    }

    /** Estado a aplicar durante o próximo segundo. */
    public String state() {
        return switch (mode) {
            case GREEN -> greens.get(phase);
            case YELLOW -> transition('y');
            case ALL_RED -> transition('r');
        };
    }

    private String transition(char leaving) {
        String current = greens.get(phase);
        String target = greens.get(next);
        StringBuilder state = new StringBuilder(current.length());
        for (int i = 0; i < current.length(); i++) {
            char link = current.charAt(i);
            if (isGreen(link) && isGreen(target.charAt(i))) {
                state.append(link);
            } else {
                state.append(isGreen(link) ? leaving : 'r');
            }
        }
        return state.toString();
    }

    private static boolean isGreen(char link) {
        return link == 'G' || link == 'g';
    }

    /** Verde atual; durante a troca, ainda é a fase que está saindo. */
    public int phase() {
        return phase;
    }

    public boolean inGreen() {
        return mode == Mode.GREEN;
    }

    public int elapsedGreen() {
        return mode == Mode.GREEN ? elapsed : 0;
    }

    public boolean canSwitch() {
        return mode == Mode.GREEN && elapsed >= timing.minGreen();
    }

    public boolean mustSwitch() {
        return mode == Mode.GREEN && elapsed >= timing.maxGreen();
    }

    /** Inicia a troca para a fase seguinte do ciclo. */
    public void requestSwitch() {
        requestSwitch((phase + 1) % greens.size());
    }

    /** Inicia a troca para uma fase escolhida, diferente da atual. */
    public void requestSwitch(int target) {
        if (!canSwitch()) {
            throw new IllegalStateException("troca fora de hora: " + mode + ", " + elapsed + " s");
        }
        if (target == phase || target < 0 || target >= greens.size()) {
            throw new IllegalArgumentException("fase de destino inválida: " + target);
        }
        next = target;
        mode = Mode.YELLOW;
        elapsed = 0;
    }

    /** Registra que um segundo se passou. */
    public void tick() {
        elapsed++;
        if (mode == Mode.YELLOW && elapsed >= timing.yellow()) {
            elapsed = 0;
            if (timing.allRed() > 0) {
                mode = Mode.ALL_RED;
            } else {
                startNextGreen();
            }
        } else if (mode == Mode.ALL_RED && elapsed >= timing.allRed()) {
            startNextGreen();
        }
    }

    private void startNextGreen() {
        mode = Mode.GREEN;
        phase = next;
        elapsed = 0;
    }
}

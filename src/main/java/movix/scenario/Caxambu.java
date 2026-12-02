package movix.scenario;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Demanda <b>estimada</b> do cruzamento do Caxambu: não há contagem pública de veículos.
 *
 * <p>Cada cenário é definido por sua carga, a razão entre demanda e capacidade do cruzamento. As
 * proporções entre os movimentos também são suposições.
 */
public final class Caxambu {

    /** Parte do fluxo crítico de cada fase; as três somam 1. */
    public record Split(double mezzalira, double jarinu, double leftTurn) {}

    /** Trecho de demanda com carga e divisão entre as fases constantes. */
    public record Segment(int begin, int end, double load, Split split) {
        public Segment(int begin, int end, double load) {
            this(begin, end, load, DEFAULT_SPLIT);
        }
    }

    public record Demand(String name, List<Segment> segments) {}

    /** Nome do cenário em que carga e divisão mudam ao longo da hora. */
    public static final String DYNAMIC = "dinamico";

    /** Veículos por hora de verde em uma faixa; medido no cruzamento sintético. */
    public static final double SATURATION = 1702;

    private static final double REFERENCE_CYCLE = 90;
    private static final double LOST_PER_CYCLE = 15;

    private static final Split DEFAULT_SPLIT = new Split(0.35, 0.45, 0.20);

    // Movimentos que não definem o fluxo crítico, em relação ao fluxo da própria fase.
    private static final double MEZZALIRA_LEFT = 0.60;
    private static final double JARINU_RIGHT = 0.25;

    private static final double MIN_TRAINING_LOAD = 0.40;
    private static final double MAX_TRAINING_LOAD = 1.00;

    private static final int MIN_DYNAMIC_SEGMENTS = 3;
    private static final int MAX_DYNAMIC_SEGMENTS = 6;
    private static final double MIN_DYNAMIC_LOAD = 0.50;
    private static final double MAX_DYNAMIC_LOAD = 0.95;
    /** Nenhuma fase fica com menos que isso; a parte restante é sorteada. */
    private static final double MIN_DYNAMIC_SHARE = 0.10;

    private Caxambu() {}

    public static List<Demand> evaluation() {
        return List.of(constant("moderado", 0.70), constant("alto", 0.85), constant("pico", 0.95));
    }

    /** Carga de 50%; só para a demonstração no SUMO-GUI, fora da avaliação. */
    public static Demand light() {
        return constant("leve", 0.50);
    }

    private static Demand constant(String name, double load) {
        return new Demand(name, List.of(new Segment(0, Scenarios.DEMAND_SECONDS, load)));
    }

    /** De 1 a 3 trechos iguais, cada um com carga e divisão entre as fases sorteadas. */
    public static Demand randomTraining(long seed) {
        Random random = new Random(seed);
        int count = 1 + random.nextInt(3);
        int length = Scenarios.DEMAND_SECONDS / count;
        List<Segment> segments = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double load =
                    MIN_TRAINING_LOAD
                            + (MAX_TRAINING_LOAD - MIN_TRAINING_LOAD) * random.nextDouble();
            int end = i == count - 1 ? Scenarios.DEMAND_SECONDS : (i + 1) * length;
            segments.add(new Segment(i * length, end, load, randomSplit(random)));
        }
        return new Demand("treino-" + seed, segments);
    }

    /** Hora em que carga e divisão entre as fases mudam a cada trecho; a seed define tudo. */
    public static Demand dynamic(long seed) {
        Random random = new Random(seed);
        int count =
                MIN_DYNAMIC_SEGMENTS
                        + random.nextInt(MAX_DYNAMIC_SEGMENTS - MIN_DYNAMIC_SEGMENTS + 1);
        int length = Scenarios.DEMAND_SECONDS / count;
        List<Segment> segments = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double load =
                    MIN_DYNAMIC_LOAD + (MAX_DYNAMIC_LOAD - MIN_DYNAMIC_LOAD) * random.nextDouble();
            int end = i == count - 1 ? Scenarios.DEMAND_SECONDS : (i + 1) * length;
            segments.add(new Segment(i * length, end, load, randomSplit(random)));
        }
        return new Demand(DYNAMIC + "-" + seed, segments);
    }

    /** Sorteio uniforme entre todas as divisões que respeitam o mínimo de cada fase. */
    private static Split randomSplit(Random random) {
        double a = -Math.log(1 - random.nextDouble());
        double b = -Math.log(1 - random.nextDouble());
        double c = -Math.log(1 - random.nextDouble());
        double free = 1 - 3 * MIN_DYNAMIC_SHARE;
        double sum = a + b + c;
        return new Split(
                MIN_DYNAMIC_SHARE + free * a / sum,
                MIN_DYNAMIC_SHARE + free * b / sum,
                MIN_DYNAMIC_SHARE + free * c / sum);
    }

    /**
     * Fluxo crítico de cada fase, em veículos por hora: Mezzalira, sentido Jarinu e conversão à
     * esquerda do sentido Centro. Soma das razões de fluxo: Y = carga * (1 - L / C).
     */
    public static double[] criticalFlows(double load) {
        return criticalFlows(load, DEFAULT_SPLIT);
    }

    private static double[] criticalFlows(double load, Split split) {
        double totalFlow = load * (1 - LOST_PER_CYCLE / REFERENCE_CYCLE) * SATURATION;
        return new double[] {
            totalFlow * split.mezzalira(), totalFlow * split.jarinu(), totalFlow * split.leftTurn()
        };
    }

    /** Fluxo crítico médio da demanda, ponderado pela duração de cada trecho. */
    public static double[] meanCriticalFlows(Demand demand) {
        double[] mean = new double[3];
        int total = 0;
        for (Segment segment : demand.segments()) {
            int duration = segment.end() - segment.begin();
            double[] flows = criticalFlows(segment.load(), segment.split());
            for (int phase = 0; phase < mean.length; phase++) {
                mean[phase] += flows[phase] * duration;
            }
            total += duration;
        }
        for (int phase = 0; phase < mean.length; phase++) {
            mean[phase] /= total;
        }
        return mean;
    }

    public static void writeRoutes(Demand demand, Path file) {
        StringBuilder xml = new StringBuilder("<routes>\n");
        xml.append("    <vType id=\"car\" departSpeed=\"max\"/>\n");
        int index = 0;
        for (Segment segment : demand.segments()) {
            double[] critical = criticalFlows(segment.load(), segment.split());
            double mezzalira = critical[0];
            double jarinu = critical[1];
            double leftTurn = critical[2];
            // O sentido Centro em frente tem o mesmo fluxo do sentido Jarinu (suposição).
            append(xml, index, segment, "M_C", "W_down", mezzalira * MEZZALIRA_LEFT);
            append(xml, index, segment, "M_C", "C_E", mezzalira * (1 - MEZZALIRA_LEFT));
            append(xml, index, segment, "W_up", "C_E", jarinu);
            append(xml, index, segment, "W_up", "C_M", jarinu * JARINU_RIGHT);
            append(xml, index, segment, "E_up", "C_M", leftTurn);
            append(xml, index, segment, "E_up", "W_down", jarinu);
            index++;
        }
        xml.append("</routes>\n");
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, xml);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void append(
            StringBuilder xml, int index, Segment segment, String from, String to, double perHour) {
        xml.append(
                String.format(
                        Locale.ROOT,
                        "    <flow id=\"f%d_%s_%s\" type=\"car\" begin=\"%d\" end=\"%d\""
                                + " from=\"%s\" to=\"%s\" probability=\"%.6f\"/>%n",
                        index,
                        from,
                        to,
                        segment.begin(),
                        segment.end(),
                        from,
                        to,
                        perHour / 3600.0));
    }
}

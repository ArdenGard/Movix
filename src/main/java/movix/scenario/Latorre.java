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
 * Demanda <b>estimada</b> da Av. Nove de Julho x Av. Prefeito Luís Latorre: não há contagem pública
 * de veículos. Mesma lógica do Caxambu: cada cenário é definido pela carga, e a divisão do fluxo
 * crítico entre as fases e as conversões são suposições.
 */
public final class Latorre {

    /**
     * @param noveDeJulho parte do fluxo crítico na fase da Nove de Julho; o resto vai para a da
     *     Latorre
     */
    public record Segment(int begin, int end, double load, double noveDeJulho) {}

    public record Demand(String name, List<Segment> segments) {}

    public static final String DYNAMIC = "dinamico";

    /** Veículos por hora de verde em uma faixa; o mesmo valor usado no Caxambu. */
    public static final double SATURATION = 1702;

    private static final double REFERENCE_CYCLE = 90;
    /** 4 fases, 5 s de amarelo e all-red em cada. */
    private static final double LOST_PER_CYCLE = 20;
    /** Faixas por sentido. */
    public static final int NOVE_DE_JULHO_LANES = 3;

    public static final int LATORRE_LANES = 2;

    /** Suposição: a Nove de Julho, avenida principal, leva um pouco mais. */
    private static final double DEFAULT_NOVE_DE_JULHO = 0.55;
    /** O sentido menos carregado de cada avenida leva esta fração do mais carregado. */
    private static final double OPPOSITE = 0.80;
    private static final double RIGHT = 0.15;
    /** Só onde a conversão à esquerda é permitida: Nove de Julho norte e Latorre leste. */
    private static final double LEFT = 0.10;

    private static final double MIN_TRAINING_LOAD = 0.40;
    private static final double MAX_TRAINING_LOAD = 1.00;
    private static final int MIN_DYNAMIC_SEGMENTS = 3;
    private static final int MAX_DYNAMIC_SEGMENTS = 6;
    private static final double MIN_DYNAMIC_LOAD = 0.50;
    private static final double MAX_DYNAMIC_LOAD = 0.95;
    /** Nenhuma fase fica com menos que isso. */
    private static final double MIN_SHARE = 0.20;

    private Latorre() {}

    public static List<Demand> evaluation() {
        return List.of(constant("moderado", 0.70), constant("alto", 0.85), constant("pico", 0.95));
    }

    /** Carga de 50%; só para a demonstração no SUMO-GUI, fora da avaliação. */
    public static Demand light() {
        return constant("leve", 0.50);
    }

    private static Demand constant(String name, double load) {
        return new Demand(
                name,
                List.of(new Segment(0, Scenarios.DEMAND_SECONDS, load, DEFAULT_NOVE_DE_JULHO)));
    }

    /** De 1 a 3 trechos iguais, cada um com carga e divisão entre as fases sorteadas. */
    public static Demand randomTraining(long seed) {
        Random random = new Random(seed);
        return new Demand(
                "treino-" + seed,
                segments(random, 1 + random.nextInt(3), MIN_TRAINING_LOAD, MAX_TRAINING_LOAD));
    }

    /** Hora em que carga e divisão entre as fases mudam a cada trecho; a seed define tudo. */
    public static Demand dynamic(long seed) {
        Random random = new Random(seed);
        int count =
                MIN_DYNAMIC_SEGMENTS
                        + random.nextInt(MAX_DYNAMIC_SEGMENTS - MIN_DYNAMIC_SEGMENTS + 1);
        return new Demand(
                DYNAMIC + "-" + seed, segments(random, count, MIN_DYNAMIC_LOAD, MAX_DYNAMIC_LOAD));
    }

    private static List<Segment> segments(
            Random random, int count, double minLoad, double maxLoad) {
        int length = Scenarios.DEMAND_SECONDS / count;
        List<Segment> segments = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double load = minLoad + (maxLoad - minLoad) * random.nextDouble();
            double share = MIN_SHARE + (1 - 2 * MIN_SHARE) * random.nextDouble();
            int end = i == count - 1 ? Scenarios.DEMAND_SECONDS : (i + 1) * length;
            segments.add(new Segment(i * length, end, load, share));
        }
        return segments;
    }

    /**
     * Fluxo crítico por faixa de cada fase, em veículos por hora: Nove de Julho e Latorre. Soma das
     * razões de fluxo: Y = carga * (1 - L / C).
     */
    public static double[] criticalFlows(double load, double noveDeJulho) {
        double total = load * (1 - LOST_PER_CYCLE / REFERENCE_CYCLE) * SATURATION;
        return new double[] {total * noveDeJulho, total * (1 - noveDeJulho)};
    }

    /**
     * Fluxo crítico por faixa de cada uma das 4 fases. As fases 0 e 2 servem os dois sentidos e
     * levam o fluxo do sentido menos carregado; as fases 1 e 3 levam o excedente do sentido mais
     * carregado, que também segue verde nelas.
     */
    public static double[] phaseFlows(double load, double noveDeJulho) {
        double[] avenues = criticalFlows(load, noveDeJulho);
        return new double[] {
            avenues[0] * OPPOSITE,
            avenues[0] * (1 - OPPOSITE),
            avenues[1] * OPPOSITE,
            avenues[1] * (1 - OPPOSITE)
        };
    }

    /** Fluxo crítico médio de cada fase, ponderado pela duração de cada trecho. */
    public static double[] meanCriticalFlows(Demand demand) {
        double[] mean = new double[4];
        int total = 0;
        for (Segment segment : demand.segments()) {
            int duration = segment.end() - segment.begin();
            double[] flows = phaseFlows(segment.load(), segment.noveDeJulho());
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

    // Trechos de entrada e saída da rede importada do OpenStreetMap.
    public static final String NORTH_IN = "361648991#1";
    public static final String SOUTH_IN = "1344483754#0";
    public static final String EAST_IN = "1447690456#1";
    public static final String WEST_IN = "1305625159#0";
    public static final String NORTH_OUT = "361648991#4";
    public static final String SOUTH_OUT = "23726855#1";
    public static final String EAST_OUT = "32670784#2";
    public static final String WEST_OUT = "1241850525#2";

    /**
     * Suposições: o sentido norte da Nove de Julho e o sentido leste da Latorre são os mais
     * carregados; as faixas de cada aproximação dividem o fluxo por igual, então o fluxo crítico
     * por faixa é o mesmo nas duas avenidas, e a Latorre, com 2 faixas, recebe menos veículos. O
     * SUMO escolhe o caminho, então as conversões à direita com alça livre usam a alça.
     */
    public static void writeRoutes(Demand demand, Path file) {
        StringBuilder xml = new StringBuilder("<routes>\n");
        xml.append("    <vType id=\"car\" departSpeed=\"max\"/>\n");
        int index = 0;
        for (Segment segment : demand.segments()) {
            double[] critical = criticalFlows(segment.load(), segment.noveDeJulho());
            double north = critical[0] * NOVE_DE_JULHO_LANES;
            double south = north * OPPOSITE;
            double east = critical[1] * LATORRE_LANES;
            double west = east * OPPOSITE;
            append(xml, index, segment, "NB", NORTH_IN, NORTH_OUT, north * (1 - RIGHT - LEFT));
            append(xml, index, segment, "NB-dir", NORTH_IN, EAST_OUT, north * RIGHT);
            append(xml, index, segment, "NB-esq", NORTH_IN, WEST_OUT, north * LEFT);
            append(xml, index, segment, "SB", SOUTH_IN, SOUTH_OUT, south * (1 - RIGHT));
            append(xml, index, segment, "SB-dir", SOUTH_IN, WEST_OUT, south * RIGHT);
            append(xml, index, segment, "EB", EAST_IN, EAST_OUT, east * (1 - RIGHT - LEFT));
            append(xml, index, segment, "EB-dir", EAST_IN, SOUTH_OUT, east * RIGHT);
            append(xml, index, segment, "EB-esq", EAST_IN, NORTH_OUT, east * LEFT);
            append(xml, index, segment, "WB", WEST_IN, WEST_OUT, west * (1 - RIGHT));
            append(xml, index, segment, "WB-dir", WEST_IN, NORTH_OUT, west * RIGHT);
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
            StringBuilder xml,
            int index,
            Segment segment,
            String movement,
            String from,
            String to,
            double perHour) {
        xml.append(
                String.format(
                        Locale.ROOT,
                        "    <flow id=\"f%d_%s\" type=\"car\" begin=\"%d\" end=\"%d\""
                                + " from=\"%s\" to=\"%s\" probability=\"%.6f\"/>%n",
                        index,
                        movement,
                        segment.begin(),
                        segment.end(),
                        from,
                        to,
                        perHour / 3600.0));
    }
}

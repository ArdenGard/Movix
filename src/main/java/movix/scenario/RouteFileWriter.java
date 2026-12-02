package movix.scenario;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Converte um cenário em arquivo de rotas com chegadas aleatórias controladas pela seed. */
public final class RouteFileWriter {

    public static final double THROUGH_SHARE = 0.8;
    public static final double RIGHT_SHARE = 0.2;

    /** Origem, destino em frente e destino à direita. */
    private static final String[][] MOVEMENTS = {
        {"N", "C_S", "C_W"},
        {"S", "C_N", "C_E"},
        {"E", "C_W", "C_N"},
        {"W", "C_E", "C_S"},
    };

    private RouteFileWriter() {}

    public static void write(Scenario scenario, Path file) {
        StringBuilder xml = new StringBuilder("<routes>\n");
        xml.append("    <vType id=\"car\" departSpeed=\"max\"/>\n");

        int segmentIndex = 0;
        for (DemandSegment segment : scenario.segments()) {
            for (String[] movement : MOVEMENTS) {
                String origin = movement[0];
                boolean northSouth = origin.equals("N") || origin.equals("S");
                int flow = northSouth ? segment.northSouth() : segment.eastWest();
                appendFlow(xml, segmentIndex, segment, origin, movement[1], "s", flow * THROUGH_SHARE);
                appendFlow(xml, segmentIndex, segment, origin, movement[2], "r", flow * RIGHT_SHARE);
            }
            segmentIndex++;
        }
        xml.append("</routes>\n");

        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, xml);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void appendFlow(
            StringBuilder xml,
            int segmentIndex,
            DemandSegment segment,
            String origin,
            String destination,
            String turn,
            double vehiclesPerHour) {
        if (vehiclesPerHour <= 0) {
            return;
        }
        xml.append(
                String.format(
                        Locale.ROOT,
                        "    <flow id=\"f%d_%s_%s\" type=\"car\" begin=\"%d\" end=\"%d\""
                                + " from=\"%s_C\" to=\"%s\" probability=\"%.6f\"/>%n",
                        segmentIndex,
                        origin,
                        turn,
                        segment.begin(),
                        segment.end(),
                        origin,
                        destination,
                        vehiclesPerHour / 3600.0));
    }
}

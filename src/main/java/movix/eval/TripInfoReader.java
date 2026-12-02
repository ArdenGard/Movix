package movix.eval;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/** Lê o relatório de viagens do SUMO. */
public final class TripInfoReader {

    /** Totais do relatório. */
    public record Summary(long vehicles, double totalDelay, long unfinished) {
        public double averageDelay() {
            return vehicles == 0 ? 0.0 : totalDelay / vehicles;
        }
    }

    private TripInfoReader() {}

    public static Summary read(Path file) {
        long vehicles = 0;
        long unfinished = 0;
        double totalDelay = 0;

        try (InputStream input = Files.newInputStream(file)) {
            XMLStreamReader reader = XMLInputFactory.newFactory().createXMLStreamReader(input);
            while (reader.hasNext()) {
                if (reader.next() == XMLStreamConstants.START_ELEMENT
                        && reader.getLocalName().equals("tripinfo")) {
                    vehicles++;
                    // departDelay inclui quem ficou esperando vaga para entrar na rede.
                    totalDelay += number(reader, "waitingTime") + number(reader, "departDelay");
                    if (number(reader, "arrival") < 0) {
                        unfinished++;
                    }
                }
            }
            reader.close();
        } catch (IOException | XMLStreamException e) {
            throw new IllegalStateException("falha ao ler " + file, e);
        }
        return new Summary(vehicles, totalDelay, unfinished);
    }

    private static double number(XMLStreamReader reader, String attribute) {
        return Double.parseDouble(reader.getAttributeValue(null, attribute));
    }
}

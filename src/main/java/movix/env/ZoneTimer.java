package movix.env;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Quanto tempo os veículos levam para atravessar a zona do detector até a linha de retenção, como
 * mediria uma câmera que registra a entrada na zona e a passagem pelo semáforo.
 *
 * <p>Por faixa, vale o maior entre a média dos que cruzaram nos últimos {@link #WINDOW_SECONDS}
 * segundos e o tempo do veículo que está há mais tempo na zona. Sem o segundo termo, uma fila
 * travada manteria o último valor bom, porque ninguém cruzaria a linha.
 */
final class ZoneTimer {

    static final int WINDOW_SECONDS = 30;

    private final int lanes;
    private final Map<String, Integer> entry = new HashMap<>();
    private final Map<String, Integer> laneOf = new HashMap<>();
    private final List<ArrayDeque<int[]>> crossings = new ArrayList<>();
    private final int[] oldest;

    ZoneTimer(int lanes) {
        this.lanes = lanes;
        this.oldest = new int[lanes];
        for (int i = 0; i < lanes; i++) {
            crossings.add(new ArrayDeque<>());
        }
    }

    void reset() {
        entry.clear();
        laneOf.clear();
        crossings.forEach(ArrayDeque::clear);
        java.util.Arrays.fill(oldest, 0);
    }

    /** @param ids veículos na zona de cada faixa, neste segundo */
    void update(int time, List<List<String>> ids) {
        Set<String> present = new HashSet<>();
        java.util.Arrays.fill(oldest, 0);
        for (int lane = 0; lane < lanes; lane++) {
            for (String id : ids.get(lane)) {
                present.add(id);
                entry.putIfAbsent(id, time);
                laneOf.put(id, lane);
                oldest[lane] = Math.max(oldest[lane], time - entry.get(id));
            }
        }
        Iterator<Map.Entry<String, Integer>> it = entry.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Integer> vehicle = it.next();
            if (!present.contains(vehicle.getKey())) {
                int lane = laneOf.remove(vehicle.getKey());
                crossings.get(lane).add(new int[] {time, time - vehicle.getValue()});
                it.remove();
            }
        }
        for (ArrayDeque<int[]> recent : crossings) {
            while (!recent.isEmpty() && recent.peekFirst()[0] <= time - WINDOW_SECONDS) {
                recent.pollFirst();
            }
        }
    }

    /** Segundos na zona, por faixa. */
    double[] seconds() {
        double[] seconds = new double[lanes];
        for (int lane = 0; lane < lanes; lane++) {
            double mean = 0;
            for (int[] crossing : crossings.get(lane)) {
                mean += crossing[1];
            }
            if (!crossings.get(lane).isEmpty()) {
                mean /= crossings.get(lane).size();
            }
            seconds[lane] = Math.max(mean, oldest[lane]);
        }
        return seconds;
    }
}

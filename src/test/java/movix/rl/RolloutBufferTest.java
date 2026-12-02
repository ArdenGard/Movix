package movix.rl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RolloutBufferTest {

    private static Transition transition(float obs, int action, double logProb) {
        return new Transition(new float[] {obs}, action, logProb, 1.0, 2.0, 0.0, false, false, 1.0);
    }

    @Test
    void reportsFullOnlyAtCapacity() {
        RolloutBuffer buffer = new RolloutBuffer(2);
        assertFalse(buffer.isFull());
        buffer.add(transition(0, 0, 0));
        assertFalse(buffer.isFull());
        buffer.add(transition(0, 0, 0));
        assertTrue(buffer.isFull());
    }

    @Test
    void rejectsAddWhenFull() {
        RolloutBuffer buffer = new RolloutBuffer(1);
        buffer.add(transition(0, 0, 0));
        assertThrows(IllegalStateException.class, () -> buffer.add(transition(0, 0, 0)));
    }

    @Test
    void clearEmptiesTheBuffer() {
        RolloutBuffer buffer = new RolloutBuffer(1);
        buffer.add(transition(0, 0, 0));
        buffer.clear();
        assertEquals(0, buffer.size());
        assertFalse(buffer.isFull());
    }

    @Test
    void batchKeepsOrderAndComputesTargets() {
        RolloutBuffer buffer = new RolloutBuffer(2);
        buffer.add(transition(7f, 1, -0.5));
        buffer.add(transition(8f, 0, -0.25));

        // gamma = 0 e lambda = 0: A = r - V = 2 - 1 = 1; R = A + V = 2
        RolloutBatch batch = buffer.toBatch(0.0, 0.0);

        assertEquals(2, batch.size());
        assertArrayEquals(new float[] {7f}, batch.observations()[0]);
        assertArrayEquals(new float[] {8f}, batch.observations()[1]);
        assertArrayEquals(new int[] {1, 0}, batch.actions());
        assertArrayEquals(new float[] {-0.5f, -0.25f}, batch.oldLogProbs());
        assertArrayEquals(new float[] {1f, 1f}, batch.advantages());
        assertArrayEquals(new float[] {2f, 2f}, batch.returns());
    }

    @Test
    void emptyBufferCannotProduceBatch() {
        assertThrows(IllegalStateException.class, () -> new RolloutBuffer(1).toBatch(0.9, 0.9));
    }
}

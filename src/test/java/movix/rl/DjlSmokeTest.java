package movix.rl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import ai.djl.engine.Engine;
import ai.djl.ndarray.NDArray;
import ai.djl.ndarray.NDManager;
import ai.djl.training.GradientCollector;
import org.junit.jupiter.api.Test;

/** Garante que o motor nativo carrega neste JDK e que o autograd funciona. */
class DjlSmokeTest {

    @Test
    void pytorchEngineIsTheDefault() {
        assertEquals("PyTorch", Engine.getInstance().getEngineName());
    }

    @Test
    void gradientOfSquareIsTwoX() {
        try (NDManager manager = NDManager.newBaseManager()) {
            NDArray x = manager.create(new float[] {1f, 2f, 3f});
            x.setRequiresGradient(true);

            try (GradientCollector collector = Engine.getInstance().newGradientCollector()) {
                NDArray y = x.pow(2).sum();
                collector.backward(y);
            }

            assertArrayEquals(new float[] {2f, 4f, 6f}, x.getGradient().toFloatArray(), 1e-6f);
        }
    }
}

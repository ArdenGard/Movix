package movix.rl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CartPoleTest {

    @Test
    void firstStepMatchesHandComputedDynamics() {
        CartPole env = new CartPole();
        env.setState(0, 0, 0, 0, 0);
        // temp = 10/1.1; thetaAcc = -temp / (0.5 * (4/3 - 0.1/1.1)) = -14.6341
        // xAcc = temp - 0.05 * thetaAcc / 1.1 = 9.7561
        StepResult result = env.step(1);
        assertArrayEquals(
                new float[] {0f, 0.19512f, 0f, -0.29268f}, result.observation(), 1e-4f);
        assertEquals(1.0, result.reward());
    }

    @Test
    void actionsPushInOppositeDirections() {
        CartPole env = new CartPole();
        env.setState(0, 0, 0, 0, 0);
        float right = env.step(1).observation()[1];
        env.setState(0, 0, 0, 0, 0);
        float left = env.step(0).observation()[1];
        assertEquals(right, -left, 1e-6f);
    }

    @Test
    void fallingPoleTerminates() {
        CartPole env = new CartPole();
        env.setState(0, 0, 0.3, 0, 0);
        StepResult result = env.step(0);
        assertTrue(result.terminated());
        assertFalse(result.truncated());
    }

    @Test
    void leavingTheTrackTerminates() {
        CartPole env = new CartPole();
        env.setState(2.5, 1, 0, 0, 0);
        assertTrue(env.step(1).terminated());
    }

    @Test
    void timeLimitIsTruncationNotTermination() {
        CartPole env = new CartPole();
        env.setState(0, 0, 0, 0, CartPole.MAX_STEPS - 1);
        StepResult result = env.step(1);
        assertFalse(result.terminated());
        assertTrue(result.truncated());
    }

    @Test
    void resetIsReproducibleAndSmall() {
        float[] a = new CartPole().reset(5);
        assertArrayEquals(a, new CartPole().reset(5));
        for (float value : a) {
            assertTrue(Math.abs(value) <= 0.05f);
        }
    }
}

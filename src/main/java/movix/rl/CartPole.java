package movix.rl;

import java.util.Random;

/** CartPole clássico (Barto, Sutton e Anderson), usado só para validar o PPO. */
public final class CartPole implements Environment {

    public static final int MAX_STEPS = 500;

    private static final double GRAVITY = 9.8;
    private static final double CART_MASS = 1.0;
    private static final double POLE_MASS = 0.1;
    private static final double TOTAL_MASS = CART_MASS + POLE_MASS;
    private static final double HALF_LENGTH = 0.5;
    private static final double POLE_MOMENT = POLE_MASS * HALF_LENGTH;
    private static final double FORCE = 10.0;
    private static final double DT = 0.02;
    private static final double X_LIMIT = 2.4;
    private static final double THETA_LIMIT = 12 * Math.PI / 180;

    private double x;
    private double xDot;
    private double theta;
    private double thetaDot;
    private int steps;

    @Override
    public int observationSize() {
        return 4;
    }

    @Override
    public int actionCount() {
        return 2;
    }

    @Override
    public float[] reset(long seed) {
        Random random = new Random(seed);
        x = uniform(random);
        xDot = uniform(random);
        theta = uniform(random);
        thetaDot = uniform(random);
        steps = 0;
        return observation();
    }

    /** Define o estado diretamente; usado nos testes. */
    void setState(double x, double xDot, double theta, double thetaDot, int steps) {
        this.x = x;
        this.xDot = xDot;
        this.theta = theta;
        this.thetaDot = thetaDot;
        this.steps = steps;
    }

    @Override
    public StepResult step(int action) {
        double force = action == 1 ? FORCE : -FORCE;
        double cos = Math.cos(theta);
        double sin = Math.sin(theta);

        double temp = (force + POLE_MOMENT * thetaDot * thetaDot * sin) / TOTAL_MASS;
        double thetaAcc =
                (GRAVITY * sin - cos * temp)
                        / (HALF_LENGTH * (4.0 / 3.0 - POLE_MASS * cos * cos / TOTAL_MASS));
        double xAcc = temp - POLE_MOMENT * thetaAcc * cos / TOTAL_MASS;

        x += DT * xDot;
        xDot += DT * xAcc;
        theta += DT * thetaDot;
        thetaDot += DT * thetaAcc;
        steps++;

        boolean terminated = Math.abs(x) > X_LIMIT || Math.abs(theta) > THETA_LIMIT;
        boolean truncated = !terminated && steps >= MAX_STEPS;
        return new StepResult(observation(), 1.0, terminated, truncated, 1.0);
    }

    private float[] observation() {
        return new float[] {(float) x, (float) xDot, (float) theta, (float) thetaDot};
    }

    private static double uniform(Random random) {
        return random.nextDouble() * 0.1 - 0.05;
    }
}

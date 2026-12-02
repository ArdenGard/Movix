package movix.app;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/** Ponto de entrada da linha de comando. */
public final class Main {

    static final Path NETWORK = Path.of("sumo", "intersection.net.xml");

    private static final String USAGE =
            """
            Uso:
              run.cmd cartpole                    valida o PPO no CartPole
              run.cmd calibrate                   mede o fluxo de saturacao da rede
              run.cmd train <seed> <passos>       treina e salva em runs/train-seed<seed>
              run.cmd evaluate <primeira-seed> <quantidade> [m1 ...]
                                                  compara Webster e os modelos indicados;
                                                  sem modelos, roda so os planos fixos
              run.cmd train-caxambu <seed> <passos>
                                                  treina no cruzamento do Caxambu
              run.cmd train-caxambu-imitacao <seed> <passos>
                                                  idem, com pre-treino imitando a regra atuada
              run.cmd evaluate-caxambu <primeira-seed> <quantidade> [m1 ...]
                                                  avalia no Caxambu, com demanda estimada
              run.cmd train-latorre-imitacao <seed> <passos>
              run.cmd evaluate-latorre <primeira-seed> <quantidade> [m1 ...]
                                                  o mesmo, na Nove de Julho x Latorre
              run.cmd demo <caxambu|latorre> <leve|moderado|alto|pico|dinamico> [ppo|atuado|webster] [seed]
                                                  abre o SUMO-GUI em tempo real
            """;

    private Main() {}

    public static void main(String[] args) throws Exception {
        String command = args.length == 0 ? "" : args[0];
        switch (command) {
            case "cartpole" -> System.exit(CartPoleValidation.run() ? 0 : 1);
            case "calibrate" -> CalibrateCommand.run();
            case "train" -> TrainCommand.run(Integer.parseInt(args[1]), Long.parseLong(args[2]));
            case "evaluate" -> {
                List<String> models = Arrays.asList(args).subList(3, args.length);
                EvaluateCommand.run(Long.parseLong(args[1]), Integer.parseInt(args[2]), models);
            }
            case "train-caxambu" -> train(Site.caxambu(), args, false);
            case "train-caxambu-imitacao" -> train(Site.caxambu(), args, true);
            case "evaluate-caxambu" -> evaluate(Site.caxambu(), args);
            case "train-latorre" -> train(Site.latorre(), args, false);
            case "train-latorre-imitacao" -> train(Site.latorre(), args, true);
            case "evaluate-latorre" -> evaluate(Site.latorre(), args);
            case "demo" -> {
                Site<?> site =
                        switch (args[1]) {
                            case "caxambu" -> Site.caxambu();
                            case "latorre" -> Site.latorre();
                            default ->
                                    throw new IllegalArgumentException(
                                            "cruzamento desconhecido: " + args[1]);
                        };
                DemoCommand.run(
                        site,
                        args[2],
                        args.length > 3 ? args[3] : "ppo",
                        args.length > 4 ? Long.parseLong(args[4]) : 1);
            }
            default -> {
                System.err.println(USAGE);
                System.exit(2);
            }
        }
    }

    private static <D> void train(Site<D> site, String[] args, boolean imitateRule)
            throws Exception {
        SiteCommand.train(site, Integer.parseInt(args[1]), Long.parseLong(args[2]), imitateRule);
    }

    private static <D> void evaluate(Site<D> site, String[] args) throws Exception {
        List<String> models = Arrays.asList(args).subList(3, args.length);
        SiteCommand.evaluate(site, Long.parseLong(args[1]), Integer.parseInt(args[2]), models);
    }
}

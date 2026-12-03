package src.app;

import javafx.application.Application;
import java.io.File;

import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import src.image.TargetImageSampler;
import src.model.InitMode;
import src.ui.MainWindow;
import src.util.FitnessLogger;

public class Main extends Application {

    private static final double CANVAS_WIDTH = 800;
    private static final double CANVAS_HEIGHT = 600;

    /** Set by loadImage; null until the user picks a target. */
    private TargetImageSampler targetSampler;

    @Override
    public void start(Stage stage) {

        MainWindow window = new MainWindow(stage, CANVAS_WIDTH, CANVAS_HEIGHT);

        window.getControlPanel().getLoadImageButton().setOnAction(event -> loadImage(window));

        window.getControlPanel().getStartButton().setOnAction(event -> runEvolution(window, targetSampler));

        window.show();
    }

    /**
     * Lets the user pick the target image from disk, analyses it,
     * and enables Start. Replaces the old hard-coded image path.
     */
    private void loadImage(MainWindow window) {

        File file = window.chooseImageFile();

        if (file == null) {
            return;
        }

        Image targetImage = new Image(file.toURI().toString(), CANVAS_WIDTH, CANVAS_HEIGHT, false, true);

        if (targetImage.isError()) {
            window.getControlPanel().getStatusLabel().setText("Could not read that image: " + file.getName());
            return;
        }

        targetSampler = new TargetImageSampler(targetImage, (int) CANVAS_WIDTH, (int) CANVAS_HEIGHT);

        window.setTargetImage(targetImage);

        window.getControlPanel().getStartButton().setDisable(false);

        window.getControlPanel().getStatusLabel().setText("Loaded " + file.getName() + ". Paint any regions to "+ "prioritise, then press Start.");
    }

    private void runEvolution( MainWindow window, TargetImageSampler targetSampler) {

        window.getControlPanel().getStartButton().setDisable(true);

        window.getControlPanel().getStatusLabel().setText("Evolving... comparing biased (target-informed) vs "+ "random initialization live.");

        double[][] roiWeight = window.extractRoiWeight();

        double painterlyWeight = window.getControlPanel().getStyleSlider().getValue();

        FitnessLogger logger = new FitnessLogger("fitness_log_init_comparison.csv");

        EvolutionRunner biasedRunner = new EvolutionRunner(targetSampler, CANVAS_WIDTH, CANVAS_HEIGHT, roiWeight, painterlyWeight, InitMode.TARGET_INFORMED, "biased", logger);

        EvolutionRunner randomRunner = new EvolutionRunner(targetSampler, CANVAS_WIDTH, CANVAS_HEIGHT, roiWeight,painterlyWeight, InitMode.RANDOM, "random", logger);

        stepEvolution(window, biasedRunner, randomRunner, logger);
    }

    /**
     * Advances both runs by one step each, renders each one's
     * current best onto its own live painting pane, then
     * reschedules itself via Platform.runLater. 
     */
    private void stepEvolution(MainWindow window,EvolutionRunner biasedRunner,EvolutionRunner randomRunner, FitnessLogger logger) {

        boolean biasedMore = biasedRunner.step();
        boolean randomMore = randomRunner.step();

        window.updateBiasedPainting(biasedRunner.getPreviewImage(), biasedRunner.getBestFitness());

        window.updateRandomPainting(randomRunner.getPreviewImage(), randomRunner.getBestFitness());

        if (biasedMore || randomMore) {
            Platform.runLater(() -> stepEvolution(window, biasedRunner, randomRunner, logger));
            return;
        }

        logger.close();

        window.getControlPanel().getStartButton().setDisable(false);

        window.getControlPanel().getStatusLabel().setText("Done. Fitness log written to " + "fitness_log_init_comparison.csv");
    }

    public static void main(String[] args) {
        launch(args);
    }
}

package src.app;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.CountDownLatch;

import javax.imageio.ImageIO;

import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;

import src.image.TargetImageSampler;
import src.model.InitMode;
import src.util.FitnessLogger;

/**
 * Window-free driver for EvolutionRunner: runs a fixed number of
 * generations against a target image and saves the current best
 * painting to a PNG. Exists for batch/scripted runs where the
 * GUI's Start-button-driven Main isn't practical (e.g. a bounded
 * test run, or a long unattended run kicked off from a script).
 */
public class HeadlessRunner {

    private static final double CANVAS_WIDTH = 800;
    private static final double CANVAS_HEIGHT = 600;

    private static final String DEFAULT_TARGET = "file:C:/Users/matlo/Downloads/imaget.jpg";

    public static void main(String[] args) throws Exception {

        int generations = args.length > 0 ? Integer.parseInt(args[0]) : 500_000;

        String targetPath = args.length > 1 ? args[1] : DEFAULT_TARGET;

        String outputPath = args.length > 2 ? args[2] : "output.png";

        InitMode initMode = args.length > 3 && args[3].equalsIgnoreCase("random") ? InitMode.RANDOM : InitMode.TARGET_INFORMED;

        CountDownLatch toolkitReady = new CountDownLatch(1);
        Platform.startup(toolkitReady::countDown);
        toolkitReady.await();

        CountDownLatch done = new CountDownLatch(1);
        Exception[] failure = new Exception[1];

        Platform.runLater(() -> {
            try {
                run(generations, targetPath, outputPath, initMode);
            } catch (Exception e) {
                failure[0] = e;
            } finally {
                done.countDown();
            }
        });

        done.await();
        Platform.exit();

        if (failure[0] != null) {
            throw failure[0];
        }
    }

    /**
     * Runs on the FX Application Thread (started via Platform.runLater)
     * because EvolutionRunner's stage-boundary renders use a JavaFX
     * Canvas snapshot, which requires that thread.
     */
    private static void run(int generations, String targetPath, String outputPath, InitMode initMode) throws IOException {

        Image targetImage = new Image(targetPath, CANVAS_WIDTH, CANVAS_HEIGHT, false, true);

        TargetImageSampler targetSampler = new TargetImageSampler(targetImage, (int) CANVAS_WIDTH, (int) CANVAS_HEIGHT);

        String runLabel = initMode == InitMode.RANDOM ? "random" : "biased";

        FitnessLogger logger = new FitnessLogger("fitness_log_" + runLabel + ".csv");

        EvolutionRunner runner = new EvolutionRunner(targetSampler, CANVAS_WIDTH, CANVAS_HEIGHT, null, 0.0, initMode, runLabel, logger);

        long startMillis = System.currentTimeMillis();

        int generation = 0;

        for (; generation < generations; generation++) {

            if (!runner.step()) {
                System.out.println("Perfect match reached at generation " + generation + "; stopping early.");
                break;
            }

            if (generation % 50 == 0) {

                long elapsedSec = (System.currentTimeMillis() - startMillis) / 1000;

                System.out.println("Generation " + generation + " (" + elapsedSec + "s elapsed)");
            }
        }

        saveImage(runner.getPreviewImage(), outputPath);

        logger.close();

        System.out.println("Ran " + generation + " generation(s). Saved best-so-far" + " painting to " + outputPath);
    }

    /**
     * Manual JavaFX Image -> BufferedImage -> PNG path, since this
     * project only depends on javafx-controls (no javafx-swing, so
     * SwingFXUtils isn't available).
     */
    private static void saveImage(Image image, String outputPath) throws IOException {

        int width = (int) Math.round(image.getWidth());
        int height = (int) Math.round(image.getHeight());

        BufferedImage buffered = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        PixelReader reader = image.getPixelReader();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                buffered.setRGB(x, y, reader.getArgb(x, y));
            }
        }

        ImageIO.write(buffered, "png", new File(outputPath));
    }
}

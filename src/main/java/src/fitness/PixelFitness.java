package src.fitness;

import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.paint.Color;

import src.image.TargetImageSampler;
import src.model.Individual;
import src.rendering.CanvasRenderer;

public class PixelFitness implements FitnessFunction {

    private TargetImageSampler targetSampler;
    private CanvasRenderer renderer;

    public PixelFitness(TargetImageSampler targetSampler, CanvasRenderer renderer) {

        this.targetSampler = targetSampler;
        this.renderer = renderer;
    }

    @Override
    public double calculateFitness(Individual individual) {

        // Render candidate painting
        Image candidateImage = renderer.renderToImage(individual);

        int width = targetSampler.getWidth();

        int height = targetSampler.getHeight();

        PixelReader targetReader = targetSampler.getPixelReader();

        PixelReader candidateReader = candidateImage.getPixelReader();

        double totalError = 0.0;

        /*
         * Compare every pixel.
         */
        for (int y = 0; y < height; y++) {

            for (int x = 0; x < width; x++) {

                Color target = targetReader.getColor(x, y);

                Color candidate = candidateReader.getColor(x, y);

                double redDifference = target.getRed() - candidate.getRed();

                double greenDifference = target.getGreen() - candidate.getGreen();

                double blueDifference = target.getBlue() - candidate.getBlue();

                double error = (redDifference * redDifference) + (greenDifference * greenDifference) + (blueDifference * blueDifference);

                totalError += error;
            }
        }

        return totalError;
    }
}
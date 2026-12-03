package src.evolution;

import java.util.Random;

import src.model.BrushStroke;
import src.model.Individual;

/**
 * Splits the canvas along a random line and takes each parent's
 * strokes from one side. Index-based crossover recombines
 * unrelated marks in unrelated places, since stroke index has
 * no spatial meaning; this preserves genuinely meaningful
 * building blocks, since fitness itself is spatially
 * decomposable.
 */
public class SpatialCrossover implements CrossoverStrategy {

    private final Random random;
    private final double canvasWidth;
    private final double canvasHeight;

    public SpatialCrossover(
            double canvasWidth,
            double canvasHeight,
            Random random
    ) {
        this.canvasWidth = canvasWidth;
        this.canvasHeight = canvasHeight;
        this.random = random;
    }

    @Override
    public Individual crossover(Individual parent1, Individual parent2) {

        double theta = random.nextDouble() * Math.PI * 2;

        double nx = Math.cos(theta);
        double ny = Math.sin(theta);

        double offset = randomOffset(nx, ny);

        Individual child = new Individual();

        for (BrushStroke stroke : parent1.getStrokes()) {

            if (project(stroke, nx, ny) < offset) {
                child.addStroke(stroke.copy());
            }
        }

        for (BrushStroke stroke : parent2.getStrokes()) {

            if (project(stroke, nx, ny) >= offset) {
                child.addStroke(stroke.copy());
            }
        }

        return child;
    }

    private double project(BrushStroke stroke, double nx, double ny) {
        return stroke.getX() * nx + stroke.getY() * ny;
    }

    /**
     * Picks a random offset guaranteed to actually cross the
     * canvas, by bounding it to the projections of the four
     * corners.
     */
    private double randomOffset(double nx, double ny) {

        double[] cornersX = { 0, canvasWidth, 0, canvasWidth };
        double[] cornersY = { 0, 0, canvasHeight, canvasHeight };

        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;

        for (int i = 0; i < 4; i++) {

            double proj = cornersX[i] * nx + cornersY[i] * ny;

            min = Math.min(min, proj);
            max = Math.max(max, proj);
        }

        return min + random.nextDouble() * (max - min);
    }
}

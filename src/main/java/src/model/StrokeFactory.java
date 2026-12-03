package src.model;

import java.util.Random;

import javafx.scene.paint.Color;

import src.image.TargetImageSampler;

/**
 * Creates low-alpha strokes, either target-informed or fully
 * random depending on InitMode. Shared by Individual's random
 * initialization and RandomMutation's add-stroke structural
 * mutation so both paths stay consistent.
 */
public class StrokeFactory {

    /**
     * Curvature is a fraction of stroke length (see
     * BrushStroke.curvature); strokes start close to straight so
     * mutation has to earn any curve rather than starting chaotic.
     */
    private static final double INITIAL_CURVATURE_SIGMA = 0.08;

    private StrokeFactory() {
    }

    public static BrushStroke createRandomStroke(Brush brush, double canvasWidth, double canvasHeight, TargetImageSampler targetSampler, double minLength, double maxLength, Random random,InitMode initMode) {

        double x = random.nextDouble() * canvasWidth;

        double y = random.nextDouble() * canvasHeight;

        double angle;
        Color color;

        if (initMode == InitMode.TARGET_INFORMED) {

            /*
             * Initialize along the target's local edge/flow
             * direction instead of a uniformly random angle, with a
             * small perturbation so mutation still has somewhere to
             * explore from.
             */
            angle = targetSampler.sampleFlowAngleDegrees(x, y) + random.nextGaussian() * 10.0;

            /*
             * Initialize from the target's colour at this position
             * rather than a uniformly random colour.
             */
            Color targetColor = targetSampler.sampleColor(x, y);

            color = Color.color(clamp(targetColor.getRed() + random.nextGaussian() * 0.05), clamp(targetColor.getGreen() + random.nextGaussian() * 0.05), clamp(targetColor.getBlue() + random.nextGaussian() * 0.05));

        } else {

            /*
             * Baseline for comparison: no information from the
             * target image at all.
             */
            angle = random.nextDouble() * 360.0;

            color = Color.color(random.nextDouble(), random.nextDouble(), random.nextDouble());
        }

        double length = minLength + random.nextDouble() * (maxLength - minLength);

        double curvature = random.nextGaussian() * INITIAL_CURVATURE_SIGMA;

        /*
         * Low alpha so overlapping strokes mix colour smoothly
         * instead of one stroke overwriting everything beneath.
         */
        double opacity =  0.05 + random.nextDouble() * 0.20;

        return new BrushStroke(brush, x, y, angle, length, curvature, color, opacity, random.nextInt());
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}

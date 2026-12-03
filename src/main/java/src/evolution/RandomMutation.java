package src.evolution;

import java.util.Random;

import javafx.scene.paint.Color;

import src.image.TargetImageSampler;
import src.model.Brush;
import src.model.BrushStroke;
import src.model.Individual;
import src.model.InitMode;
import src.model.StrokeFactory;

public class RandomMutation
        implements MutationStrategy {

    private static final int MIN_STROKE_COUNT = 20;
    private static final double MAX_ABS_CURVATURE = 0.9;

    private Random random;

    private double mutationRate;

    /**
     * Chance, per mutate() call, of one structural change
     * (add/delete/reorder a stroke) happening to the individual.
     */
    private double structuralMutationRate;

    /**
     * Multiplies every parametric mutation's Gaussian sigma
     * (position/angle/length/colour/opacity). EvolutionRunner
     * decays this over time for finer creep as a stage refines,
     * and boosts it back up on stagnation for a bigger kick.
     */
    private double mutationSigmaScale;

    private double canvasWidth;
    private double canvasHeight;

    private TargetImageSampler targetSampler;
    private Brush brush;
    private InitMode initMode;

    public RandomMutation(double mutationRate, double structuralMutationRate, double mutationSigmaScale, double canvasWidth, double canvasHeight, TargetImageSampler targetSampler, Brush brush, Random random, InitMode initMode) {

        this.random = random;

        this.mutationRate = mutationRate;
        this.structuralMutationRate = structuralMutationRate;
        this.mutationSigmaScale = mutationSigmaScale;

        this.canvasWidth = canvasWidth;
        this.canvasHeight = canvasHeight;

        this.targetSampler = targetSampler;
        this.brush = brush;
        this.initMode = initMode;
    }

    /**
     * Lets EvolutionRunner's per-generation adaptive control push
     * updated rates/sigma into an already-constructed instance,
     * instead of only being able to set them once at construction.
     */
    public void setMutationRate(double mutationRate) {
        this.mutationRate = mutationRate;
    }

    public void setStructuralMutationRate(double structuralMutationRate) {
        this.structuralMutationRate = structuralMutationRate;
    }

    public void setMutationSigmaScale(double mutationSigmaScale) {
        this.mutationSigmaScale = mutationSigmaScale;
    }

    @Override
    public void mutate(
            Individual individual
    ) {

        for (BrushStroke stroke : individual.getStrokes()) {

            /*
             * Decide whether this stroke mutates.
             */
            if (random.nextDouble() > mutationRate) {

                continue;
            }

            /*
             * Randomly choose what property
             * of the stroke to mutate.
             */
            int mutationType = random.nextInt(7);

            switch (mutationType) {

                case 0:
                    mutatePosition(stroke);
                    break;

                case 1:
                    mutateAngle(stroke);
                    break;

                case 2:
                    mutateLength(stroke);
                    break;

                case 3:
                    mutateColor(stroke);
                    break;

                case 4:
                    mutateOpacity(stroke);
                    break;

                case 5:
                    mutateSeed(stroke);
                    break;

                case 6:
                    mutateCurvature(stroke);
                    break;
            }
        }

        mutateStructure(individual);
    }

    /**
     * Stroke count and paint order are evolvable too: a stroke
     * can be added or removed, and any two strokes can swap
     * paint order. These are the moves parametric mutation
     * (position/angle/length/colour/opacity) cannot make, since
     * they change the shape of the genome rather than a value
     * within it.
     */
    private void mutateStructure(Individual individual) {

        if (random.nextDouble() > structuralMutationRate) {
            return;
        }

        int strokeCount = individual.getStrokeCount();

        int operation = random.nextInt(3);

        switch (operation) {

            case 0: {
                BrushStroke newStroke = StrokeFactory.createRandomStroke(brush, canvasWidth, canvasHeight, targetSampler, 20, 120, random, initMode);

                individual.insertStroke(random.nextInt(strokeCount + 1), newStroke);

                break;
            }

            case 1: {
                if (strokeCount > MIN_STROKE_COUNT) {
                    individual.removeStroke(random.nextInt(strokeCount));
                }

                break;
            }

            case 2: {
                if (strokeCount >= 2) {
                    int indexA = random.nextInt(strokeCount);
                    int indexB = random.nextInt(strokeCount);

                    individual.swapStrokes(indexA, indexB);
                }

                break;
            }
        }
    }

    private void mutatePosition(
            BrushStroke stroke
    ) {

        double newX = stroke.getX() + random.nextGaussian() * 20 * mutationSigmaScale;

        double newY = stroke.getY() + random.nextGaussian() * 20 * mutationSigmaScale;

        /*
         * Keep stroke inside canvas.
         */
        newX = Math.max(0, Math.min(canvasWidth, newX));

        newY = Math.max(0, Math.min(canvasHeight, newY));

        stroke.setX(newX);
        stroke.setY(newY);
    }

    /**
     * Re-anchors to the target's local edge/flow direction at the
     * stroke's current position rather than drifting the existing
     * angle, mirroring mutateColor. Strokes are born with a fully
     * random angle (see StrokeFactory), so without this anchor
     * they'd have to find the right orientation via a slow,
     * undirected Gaussian walk.
     */
    private void mutateAngle(
            BrushStroke stroke
    ) {

        double targetAngle = targetSampler.sampleFlowAngleDegrees(stroke.getX(), stroke.getY());

        double newAngle = targetAngle + random.nextGaussian() * 15 * mutationSigmaScale;

        stroke.setAngle(newAngle);
    }

    private void mutateLength(
            BrushStroke stroke
    ) {

        double newLength = stroke.getLength() + random.nextGaussian() * 15 * mutationSigmaScale;

        newLength = Math.max(5, Math.min(200, newLength));

        stroke.setLength(newLength);
    }

    /**
     * Re-samples the target's colour at the stroke's current
     * position rather than drifting the existing colour, so
     * mutation stays anchored to what the target actually looks
     * like there instead of doing a blind random walk.
     */
    private void mutateColor(BrushStroke stroke) {

        Color targetColor = targetSampler.sampleColor(stroke.getX(), stroke.getY());

        double red = clamp(targetColor.getRed() + random.nextGaussian() * 0.05 * mutationSigmaScale);

        double green = clamp(targetColor.getGreen() + random.nextGaussian() * 0.05 * mutationSigmaScale);

        double blue = clamp(targetColor.getBlue() + random.nextGaussian() * 0.05 * mutationSigmaScale);

        stroke.setColor(Color.color(red, green, blue));
    }

    private void mutateOpacity(BrushStroke stroke) {

        double newOpacity = stroke.getOpacity() + random.nextGaussian() * 0.05 * mutationSigmaScale;

        /*
         * Capped low so strokes keep mixing rather than any
         * single stroke overwriting everything beneath it.
         */
        newOpacity = clamp(newOpacity, 0.0, 0.4);

        stroke.setOpacity(newOpacity);
    }

    /**
     * Gaussian creep on how much the stroke bows away from
     * straight (see BrushStroke.curvature). Clamped well short of
     * a full loop so strokes stay recognisably brush-like.
     */
    private void mutateCurvature(BrushStroke stroke) {

        double newCurvature = stroke.getCurvature() + random.nextGaussian() * 0.15 * mutationSigmaScale;

        newCurvature = clamp(newCurvature, -MAX_ABS_CURVATURE, MAX_ABS_CURVATURE);

        stroke.setCurvature(newCurvature);
    }

    /**
     * Reassigns the bristle-jitter seed to a fresh random value,
     * so evolution can search over bristle textures too (see
     * BrushStroke.seed / BrushRenderer). Unlike the other
     * parametric mutations this isn't a Gaussian creep around the
     * current value: the seed has no meaningful "nearby" value, so
     * mutating it is a full re-roll, not scaled by
     * mutationSigmaScale.
     */
    private void mutateSeed(BrushStroke stroke) {
        stroke.setSeed(random.nextInt());
    }

    private double clamp(double value) {
        return clamp(value, 0.0, 1.0);
    }

    private double clamp(double value, double min, double max) {

        return Math.max(min, Math.min(max, value));
    }
}
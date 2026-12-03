package src.fitness;

import java.awt.image.BufferedImage;
import java.util.Arrays;

import javafx.scene.image.PixelReader;
import javafx.scene.paint.Color;

import src.image.TargetImageSampler;
import src.model.BrushStroke;
import src.model.Individual;
import src.rendering.FastCanvasRenderer;

/**
 * Multi-resolution (Gaussian-pyramid-style) MSE: full-resolution
 * pixel error alone gives a weak signal about large-scale
 * composition, so error is measured at coarser downsampled
 * levels too and summed across levels. RGB channels are
 * luma-weighted so error in perceptually brighter channels
 * counts more. An optional per-pixel ROI weight (e.g. from an
 * interactive brush) further upweights regions the user cares
 * about most.
 *
 * Renders candidates via FastCanvasRenderer (Java2D/BufferedImage)
 * rather than a JavaFX Canvas, so this class has no JavaFX
 * Application Thread dependency and calculateFitness() is safe to
 * call concurrently across a population (see
 * EvolutionEngine.evaluatePopulation).
 */
public class PyramidFitness implements FitnessFunction {

    private static final int LEVELS = 4;

    private static final double LUMA_R = 0.299;
    private static final double LUMA_G = 0.587;
    private static final double LUMA_B = 0.114;

    // Reference values a "very painterly" individual is judged against: few strokes, long strokes, noticeably curved strokes.
     
    // 
    private static final double PAINTERLY_REFERENCE_STROKE_COUNT = 60;
    private static final double PAINTERLY_REFERENCE_LENGTH = 110;
    private static final double PAINTERLY_REFERENCE_CURVATURE = 0.35;

    /**
     * How much a "very painterly" penalty can add to fitness at
     * painterlyWeight=1, in the same units as pixel error. Chosen
     * to be a real nudge without being able to swamp accuracy
     * entirely, given this project's typical pixel-fitness values.
     */
    private static final double PAINTERLY_MAX_PENALTY = 0.05;

    private final FastCanvasRenderer renderer;

    private final int fullWidth;
    private final int fullHeight;

    private final int minLevel;

    /**
     * 0 = fitness is pure pixel accuracy (the original behaviour).
     * 1 = fitness also substantially rewards "painterly" traits:
     * fewer, longer, more curved strokes. Set from the UI's
     * faithful/painterly slider so the user sets the tradeoff and
     * the GA optimizes it, rather than the user hand-picking
     * individual strokes.
     */
    private final double painterlyWeight;

    private final int[] levelWidths = new int[LEVELS];
    private final int[] levelHeights = new int[LEVELS];

    private final double[][][][] targetLevels = new double[LEVELS][][][];
    private final double[][][] weightLevels = new double[LEVELS][][];
    private final double[] totalWeightPerLevel = new double[LEVELS];

    /**
     * One set of per-level candidate buffers per worker thread,
     * overwritten and reused on every evaluation instead of
     * allocated fresh. The full-resolution level alone is ~11MB
     * (800x600x3 doubles); reallocating that per individual per
     * generation is what drove a long run into a native
     * out-of-memory crash from GC churn, not a logic bug.
     */
    private final ThreadLocal<double[][][][]> scratchCandidateLevels =
            ThreadLocal.withInitial(() -> {
                double[][][][] levels = new double[LEVELS][][][];
                for (int level = 0; level < LEVELS; level++) {
                    levels[level] = new double[levelHeights[level]]
                            [levelWidths[level]][3];
                }
                return levels;
            });

    public PyramidFitness(TargetImageSampler targetSampler, FastCanvasRenderer renderer) {
        this(targetSampler, renderer, null, 0, 0);
    }

    /**
     * @param roiWeight nullable full-resolution [y][x] weight
     *        map; 1.0 everywhere is used when null.
     * @param minLevel skips pyramid levels finer than this (0 =
     *        full resolution, LEVELS-1 = coarsest) when summing
     *        error. Early coarse-to-fine stages pass a higher
     *        minLevel: comparing at full resolution is both the
     *        most expensive part of an evaluation and, per the
     *        pyramid rationale above, the weakest signal about
     *        large-scale composition while strokes are still
     *        coarse, so skipping it is a genuine speedup, not just
     *        a lower-quality shortcut.
     * @param painterlyWeight 0..1, see the field doc above.
     */
    public PyramidFitness(TargetImageSampler targetSampler, FastCanvasRenderer renderer, double[][] roiWeight, int minLevel, double painterlyWeight) {

        this.renderer = renderer;
        this.minLevel = minLevel;
        this.painterlyWeight = painterlyWeight;

        this.fullWidth = targetSampler.getWidth();
        this.fullHeight = targetSampler.getHeight();

        double[][] weight = roiWeight != null ? roiWeight : uniformWeight(fullWidth, fullHeight);

        for (int level = 0; level < LEVELS; level++) {

            int divisor = 1 << level;

            int w = Math.max(1, fullWidth / divisor);
            int h = Math.max(1, fullHeight / divisor);

            levelWidths[level] = w;
            levelHeights[level] = h;

            targetLevels[level] = downsampleRGB(targetSampler.getPixelReader(), fullWidth, fullHeight, w, h);

            weightLevels[level] = downsampleScalar(weight, fullWidth, fullHeight, w, h);

            double totalWeight = 0.0;

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    totalWeight += weightLevels[level][y][x];
                }
            }

            totalWeightPerLevel[level] = totalWeight;
        }
    }

    @Override
    public double calculateFitness(Individual individual) {

        BufferedImage candidateImage = renderer.renderProxy(individual);

        double[][][][] candidateLevels = scratchCandidateLevels.get();

        double totalError = 0.0;

        for (int level = minLevel; level < LEVELS; level++) {

            int w = levelWidths[level];
            int h = levelHeights[level];

            double[][][] candidateLevel = candidateLevels[level];

            downsampleRGB(candidateImage, fullWidth, fullHeight, w, h, candidateLevel);

            double[][][] targetLevel = targetLevels[level];
            double[][] weightLevel = weightLevels[level];

            double levelError = 0.0;

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {

                    double dr = targetLevel[y][x][0] - candidateLevel[y][x][0];

                    double dg = targetLevel[y][x][1] - candidateLevel[y][x][1];

                    double db = targetLevel[y][x][2] - candidateLevel[y][x][2];

                    double pixelError = LUMA_R * dr * dr + LUMA_G * dg *  + LUMA_B * db * db;

                    levelError += pixelError * weightLevel[y][x];
                }
            }

            // Average per unit weight so levels with fewer
            // pixels aren't automatically weighted lower.
            totalError += levelError / totalWeightPerLevel[level];
        }

        if (painterlyWeight > 0) {
            totalError += painterlyWeight * PAINTERLY_MAX_PENALTY * painterlyPenalty(individual);
        }

        return totalError;
    }

    /**
     * 0 for an individual that already matches the "painterly"
     * reference (few, long, curved strokes); grows the further it
     * is from that in stroke count, average length, and average
     * curvature. Added to pixel error (scaled by painterlyWeight)
     * rather than replacing it, so accuracy is nudged toward a
     * painterly style rather than abandoned for one.
     */
    private double painterlyPenalty(Individual individual) {

        int strokeCount = individual.getStrokeCount();

        double totalLength = 0;
        double totalAbsCurvature = 0;

        for (BrushStroke stroke : individual.getStrokes()) {
            totalLength += stroke.getLength();
            totalAbsCurvature += Math.abs(stroke.getCurvature());
        }

        double avgLength = strokeCount > 0 ? totalLength / strokeCount : 0;

        double avgAbsCurvature = strokeCount > 0 ? totalAbsCurvature / strokeCount : 0;

        double countPenalty = clamp01(strokeCount / PAINTERLY_REFERENCE_STROKE_COUNT - 1);

        double lengthPenalty = clamp01(1 - avgLength / PAINTERLY_REFERENCE_LENGTH);

        double curvaturePenalty = clamp01(1 - avgAbsCurvature / PAINTERLY_REFERENCE_CURVATURE);

        return (countPenalty + lengthPenalty + curvaturePenalty) / 3.0;
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static double[][] uniformWeight(int width, int height) {

        double[][] weight = new double[height][width];

        for (double[] row : weight) {
            Arrays.fill(row, 1.0);
        }

        return weight;
    }

    private static double[][][] downsampleRGB(PixelReader reader, int srcWidth, int srcHeight, int dstWidth, int dstHeight) {

        double[][][] out = new double[dstHeight][dstWidth][3];

        double scaleX = (double) srcWidth / dstWidth;
        double scaleY = (double) srcHeight / dstHeight;

        for (int dy = 0; dy < dstHeight; dy++) {

            int y0 = (int) Math.floor(dy * scaleY);

            int y1 = Math.min(srcHeight, Math.max(y0 + 1, (int) Math.floor((dy + 1) * scaleY)));

            for (int dx = 0; dx < dstWidth; dx++) {

                int x0 = (int) Math.floor(dx * scaleX);

                int x1 = Math.min(srcWidth, Math.max(x0 + 1, (int) Math.floor((dx + 1) * scaleX)));

                double r = 0;
                double g = 0;
                double b = 0;
                int count = 0;

                for (int y = y0; y < y1; y++) {
                    for (int x = x0; x < x1; x++) {

                        Color c = reader.getColor(x, y);

                        r += c.getRed();
                        g += c.getGreen();
                        b += c.getBlue();

                        count++;
                    }
                }

                out[dy][dx][0] = r / count;
                out[dy][dx][1] = g / count;
                out[dy][dx][2] = b / count;
            }
        }

        return out;
    }

    /**
     * Same downsampling as the PixelReader overload above (used
     * for the target, precomputed once at construction), but
     * reading from the Java2D candidate render instead. Both
     * BufferedImage.getRGB and JavaFX's colours pack channels the
     * same way (0-255 per channel), just accessed differently.
     *
     * Writes into the caller-provided (reused, per-thread) out
     * array rather than allocating a new one every evaluation.
     */
    private static void downsampleRGB(
            BufferedImage image,
            int srcWidth, int srcHeight,
            int dstWidth, int dstHeight,
            double[][][] out
    ) {

        double scaleX = (double) srcWidth / dstWidth;
        double scaleY = (double) srcHeight / dstHeight;

        for (int dy = 0; dy < dstHeight; dy++) {

            int y0 = (int) Math.floor(dy * scaleY);

            int y1 = Math.min(srcHeight, Math.max(y0 + 1, (int) Math.floor((dy + 1) * scaleY)));

            for (int dx = 0; dx < dstWidth; dx++) {

                int x0 = (int) Math.floor(dx * scaleX);

                int x1 = Math.min(srcWidth, Math.max(x0 + 1, (int) Math.floor((dx + 1) * scaleX)));

                double r = 0;
                double g = 0;
                double b = 0;
                int count = 0;

                for (int y = y0; y < y1; y++) {
                    for (int x = x0; x < x1; x++) {

                        int argb = image.getRGB(x, y);

                        r += ((argb >> 16) & 0xFF) / 255.0;
                        g += ((argb >> 8) & 0xFF) / 255.0;
                        b += (argb & 0xFF) / 255.0;

                        count++;
                    }
                }

                out[dy][dx][0] = r / count;
                out[dy][dx][1] = g / count;
                out[dy][dx][2] = b / count;
            }
        }
    }

    private static double[][] downsampleScalar(double[][] src, int srcWidth, int srcHeight, int dstWidth, int dstHeight) {

        double[][] out = new double[dstHeight][dstWidth];

        double scaleX = (double) srcWidth / dstWidth;
        double scaleY = (double) srcHeight / dstHeight;

        for (int dy = 0; dy < dstHeight; dy++) {

            int y0 = (int) Math.floor(dy * scaleY);

            int y1 = Math.min(srcHeight, Math.max(y0 + 1, (int) Math.floor((dy + 1) * scaleY)));

            for (int dx = 0; dx < dstWidth; dx++) {

                int x0 = (int) Math.floor(dx * scaleX);

                int x1 = Math.min(srcWidth, Math.max(x0 + 1, (int) Math.floor((dx + 1) * scaleX)));

                double sum = 0;
                int count = 0;

                for (int y = y0; y < y1; y++) {
                    for (int x = x0; x < x1; x++) {
                        sum += src[y][x];
                        count++;
                    }
                }

                out[dy][dx] = sum / count;
            }
        }

        return out;
    }
}

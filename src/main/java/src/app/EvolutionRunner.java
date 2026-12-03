package src.app;

import java.util.Random;

import javafx.scene.image.Image;

import src.evolution.CrossoverStrategy;
import src.evolution.EvolutionEngine;
import src.evolution.RandomMutation;
import src.evolution.SelectionStrategy;
import src.evolution.SpatialCrossover;
import src.evolution.TournamentSelection;
import src.fitness.FitnessFunction;
import src.fitness.PyramidFitness;
import src.image.TargetImageSampler;
import src.model.Brush;
import src.model.InitMode;
import src.model.Individual;
import src.model.Population;
import src.rendering.CanvasRenderer;
import src.rendering.FastCanvasRenderer;
import src.util.FitnessLogger;

/**
 * Orchestrates the evolution pipeline one small step at a time (one GA generation) so a caller on the JavaFX Application
 * Logs fitness-per-generation to a CSV for convergence plots.
 */
public class EvolutionRunner {

    private static final long SEED = 42L;

    private static final int POPULATION_SIZE = 20;

    
     // Strokes are now born with a fully random angle/colour 
     
    private static final int GENERATIONS_PER_STAGE = 20;

    // Coarse-to-fine: fewer, larger strokes first; more, smaller strokes in later stages. 
    private static final int[] STAGE_STROKE_COUNTS = { 100, 150, 200 };
    private static final double[] STAGE_MIN_LENGTH = { 80, 40, 15 };
    private static final double[] STAGE_MAX_LENGTH = { 220, 120, 60 };

    private static final double STAGE_LENGTH_SHRINK_FACTOR = 1.4;
    private static final double MIN_STROKE_LENGTH_FLOOR = 4;
    private static final double MAX_STROKE_LENGTH_FLOOR = 10;

    /**
     * Minimum pyramid level (see PyramidFitness) compared during each of the initial ramp's stages: 0 = full resolution,
     * higher = coarser-only. 
     */
    private static final int[] STAGE_MIN_PYRAMID_LEVEL = { 2, 1, 0 };

    // Adaptive mutation: once stroke length bottoms out at the floors above, every further stage searches an identical
    // parameter range, so fixed mutation rates/magnitudes tend to let the population settle and stop improving. 
    private static final double BASE_MUTATION_RATE = 0.10;
    private static final double BASE_STRUCTURAL_MUTATION_RATE = 0.15;
    private static final double BASE_MUTATION_SIGMA_SCALE = 1.0;

    /*
     * Lowered from the original 0.6/0.6/2.0 ceilings: with fully
     * random birth angle/colour, an uncorrected stroke is much
     * worse than it used to be, and structural mutation's "add a
     * stroke" op (RandomMutation.mutateStructure) injects a fresh
     * uncorrected one straight into the individual.
     */
    private static final double MAX_MUTATION_RATE = 0.3;
    private static final double MAX_STRUCTURAL_MUTATION_RATE = 0.25;
    private static final double MAX_MUTATION_SIGMA_SCALE = 1.4;
    private static final double MIN_MUTATION_SIGMA_SCALE = 0.15;
    private static final double MUTATION_RATE_GROWTH_FACTOR = 1.4;
    private static final double MUTATION_RATE_DECAY_FACTOR = 0.85;

    /**
     * Below this relative improvement, a single generation counts as "stagnating". 
     */
    private static final double STAGNATION_RELATIVE_IMPROVEMENT_THRESHOLD = 0.002;

    /**
     * Fitness (lower = better, see PyramidFitness) at or below
     * which the best individual is considered a perfect match to
     * the target. Zero is the mathematically exact match; a tiny
     * positive epsilon is used instead purely to tolerate
     * floating-point noise, not to accept a "close enough" result.
     */
    private static final double PERFECT_FITNESS_EPSILON = 1e-9;

    private enum Phase { GA_STAGE, DONE }

    private final TargetImageSampler targetSampler;
    private final double canvasWidth;
    private final double canvasHeight;
    private final double[][] roiWeight;
    private final double painterlyWeight;

    private final Random random = new Random(SEED);
    private final Brush brush;
    private final FitnessLogger logger;
    private final InitMode initMode;
    private final String runLabel;

    private Phase phase = Phase.GA_STAGE;

    private int stageIndex;
    private int generationInStage;
    private EvolutionEngine currentEngine;
    private CanvasRenderer currentStageRenderer;
    private FastCanvasRenderer currentStageFastRenderer;
    private Image frozenBackground;

    private double mutationRate = BASE_MUTATION_RATE;
    private double structuralMutationRate = BASE_STRUCTURAL_MUTATION_RATE;
    private double mutationSigmaScale = BASE_MUTATION_SIGMA_SCALE;

    /**
     * Reset to null at the start of every stage (see beginStage),
     * so a stage's first generation - whose fitness jumps due to
     * the fresh batch of strokes just added, not real regression -
     * is never compared against the previous stage's very different
     * scale (stroke count/pyramid level can both change per stage).
     */
    private Double previousGenerationFitness;

    private RandomMutation currentMutation;

    /**
     * @param roiWeight nullable full-resolution [y][x] fitness
     *        weight map from the interactive ROI brush.
     * @param painterlyWeight 0..1; how much fitness rewards
     *        "painterly" traits (fewer, longer, more curved
     *        strokes) alongside pixel accuracy. See
     *        PyramidFitness.
     * @param initMode whether new strokes (initial population and
     *        structural mutation's add-stroke op) are born
     *        target-informed or fully random. See StrokeFactory.
     * @param runLabel identifies this run (e.g. "biased",
     *        "random") in console output and in the shared CSV's
     *        mode column, so multiple runs can share one log file
     *        and be told apart in a plot.
     * @param logger CSV fitness logger, owned and closed by the
     *        caller (may be shared across multiple EvolutionRunner
     *        instances run side by side).
     */
    public EvolutionRunner(TargetImageSampler targetSampler, double canvasWidth, double canvasHeight, double[][] roiWeight, double painterlyWeight, InitMode initMode, String runLabel, FitnessLogger logger) {
        this.targetSampler = targetSampler;
        this.canvasWidth = canvasWidth;
        this.canvasHeight = canvasHeight;
        this.roiWeight = roiWeight;
        this.painterlyWeight = painterlyWeight;
        this.initMode = initMode;
        this.runLabel = runLabel;

        this.brush = new Brush(20, 45, 2, 1, random);
        this.logger = logger;

        beginStage(0);
    }

    private void beginStage(int stage) {

        stageIndex = stage;
        generationInStage = 0;

        currentStageRenderer = new CanvasRenderer(canvasWidth, canvasHeight, targetSampler.getMeanColor());

        currentStageFastRenderer = new FastCanvasRenderer((int) canvasWidth, (int) canvasHeight, targetSampler.getMeanColor());

        if (frozenBackground != null) {
            currentStageRenderer.setBackgroundImage(frozenBackground);
            currentStageFastRenderer.setBackgroundImage(frozenBackground);
        }

        FitnessFunction fitness = new PyramidFitness(targetSampler, currentStageFastRenderer, roiWeight, minPyramidLevelForStage(stage), painterlyWeight);

        Population population = new Population(POPULATION_SIZE, brush, strokeCountForStage(stage), canvasWidth, canvasHeight, targetSampler, minLengthForStage(stage), maxLengthForStage(stage), random, initMode);

        SelectionStrategy selection = new TournamentSelection(3, random);

        CrossoverStrategy crossover = new SpatialCrossover(canvasWidth, canvasHeight, random);

        currentMutation = new RandomMutation(mutationRate, structuralMutationRate, mutationSigmaScale, canvasWidth, canvasHeight, targetSampler, brush, random, initMode);

        currentEngine = new EvolutionEngine( population, fitness, selection, crossover, currentMutation, logger, runLabel + "-stage" + stage, stage * GENERATIONS_PER_STAGE);

        previousGenerationFitness = null;

        phase = Phase.GA_STAGE;
    }

    /**
     * Stroke count for a given stage index. Stages beyond the
     * tuned initial ramp reuse its last stroke count indefinitely
     * (only stroke length keeps shrinking further).
     */
    private int strokeCountForStage(int stage) {
        return STAGE_STROKE_COUNTS[Math.min(stage, STAGE_STROKE_COUNTS.length - 1)];
    }

    /**
     * Minimum stroke length for a given stage index, extrapolating
     * past the tuned ramp by shrinking geometrically (with a
     * floor) so refinement can keep going instead of stopping at a
     * fixed stage count.
     */
    private double minLengthForStage(int stage) {

        if (stage < STAGE_MIN_LENGTH.length) {
            return STAGE_MIN_LENGTH[stage];
        }

        int extraStages = stage - STAGE_MIN_LENGTH.length + 1;
        double shrunk = STAGE_MIN_LENGTH[STAGE_MIN_LENGTH.length - 1] / Math.pow(STAGE_LENGTH_SHRINK_FACTOR, extraStages);

        return Math.max(MIN_STROKE_LENGTH_FLOOR, shrunk);
    }

    private double maxLengthForStage(int stage) {

        if (stage < STAGE_MAX_LENGTH.length) {
            return STAGE_MAX_LENGTH[stage];
        }

        int extraStages = stage - STAGE_MAX_LENGTH.length + 1;
        double shrunk = STAGE_MAX_LENGTH[STAGE_MAX_LENGTH.length - 1] / Math.pow(STAGE_LENGTH_SHRINK_FACTOR, extraStages);

        return Math.max(MAX_STROKE_LENGTH_FLOOR, shrunk);
    }

    /**
     * Minimum (i.e. coarsest cutoff) pyramid level to include when
     * scoring a stage. Stages beyond the tuned initial ramp reuse
     * its last entry (0, full resolution), once strokes are fine
     * enough that full-detail comparison is worth its cost.
     */
    private int minPyramidLevelForStage(int stage) {
        return STAGE_MIN_PYRAMID_LEVEL[Math.min(stage, STAGE_MIN_PYRAMID_LEVEL.length - 1)];
    }

    /**
     * Advances the run by one GA generation. Safe to call
     * repeatedly from the JavaFX Application Thread between
     * renders; each call does a small, bounded amount of work.
     *
     * @return true if there is more work to do, false once a
     *         perfect match has been found.
     */
    public boolean step() {

        if (phase == Phase.GA_STAGE) {
            stepGaGeneration();
        }

        return phase != Phase.DONE;
    }

    private void finish() {
        phase = Phase.DONE;
    }

    private void stepGaGeneration() {

        currentEngine.evolveOneGeneration();
        generationInStage++;

        Individual best = currentEngine.getBestIndividual();
        int globalGeneration = stageIndex * GENERATIONS_PER_STAGE + generationInStage;

        System.out.println("[" + runLabel + "] Generation " + globalGeneration + " | Best fitness: " + best.getFitness());

        logger.log(runLabel + "-stage" + stageIndex, globalGeneration, best.getFitness());

        adaptMutationRates(best.getFitness());
        previousGenerationFitness = best.getFitness();

        if (best.getFitness() <= PERFECT_FITNESS_EPSILON) {

            frozenBackground = currentStageRenderer.renderToImageFull(best);

            System.out.println("[" + runLabel + "] Perfect match found at generation " + globalGeneration + "; stopping.");

            finish();
            return;
        }

        if (generationInStage >= GENERATIONS_PER_STAGE) {

            frozenBackground = currentStageRenderer.renderToImageFull(best);

            double stageFitness = best.getFitness();

            boolean pyramidLevelChanged = stageIndex > 0 && minPyramidLevelForStage(stageIndex) != minPyramidLevelForStage(stageIndex - 1);

            System.out.println(
                    "[" + runLabel + "] Stage " + stageIndex + " complete. Fitness="
                    + stageFitness
                    + (pyramidLevelChanged
                            ? " (not comparable to the previous stage:"
                            + " pyramid detail changed)" : "")
                    + ". mutationRate=" + mutationRate
                    + " structuralMutationRate=" + structuralMutationRate
                    + " mutationSigmaScale=" + mutationSigmaScale
                    + ". Starting stage " + (stageIndex + 1)
                    + " (no stage limit; runs until a perfect match"
                    + " is found).");

            beginStage(stageIndex + 1);
        }
    }

    /**
     * Escalates mutation rate, structural rate, and step-size sigma
     * when the current generation barely improved on the one
     * before it (stagnation) - reintroducing both more frequent and
     * bigger mutations to escape a local optimum.
     */
    private void adaptMutationRates(double currentFitness) {

        if (previousGenerationFitness == null) {
            return;
        }

        double relativeImprovement = previousGenerationFitness > 0 ? (previousGenerationFitness - currentFitness) / previousGenerationFitness : 0;

        boolean stagnating = relativeImprovement < STAGNATION_RELATIVE_IMPROVEMENT_THRESHOLD;

        if (stagnating) {

            mutationRate = Math.min(MAX_MUTATION_RATE, mutationRate * MUTATION_RATE_GROWTH_FACTOR);

            structuralMutationRate = Math.min(MAX_STRUCTURAL_MUTATION_RATE, structuralMutationRate * MUTATION_RATE_GROWTH_FACTOR);

            mutationSigmaScale = Math.min(MAX_MUTATION_SIGMA_SCALE, mutationSigmaScale * MUTATION_RATE_GROWTH_FACTOR);

        } else {

            mutationRate = Math.max(BASE_MUTATION_RATE, mutationRate * MUTATION_RATE_DECAY_FACTOR);

            structuralMutationRate = Math.max(BASE_STRUCTURAL_MUTATION_RATE, structuralMutationRate * MUTATION_RATE_DECAY_FACTOR);

            mutationSigmaScale = Math.max(MIN_MUTATION_SIGMA_SCALE, mutationSigmaScale * MUTATION_RATE_DECAY_FACTOR);
        }

        currentMutation.setMutationRate(mutationRate);
        currentMutation.setStructuralMutationRate(structuralMutationRate);
        currentMutation.setMutationSigmaScale(mutationSigmaScale);
    }

    public boolean isDone() {
        return phase == Phase.DONE;
    }

    /**
     * The current best individual's fitness (lower = better), for
     * a live numeric readout alongside the preview image.
     */
    public double getBestFitness() {
        return currentEngine.getBestIndividual().getFitness();
    }

    /**
     * The current best-so-far, rendered in full bristle detail.
     */
    public Image getPreviewImage() {
        return currentStageRenderer.renderToImageFull(currentEngine.getBestIndividual());
    }

    /**
     * The finished result. Only meaningful once {@link #isDone()}
     * is true, but is also the correct "final" image to show as
     * soon as the most recent stage completes.
     */
    public Image getFinalImage() {
        return frozenBackground;
    }
}

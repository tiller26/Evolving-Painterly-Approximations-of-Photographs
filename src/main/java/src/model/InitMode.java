package src.model;

/**
 * Selects how a brand-new stroke's angle and colour are chosen at
 * birth (StrokeFactory.createRandomStroke), used both for the
 * initial population and for structural mutation's "add a
 * stroke" op (RandomMutation), so an entire run stays consistent
 * about which strategy it's testing.
 */
public enum InitMode {

    /**
     * Angle biased toward the target's local edge/flow direction
     * and colour biased toward the target's pixel colour at that
     * position, each with a small Gaussian perturbation. The
     * default: an informed/seeded initialization.
     */
    TARGET_INFORMED,

    /**
     * Angle and colour drawn uniformly at random, independent of
     * the target image. Baseline for comparing against
     * TARGET_INFORMED.
     */
    RANDOM
}

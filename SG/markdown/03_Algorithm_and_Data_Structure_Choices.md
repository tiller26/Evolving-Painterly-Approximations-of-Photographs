# 03 — Algorithm and Data-Structure Choices: the "Why this way?" file

For each choice: **What** the code does → **Alternatives** → **Why this one** → **Cost / limitation**.
Use these as ready-made answers to "why did you…?".

> Legend: **[Code says]** = the reason is stated in your own code comments. **[Theory support]** = standard theory that justifies the choice, offered to help you defend it.

---

# A. Algorithm choices

## A1. A Genetic Algorithm (population-based metaheuristic) at all
- **Alternatives:** hill climbing (one candidate; the popular "Mona Lisa" approach), simulated annealing, gradient descent via differentiable rendering, random search.
- **Why GA:** [Theory support] non-differentiable, variable-length, order-sensitive genome; population gives parallelism and diversity; crossover can combine good regions from different individuals. The module is about optimisation/metaheuristics.
- **Cost:** many fitness evaluations (40 per generation), hence the engineering effort on speed.

## A2. Representation: ordered, variable-length list of parametric strokes
- **Alternatives:** fixed-size vector of floats; bitstrings; translucent polygons (Alsing); a pixel grid.
- **Why strokes:** the *goal* is a painterly look — a stroke is the natural primitive. 9 numeric genes per stroke. A list allows add/delete/reorder. Order = paint order = a real part of the solution.
- **Cost:** variable length breaks standard fixed-length crossover → needed a custom spatial crossover.

## A3. Fitness: multi-resolution (pyramid) weighted MSE
- **What:** `Σ_levels  Σ_pixels w·(0.299ΔR²+0.587ΔG²+0.114ΔB²) / Σw`.
- **Alternatives:** plain full-res MSE (`PixelFitness`, still in the repo as the first version), SSIM, perceptual/CNN metrics, colour-space (Lab) distance.
- **Why pyramid:** [Code says] full-res pixel error is a weak signal for large-scale composition; coarse levels give a smoother landscape. Normalising each level by its weight stops fine levels dominating just because they have more pixels.
- **Why luma weights:** [Code says] perceptually brighter channels count more. (Honest note: strictly, weighting *errors* by luma coefficients is a heuristic; a proper perceptual approach would convert to Lab. It's cheap and reasonable.)
- **Why MSE (squared) rather than absolute error:** penalises large mistakes more; smooth. [Theory support]
- **Cost:** 4 downsamples per evaluation; each reads the full 800×600 image (box filter from the source each time) → ~1.9 M pixel reads for full evaluation. A cascaded pyramid would be ~1.33× rather than 4×.

## A4. Optional ROI weighting
- **What:** the user paints regions; weight = 1 + 4·alpha (1…5). Errors there count up to 5× more.
- **Why:** [Code says] lets the user steer the GA toward regions they care about (faces, focal point) without hand-placing strokes; weights are just multiplied into the error, so no change to the GA itself.

## A5. Optional "painterly" penalty
- **What:** `+ painterlyWeight × 0.05 × mean(countPenalty, lengthPenalty, curvaturePenalty)`.
  - `countPenalty = clamp01(strokeCount/60 − 1)`: penalise more than 60 strokes.
  - `lengthPenalty = clamp01(1 − avgLength/110)`: penalise short strokes.
  - `curvaturePenalty = clamp01(1 − avgAbsCurvature/0.35)`: penalise straight strokes.
- **Why:** [Code says] a faithful↔painterly **slider** gives the user a trade-off knob, and the GA optimises it, rather than the user hand-picking strokes. It's a **penalty method** (soft constraint) — a standard constrained-optimisation technique: add a penalty term to the objective instead of forbidding solutions.
- **Cost / note:** the penalty is capped at 0.05 so it can nudge but not overwhelm accuracy. In your logged runs the slider was 0 (default; `HeadlessRunner` passes 0.0), so the penalty was **off** in the experiments.

## A6. Selection: tournament, k = 3
- See theory §3.4. [Theory support] Comparison-based (robust to the stage-dependent fitness scale), O(k), one pressure knob, moderate pressure with N=20 (best wins a tournament ≈ 14.3 % of the time, worst ≈ 0.0125 %).
- **Alternatives:** roulette wheel (needs error→probability conversion, sensitive to scale), rank selection, truncation, (μ,λ)-ES.
- **Why k=3 not 2 or 7:** with a small population (20), too high k causes premature convergence; k=2 is weaker. 3 is a conventional middle value. (Say "chosen as a standard moderate value; not tuned in an exhaustive sweep" if asked — be honest.)

## A7. Crossover: spatial (line-split), not one-point
- **What:** random line through the canvas; parent 1 contributes strokes on one side, parent 2 on the other.
- **Why:** [Code says] "Index-based crossover recombines unrelated marks in unrelated places, since stroke index has no spatial meaning; this preserves genuinely meaningful building blocks, since fitness itself is spatially decomposable." Building-block hypothesis.
- **Detail:** random offset is bounded by the projections of the four canvas corners so the line always actually crosses the canvas.
- **Side effect:** child stroke count varies (can be fewer than 20, even 0 in an unlucky split) — the min-20 rule only guards *deletion* mutation. In practice both parents cover the canvas so counts stay near the parents'.
- `OnePointCrossover` is kept as the baseline (it was the first version) but is **not used** by `EvolutionRunner`.

## A8. Mutation: a menu of 7 parametric + 3 structural operators, Gaussian steps
- **Parametric (per stroke, with probability `mutationRate`, then one of 7 chosen uniformly):**

| # | Operator | Rule | Why |
|---|---|---|---|
| 0 | Position | x,y += N(0, (20·s)²), clamp to canvas | local move; σ=20 px |
| 1 | Angle | **re-anchor** to target flow angle at current position + N(0,(15·s)²) | [Code says] otherwise a random angle must be found by a slow undirected walk |
| 2 | Length | += N(0,(15·s)²), clamp 5…200 | |
| 3 | Colour | **re-sample target colour** at stroke position + N(0,(0.05·s)²) per channel | [Code says] keeps mutation anchored to the target instead of a blind random walk |
| 4 | Opacity | += N(0,(0.05·s)²), clamp 0…0.4 | [Code says] low cap so strokes keep mixing |
| 5 | Seed | full re-roll `nextInt()` | no meaningful "nearby" seed, so no Gaussian creep (explicitly documented) — evolves bristle texture |
| 6 | Curvature | += N(0,(0.15·s)²), clamp ±0.9 | stay brush-like, no loops |

(s = `mutationSigmaScale`.)
- **Structural (per individual, probability `structuralMutationRate`, then one of 3):** add a new stroke at a random index; delete a random stroke (if > 20); swap two strokes' paint order.
- **Why Gaussian:** [Theory support] standard for real-valued genes; small steps likely, large steps possible.
- **Why "re-anchor" angle/colour (Lamarckian-style guided mutation):** it uses problem knowledge inside the variation operator — a **heuristic/guided mutation**. Trade-off: it makes the operator *less* random (more exploitation) and means angle/colour mutations can't drift away from what the image says, even if a different colour would blend better under overlap.

## A9. Elitism (1 elite)
- **Why:** guarantees monotone best-fitness inside a stage; never loses the best find. [Theory support]
- **Cost:** reduces diversity slightly; with 1 of 20 it is a very light touch.

## A10. Coarse-to-fine stages with frozen backgrounds
- See theory §5.2. [Code says] "keeps each stage's search space small and constant regardless of how many total strokes have accumulated, at the cost of being unable to revisit an earlier stage's mistakes."
- **Alternative:** evolve all thousands of strokes together (huge search space; evaluation cost grows with stroke count).
- **Schedule:** counts {100,150,200}; min length {80,40,15}; max length {220,120,60}; later: ÷1.4 per stage, floors 4 / 10.
- **Generations per stage = 20** [Code says]: 8 was too few for freshly born strokes to be corrected before being locked in permanently, so fitness regressed stage-over-stage; raised to 20.

## A11. Adaptive mutation on stagnation
- See theory §5.3. [Code says] fixed rates let the population settle once stroke length hits its floor; escalate on stagnation, decay when progress resumes; ceilings were lowered to stop a "regress → read as stagnation → raise rates → add more random strokes → regress more" spiral.
- Thresholds: stagnation if relative improvement < 0.2 % per generation. [Code says] (much smaller than the 1 % used when judged per-stage, since one generation naturally improves less than 20).

## A12. Target-informed initialisation + A/B experiment
- See theory §5.1 and §7 — informed seeding; the experiment is the project's headline result.

## A13. Per-stage frozen background rendered at *full* bristle detail
- The final/flattened image uses `renderToImageFull` so the **displayed** painting has realistic bristle texture, and the next stage's fitness is measured against what the user actually sees as the base.
- **Subtle consequence (be ready for it):** fitness is evaluated with the *proxy* render, but the frozen background is the *full* render, so there is a small proxy-vs-full mismatch at each stage boundary. That is one contributor to the small jump in fitness at the start of each stage.

---

# B. Data-structure choices

| Structure | Where | Why this one |
|---|---|---|
| `ArrayList<BrushStroke>` | `Individual.strokes` | Ordered (paint order matters), O(1) index access (needed by crossover/mutation/swap), O(n) insert/remove is fine for n ≤ ~250 and these ops are rare. `LinkedList` would make random access O(n); a `Set` would lose order. |
| `ArrayList<Individual>` | `Population.individuals` | Needed by `parallelStream()` (an `ArrayList` splits well for parallelism — it's a SIZED, SUBSIZED, random-access spliterator) and `random.nextInt(size)` tournament indexing is O(1). |
| `ArrayList<Bristle>` | `Brush.bristles` | Small fixed collection built once, iterated in order. |
| `double[][] flowAngleDegrees` `[y][x]` | `TargetImageSampler` | Pre-computed 2-D lookup → O(1) per query instead of recomputing Sobel for every stroke. Row-major (`[y][x]`) matches how rows are scanned. |
| `double[][][][] targetLevels` `[level][y][x][channel]` | `PyramidFitness` | Pre-computed once at construction; every evaluation reuses it. |
| `double[][][] weightLevels`, `double[] totalWeightPerLevel` | `PyramidFitness` | Pre-downsampled ROI weights and their sums (so normalisation is O(1) per level). |
| `ThreadLocal<BufferedImage>` | `FastCanvasRenderer` | One scratch image per worker thread; reuse instead of ~1.9 MB (800×600×4 B) allocation per evaluation. |
| `ThreadLocal<double[][][][]>` | `PyramidFitness` | Same for the ~15 MB of candidate pyramid buffers per thread. |
| `enum InitMode`, `enum Phase` | model / runner | Type-safe modes. |
| `int[]` / `double[]` constant tables | `EvolutionRunner.STAGE_*` | Stage schedule as simple lookups with "clamp to last entry" extrapolation. |
| `Double previousGenerationFitness` (boxed, nullable) | `EvolutionRunner` | `null` is the explicit "no previous value yet" signal (reset each stage). A primitive `double` couldn't express "unset". |
| `PrintWriter` + `synchronized log()` | `FitnessLogger` | Simple CSV; synchronisation because two runners share one logger. |
| `Random(SEED=42)` | `EvolutionRunner` | Reproducible *intent*; reproducibility is weakened by parallel streams (see §02-7). |

### Why `double[][][]` for pixel levels? (and its drawback)
Convenient indexing `level[y][x][channel]`. **Drawback you should know:** it allocates one tiny `double[3]` object *per pixel* (≈ 480,000 objects for the full-resolution level) — more memory overhead and worse cache locality than a flat `double[h*w*3]`. A flat array would be a good optimisation. (It is relevant to the out-of-memory history.)

---

# C. Engineering choices (the "performance story")

1. **Proxy rendering for fitness** — 1 curve per stroke instead of 1,600 line segments. [Code says] "per-bristle fidelity doesn't affect the fitness ranking enough to be worth its cost."
2. **Java2D instead of JavaFX Canvas for fitness** — enables parallel evaluation off the FX thread. [Code says]
3. **`parallelStream` for evaluation and child creation.**
4. **Pre-computation** — target pyramid, weight pyramid, flow-angle grid, mean colour are all computed once.
5. **Skipping fine pyramid levels in early stages** (`minLevel`).
6. **Scratch-buffer reuse (`ThreadLocal`)** — [Code says] unbounded per-call allocation "is what drove a multi-hour run into a native out-of-memory crash (extreme GC churn, not a logic bug)". The crash log `hs_err_pid37204.log` is the evidence.
7. **Stepping via `Platform.runLater`** — responsive UI.

---

# D. Known limitations & improvements (say these before they're asked)

| # | Limitation | Possible improvement |
|---|---|---|
| 1 | **Greedy stage freezing**: earlier stages can never be corrected | Allow a final "global polish" stage re-optimising all strokes; or keep stroke lists and re-evolve |
| 2 | **Proxy ≠ full render geometry**: the proxy centres the curve on (x,y) spanning ±length/2; the full render starts at (x,y) and runs forward ~0.68–1.13× length; so the fitted picture and the displayed picture differ slightly | Make both use identical geometry |
| 3 | **Non-determinism** despite fixed seed (parallel RNG sharing) | Per-thread seeded RNGs (e.g. `SplittableRandom`/`ThreadLocalRandom` with derived seeds) |
| 4 | Add-stroke mutation uses a hard-coded length range **20–120** regardless of stage, so in late stages (max length ≈ 10) new strokes are far bigger than their neighbours; and stroke count can drift above the stage's count | Use the stage's current min/max length |
| 5 | Population is evaluated **twice** per generation (start and end) — the start evaluation is redundant after the first generation | Skip evaluating already-evaluated individuals |
| 6 | Pyramid built by re-box-filtering the full image 4× (≈ 1.9 M reads) and `double[][][]` layout | Cascade (each level from the previous) + flat arrays |
| 7 | Not a true Gaussian pyramid (box filter, no Gaussian blur) | Use Gaussian blur before decimation |
| 8 | Fitness is MSE in RGB; not perceptually uniform | Lab colour space or SSIM |
| 9 | Plateau after ~1,000 generations (≈ 0.065) | Larger stroke variety, restart/diversification, allow transparency tuning, non-greedy stages |
| 10 | Single run per mode, no statistical test | Many seeds, report mean ± std, Wilcoxon test |
| 11 | Hard-coded image path `C:/Users/matlo/Downloads/imaget.jpg`; magic-number constants | File chooser / config file |
| 12 | `OnePointCrossover` (if it were used) would not copy strokes when parents are tiny (`crossoverSize < 2` returns *shared* stroke references, which mutation would then mutate in place) | Always `copy()` |
| 13 | `PERFECT_FITNESS_EPSILON` (1e-9) is effectively unreachable, so the run is open-ended | Add a budget or a "good enough" threshold |
| 14 | `FitnessLogger` Javadoc says "appends" but opens with `append=false` (truncates) | Fix comment or flag |
| 15 | Some comments are stale (e.g. the `GENERATIONS_PER_STAGE` comment says strokes are "born fully random"; the default is now target-informed) | Update comments |
| 16 | The "random" baseline still gets target information through `mutateAngle`/`mutateColor` | Add a flag to disable anchored mutation for a purer baseline |

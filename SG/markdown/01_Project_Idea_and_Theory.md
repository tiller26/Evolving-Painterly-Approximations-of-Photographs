# 01 — The Project Idea and the Theory Behind It

## 1. The one-sentence idea

**Use an evolutionary optimiser to discover a set of brush strokes which, when painted in order onto a canvas, reproduce a target photograph in a painterly style.**

Nobody tells the computer *where* to put each stroke. It starts with random/informed guesses and improves them by simulated natural selection.

---

## 2. Why is this an *optimisation* problem?

An optimisation problem has three ingredients. Here they are:

| Ingredient | In this project |
|---|---|
| **Decision variables** (what we can change) | A list of strokes. Each stroke: x, y, angle, length, curvature, colour (R,G,B), opacity, texture seed |
| **Objective function** (what we score) | Pixel error between the painted canvas and the target image — **minimise** it (so *lower fitness = better*) |
| **Constraints** | Strokes inside the canvas; length 5–200; opacity 0–0.4; curvature ±0.9; at least 20 strokes |

Formally, for an individual (a list of strokes) `s`, render it to an image `R(s)` and compute

```
f(s) = Σ_levels  [ Σ_pixels  w(p) · ( 0.299·ΔR² + 0.587·ΔG² + 0.114·ΔB² ) ]  /  Σ_pixels w(p)   (+ optional painterly penalty)
```

and we want `argmin f(s)`.

### Why can't we just solve it with calculus / gradient descent?
- The mapping from strokes to pixels involves **painter's-algorithm overdraw** (order matters), **alpha blending**, **anti-aliasing**, and **clamping** — it is piece-wise and non-differentiable with respect to things like stroke *order* or stroke *count*.
- The genome is **variable length** (strokes can be added/removed): the dimension of the search space itself changes.
- The landscape is **rugged and multimodal**: moving one stroke slightly can leave the error unchanged in some places and change it sharply in others; many different stroke sets give similar images.

This is exactly the kind of **black-box, mixed discrete/continuous, non-differentiable** problem that **metaheuristics** (population-based, derivative-free searchers such as genetic algorithms) are designed for. That is the module-level justification for the whole project.

---

## 3. Genetic Algorithm theory (the engine)

A GA (Holland, 1975; popularised by Goldberg, 1989) keeps a **population** of candidate solutions and repeats:

```
initialise population
repeat:
    evaluate fitness of each individual
    select parents (fitter → more likely)
    recombine parents (crossover) → children
    perturb children (mutation)
    form next generation (often keeping the best: elitism)
until stopping criterion
```

### 3.1 Vocabulary mapped to this code

| GA term | Meaning | Class in this project |
|---|---|---|
| **Gene** | One parameter | `x, y, angle, length, curvature, color, opacity, seed` inside `BrushStroke` |
| **Chromosome / genome / genotype** | The full encoded solution | `Individual` = `List<BrushStroke>` |
| **Phenotype** | What the genome *looks like* when expressed | The painted image from `BrushRenderer` / `FastCanvasRenderer` |
| **Population** | Set of solutions evolved together | `Population` (20 individuals) |
| **Fitness** | Quality score | `PyramidFitness.calculateFitness` (lower = better) |
| **Selection** | Choose parents | `TournamentSelection` |
| **Crossover** | Combine two parents | `SpatialCrossover` (also `OnePointCrossover`, unused) |
| **Mutation** | Random perturbation | `RandomMutation` |
| **Elitism** | Carry the best over unchanged | `EvolutionEngine.evolveOneGeneration` (1 elite) |
| **Generation** | One iteration of the loop | `evolveOneGeneration()` |

### 3.2 Exploration vs exploitation
The central tension of every metaheuristic.
- **Exploration** = trying new, different regions (big mutations, random strokes, high mutation rate).
- **Exploitation** = refining what is already good (small mutations, selection pressure, elitism).

Everything in this project is a dial on that tension:

| Mechanism | Pushes toward |
|---|---|
| Tournament size 3 | Exploitation (moderate) |
| Elitism (1 of 20) | Exploitation (never lose the best) |
| Gaussian mutation with σ decay (`MIN_MUTATION_SIGMA_SCALE`) | Exploitation (finer steps over time) |
| Stagnation → raise rate/σ (`adaptMutationRates`) | Exploration (escape) |
| Structural mutation (add/delete/swap) | Exploration |
| Spatial crossover | Exploitation of good *regions* |

### 3.3 Premature convergence & stagnation
If the whole population becomes similar and stops improving, the GA is **stuck in a local optimum**. Remedies in this project: adaptive mutation (§5.3), structural mutation, population re-created each stage.

### 3.4 Selection pressure
How strongly selection favours the best. For **tournament selection with size k** over a population of N (sampling *with replacement*, as in the code):

- P(a specific individual of rank r wins) rises with fitter rank.
- P(the *best* individual wins a tournament) = 1 − ((N−1)/N)^k = 1 − (19/20)³ ≈ **14.3 %** (vs 5 % under uniform random choice).
- P(the *worst* individual wins) = (1/N)^k = (1/20)³ ≈ **0.0125 %**.

So k=3 gives a gentle-to-moderate bias: good individuals are favoured, but weak ones are not completely excluded, which preserves diversity. Larger k → greedier. k=1 → no selection at all.

### 3.4b Why tournament selection rather than roulette-wheel?
- It only needs **comparisons** (is A better than B?), not absolute fitness values. Our fitness is an *error* (lower = better) whose scale **changes between stages** (see §5.2). Roulette selection would need us to invert/scale errors into probabilities every generation; tournament doesn't.
- It is O(k) per selection, simple, parallel-friendly, and has a **single, interpretable pressure parameter** (k).
- It is insensitive to fitness scaling and to outliers (a single huge-error individual doesn't distort probabilities).

### 3.5 Crossover theory — the building-block hypothesis
Crossover is justified by the **building-block hypothesis**: good solutions are assembled from small, high-quality partial solutions ("schemata") that crossover can combine. For crossover to help, **the genome layout must make meaningful pieces contiguous/separable**.

Here is the crux of the project's crossover design:
- In a stroke list, **index has no spatial meaning** (stroke #7 could be anywhere). One-point crossover (`OnePointCrossover`) splices "first k strokes of A" + "rest of B": these are *unrelated marks in unrelated places*, so it mostly **disrupts** good partial solutions instead of combining them.
- But **fitness is spatially decomposable**: the error in the top-left corner depends (almost) only on strokes in the top-left. So a meaningful building block is *"all strokes in a region of the canvas"*.
- `SpatialCrossover` therefore draws a random line across the canvas and takes parent 1's strokes on one side, parent 2's on the other. That recombines **regions**, which are genuine building blocks. This is the reasoning in the class's own Javadoc.

### 3.6 Mutation theory
- **Gaussian ("normal") mutation** is the standard for real-valued genes (as in Evolution Strategies, Rechenberg/Schwefel): `x' = x + N(0, σ²)`. Small changes are likely, large changes are possible but rare → a good balance between local refinement and occasional jumps.
- σ (step size) matters hugely: too small → stuck; too large → random search. Hence `mutationSigmaScale`, which multiplies every σ and is **adapted**.
- **Rechenberg's 1/5 success rule** is the classic idea behind adaptive step size ("if more than 1/5 of mutations succeed, increase σ; if fewer, decrease"). `adaptMutationRates` is a simplified cousin: it adapts based on *progress* (relative improvement per generation) rather than a success ratio.

### 3.7 Elitism
Copy the best individual unchanged into the next generation. Guarantees the **best-so-far fitness never gets worse** within a stage (monotone non-increasing) — which is why the convergence curves in the CSV look like staircases going down inside each stage.

### 3.8 Variable-length genomes
Real GAs often use fixed-length vectors. Here the individual's stroke list **grows and shrinks** (add/delete) and **re-orders** (swap). This lets evolution search over *how many* strokes and *in what paint order* — structural properties that parametric mutation cannot reach.

---

## 4. Image-processing and graphics theory the code uses

### 4.1 The painter's algorithm and alpha compositing
Strokes are drawn in list order; later strokes paint over earlier ones. With opacity α, the standard "source-over" blend is
`C_out = α·C_stroke + (1−α)·C_below`.
Strokes here have **low opacity (0.05–0.25 at birth, ≤ 0.4 by mutation)** so colours *accumulate* like glazes instead of one stroke erasing everything below. That keeps the error surface smooth (each stroke makes a small change), which helps hill-climbing/GA.

### 4.2 Sobel operator and edge-following strokes
The Sobel operator estimates the image **gradient** (direction of fastest brightness change) using two 3×3 kernels:

```
Gx = [-1 0 +1]      Gy = [-1 -2 -1]
     [-2 0 +2]           [ 0  0  0]
     [-1 0 +1]           [+1 +2 +1]
```
The gradient points **across** an edge (from dark to bright). A human painter's stroke runs **along** the edge/contour. So the edge direction = gradient angle + 90° (`computeFlowAngles`). Painting along contours gives crisp edges with fewer strokes. This idea comes from **Hertzmann (1998), "Painterly Rendering with Curved Brush Strokes of Multiple Sizes"**, which uses exactly: strokes perpendicular to the gradient, curved strokes, and layers of brushes from large to small. (Cite from your module notes; this is the standard reference for the technique.)

### 4.3 Luma weighting (ITU-R BT.601)
The eye is most sensitive to green, then red, then blue. Perceived brightness ≈ `0.299R + 0.587G + 0.114B`. The code uses these weights **twice**: (a) to convert the target to greyscale before Sobel (`TargetImageSampler.computeLuma`), (b) to weight the colour channels in the error (`PyramidFitness`).

### 4.4 Gaussian / image pyramid and multi-resolution error
An image pyramid stores the same picture at progressively lower resolution (here ÷1, ÷2, ÷4, ÷8: 800×600 → 400×300 → 200×150 → 100×75). Why measure error at *all* levels?

- At **full resolution**, two images that are "the same blob shifted by 5 px" look *completely different* pixel-by-pixel, so the error gives a weak "you're getting warmer" signal for large-scale layout.
- At **coarse levels** the shifted blob still overlaps, so the error drops smoothly as the layout improves.
- Summing across levels gives the optimiser a **smoother fitness landscape** (a coarse "where is the sky/tree/face" signal) *and* a fine-detail signal. This is a form of **fitness landscape smoothing**.

(The code uses a box filter — averaging the source pixels in each block — which is the simplest downsampling filter; true Gaussian pyramids blur with a Gaussian kernel first. The comment says "Gaussian-pyramid-style" — be ready to say "box-filtered pyramid".)

### 4.5 Mean squared error (MSE)
`MSE = (1/n) Σ (target − candidate)²`. Squaring penalises large errors more than small ones and is smooth/differentiable. It is not perceptually perfect (SSIM or perceptual metrics are better) but is cheap and standard. The code normalises by total weight so each level is a **weighted MSE** between 0 and 1.

### 4.6 Quadratic Bézier curve
A stroke is drawn as a quadratic Bézier from start P0 to end P2 with control point P1: `B(t) = (1−t)²P0 + 2t(1−t)P1 + t²P2`. The curve's maximum deviation from the straight chord is at t = 0.5 and equals **half** the control-point offset. The gene `curvature` is that offset as a fraction of stroke length. One curvature number gives a smooth, brush-like bow.

---

## 5. The three big *strategy* ideas

### 5.1 Target-informed initialisation (seeding)
A pure GA starts from random individuals. Here a new stroke can be **born using information from the target**:
- **Angle** = local edge-flow direction (+ Gaussian noise σ=10°),
- **Colour** = target colour at the stroke's position (+ noise σ=0.05 per channel).

This is **heuristic / informed seeding**: inject domain knowledge so the search starts in a good region instead of wasting early generations. The code lets you switch it off (`InitMode.RANDOM`) so that you can run a **controlled experiment**. Result in your logs: after ~1000 generations the informed run sits at ≈ 0.065 fitness while the random-init run sits at ≈ 0.155 — more than 2× lower error.

> **Nuance to mention:** `mutateAngle` and `mutateColor` *always* re-anchor to the target, in both modes. So the "random" run also gets target information via mutation; the experiment isolates the effect of *birth* (initial population + the add-stroke operator), not of "any target information at all".

### 5.2 Coarse-to-fine layered stages (progressive refinement)
Instead of evolving thousands of strokes at once (a huge search space), the run is split into **stages**:

1. Stage 0: 100 big strokes (length 80–220). Evolve 20 generations.
2. **Freeze** the best individual into a background image.
3. Stage 1: 150 medium strokes (40–120) painted *on top of* that background. Evolve 20 generations. Freeze.
4. Stage 2: 200 smaller strokes (15–60). Freeze.
5. Stage 3, 4, 5, …: keep 200 strokes, but the length range shrinks by ÷1.4 each stage down to floors of 4 (min) and 10 (max). Never stops (until perfect match, which is practically unreachable).

**Why?**
- **Divide and conquer / cooperative layering:** each stage solves a *small, constant-size* sub-problem (≤ 200 strokes) regardless of how many strokes are already on the canvas.
- Matches how humans paint: block in large shapes, then add detail.
- It matches Hertzmann's multi-size brush layers.
- **Cost:** a frozen stage can never be revisited (greedy) — mistakes are permanent (the code's Javadoc says so).
- **Pyramid level schedule:** `STAGE_MIN_PYRAMID_LEVEL = {2,1,0}`: stage 0 only compares coarse levels (÷4, ÷8), stage 1 adds ÷2, stage ≥2 compares all four. Early strokes are huge, so fine-pixel error is both the **most expensive** part of evaluation and the **weakest signal** — skipping it is a true speed-up.
- **Fitness scale changes per stage:** because each level contributes a value in [0,1] and they are *summed*, stage 0 (2 levels) ≤ 2, stage 1 (3 levels) ≤ 3, stage ≥2 (4 levels) ≤ 4. That is why the log shows fitness jumping up at stage boundaries (0.143 at end of stage 0 → 0.205 at start of stage 1). The runner even prints "not comparable to previous stage". This is also why **tournament selection (comparison-based)** is a good fit.

### 5.3 Adaptive parameter control
Fixed mutation parameters work early but, once stroke sizes hit their floors, every stage searches an identical range and the population settles. `adaptMutationRates` runs **every generation**:

```
relativeImprovement = (prev − current) / prev
if relativeImprovement < 0.002  (stagnating):  rate ×1.4, structuralRate ×1.4, σscale ×1.4   (capped)
else:                                            rate ×0.85, structuralRate ×0.85 (floored at base), σscale ×0.85 (floored at 0.15)
```
- Stagnating → **escalate** variation (explore).
- Progressing → **decay** back (exploit). σ is allowed to fall *below* baseline (down to 0.15) for ever-finer creep.
- Ceilings (0.3 / 0.25 / 1.4) were **lowered** because high ceilings let "add random stroke" flood the population with uncorrected strokes — a self-reinforcing spiral (documented in the code comment).
- This is a form of **parameter control** (Eiben, Hinterding & Michalewicz taxonomy: *adaptive* control — parameters change based on feedback from the search).

---

## 6. Software-engineering ideas the code uses

| Idea | Where | Why |
|---|---|---|
| **Strategy pattern** | `SelectionStrategy`, `CrossoverStrategy`, `MutationStrategy`, `FitnessFunction` interfaces | Swap operators without touching the engine (e.g. `OnePointCrossover` ↔ `SpatialCrossover`; `PixelFitness` ↔ `PyramidFitness`). Great for experiments. |
| **Factory** | `StrokeFactory.createRandomStroke` | One place to create strokes so initial population and the "add stroke" mutation behave identically |
| **Separation of concerns** | `model / image / rendering / fitness / evolution / app / ui / util` packages | Algorithm independent of UI; headless runs possible |
| **Enum for modes** | `InitMode`, `EvolutionRunner.Phase` | Type-safe options |
| **Incremental controller** | `EvolutionRunner.step()` | One generation per call so the UI stays responsive |
| **Data parallelism** | `parallelStream` in `EvolutionEngine` | Each individual is independent (embarrassingly parallel) |
| **Thread-confined scratch buffers** | `ThreadLocal` in `FastCanvasRenderer`, `PyramidFitness` | Reuse big arrays without locks; fixed a native out-of-memory crash |
| **Immutability where possible** | `final` fields in `TargetImageSampler`, `SpatialCrossover`, `FitnessLogger` | Thread-safety of read-only shared state |

---

## 7. What the project's research question is (frame it this way)

> **"Does injecting image-derived knowledge (edge orientation and colour) into stroke creation speed up and improve the evolutionary approximation of a photograph, compared with uninformed random initialisation?"**

Evidence: `fitness_log_init_comparison.csv` (≈ 29,865 generations of both runs, logged in lock-step):

| Generation | Biased (informed) | Random |
|---|---|---|
| 1 | 0.1477 | 0.1583 |
| 100 | 0.2039 | 0.2785 |
| 500 | 0.0772 | 0.1713 |
| 1,000 | 0.0654 | 0.1551 |
| 5,000 | 0.0688 | 0.1573 |
| 10,000 | 0.0664 | 0.1529 |
| 20,000 | 0.0677 | 0.1649 |
| **Best ever** | **0.0580** | **0.1468** |

Read it like this:
- The informed run reaches a **plateau around 0.065** by ~gen 1,000; the random run plateaus around **0.155**. Informed is ~2.4× better and gets there far faster.
- Early rows aren't directly comparable across stages (fitness scale changes with the number of pyramid levels — §5.2). Compare the **same generation** between the two runs, not generation 20 vs 100 within one run.
- Diminishing returns: after ~1,000 generations the curve is essentially flat; that is a limitation you should acknowledge (greedy freezing + fixed stroke vocabulary).
- Caveat: the evolutions are non-deterministic (parallel streams share one `Random`), so this is one observed run, not a statistical average over many seeds. Say so, and say that multiple seeds + a significance test would be the next step.

---

## 8. Reading list to cite (verify against your module notes)
- J. Holland, *Adaptation in Natural and Artificial Systems* (1975) — origin of GAs.
- D. Goldberg, *Genetic Algorithms in Search, Optimization and Machine Learning* (1989) — building-block hypothesis, selection.
- A. Eiben & J. Smith, *Introduction to Evolutionary Computing* — general reference, parameter control.
- Goldberg & Deb (1991), "A comparative analysis of selection schemes used in genetic algorithms" — tournament selection.
- Rechenberg (1973) / Schwefel — Evolution Strategies and the 1/5 success rule.
- A. Hertzmann (1998), "Painterly Rendering with Curved Brush Strokes of Multiple Sizes", SIGGRAPH — coarse-to-fine layers, gradient-perpendicular strokes, curved strokes.
- Roger Alsing's "Evolution of Mona Lisa" (2008) — well-known popular precedent of evolving an image with a hill-climber/GA over translucent polygons.

*(These are cited from general knowledge to point you in the right direction — confirm exact details in the originals before putting them on a slide.)*

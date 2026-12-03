# 00 — START HERE: Systematic Learning Roadmap

**Project:** Evolutionary Art — a Genetic Algorithm (GA) that "paints" a target photo using brush strokes.
**Stack:** Java 21, JavaFX 21 (UI + image I/O), Java2D (fast headless rendering), Maven.
**Size:** 27 source files, ~4,000 lines, 7 packages.

This pack is organised so that you can learn the project **bottom-up** (small pieces first, then the pieces that use them) and then rehearse presenting it.

---

## How the pack is organised

| File | What it gives you |
|---|---|
| `00_Learning_Roadmap` | This file: the order to study in, with time estimates and self-tests |
| `01_Project_Idea_and_Theory` | The *why*: the optimisation problem, GA theory, and every theory idea the code relies on |
| `02_Architecture_and_Data_Flow` | The big picture: packages, class diagram, what happens in one generation, threading |
| `03_Algorithm_and_Data_Structure_Choices` | Every design choice, the alternatives, and the justification — your "why did you do it that way?" answers |
| `10`–`19` walkthroughs | **Line-by-line** explanation of every source file (real code, with real line numbers) |
| `90_Q_and_A_Bank` | Likely examiner questions with model answers, including honest weaknesses |
| `91_Glossary_Formulas_Parameters` | One-page reference: all formulas, all constants, all jargon |

Each topic exists as a **PDF** (in `pdf/`) and as a **Markdown copy** (in `markdown/`). `ALL_COMPLETE_STUDY_GUIDE` contains everything in one file.

> **How to read the walkthroughs.** Each one shows a block of the real source (with its real line numbers), then explains it line by line, then adds "Why this way?" notes. When you present, you can open the source and say "line 54 does X because Y".

---

## The study order (and why)

The order follows the **dependency direction** of the code: you must understand a class before the classes that use it. It is also the order in which the *idea* builds up.

### Phase 0 — Concepts first (≈ 2 hours)
Do not open the code yet.
1. Read `01_Project_Idea_and_Theory` end to end.
2. Read `02_Architecture_and_Data_Flow` — just the diagrams and the "one generation" section.
3. Skim `91_Glossary_Formulas_Parameters`.

**Self-test (say out loud, no notes):**
- What is the *genome*? What is the *phenotype*? What is the *fitness*, and is lower or higher better here?
- Name the 4 GA operators used here and where each lives.
- Why is the run split into *stages*?

### Phase 1 — The data model: what is being evolved (≈ 1.5 hours)
Read `10_Model_Package` (Bristle → Brush → BrushStroke → Individual → Population → InitMode → StrokeFactory).
**Goal:** be able to draw the containment hierarchy `Population ⊃ Individual ⊃ BrushStroke ⊃ Brush ⊃ Bristle` from memory and say which fields are *genes*.

**Self-test:** Which 9 fields make up a BrushStroke? Which of them are mutable and which are shared? Why does `copy()` not copy the Brush?

### Phase 2 — Looking at the target image (≈ 1 hour)
Read `11_Image_TargetImageSampler`.
**Goal:** explain the Sobel operator, why a stroke should run *perpendicular to the gradient*, and what the mean colour is used for.

### Phase 3 — Turning a genome into pixels (≈ 1.5 hours)
Read `12_Rendering_Package` (BrushRenderer, CanvasRenderer, FastCanvasRenderer).
**Goal:** explain the *two* render paths (full bristle detail vs fast proxy), why there are two, and why FastCanvasRenderer uses `ThreadLocal`.

### Phase 4 — Measuring quality (≈ 2 hours)  ← most examinable
Read `13_Fitness_Package` (FitnessFunction, PixelFitness, PyramidFitness).
**Goal:** write the pyramid fitness formula from memory; explain luma weights, ROI weights, the painterly penalty, and why `minLevel` exists.

### Phase 5 — The GA operators (≈ 2 hours)  ← most examinable
Read `14_Evolution_Operators` (the three interfaces, TournamentSelection, SpatialCrossover, OnePointCrossover, RandomMutation).
**Goal:** explain selection pressure with numbers, why spatial crossover beats index crossover here, and all 7 + 3 mutation operators.

### Phase 6 — The GA loop (≈ 1 hour)
Read `15_EvolutionEngine`.
**Goal:** trace `evolveOneGeneration()` line by line; explain elitism and both parallel streams.

### Phase 7 — The controller (≈ 2 hours)  ← most examinable
Read `16_EvolutionRunner`.
**Goal:** explain stages, the coarse-to-fine schedule, frozen backgrounds, adaptive mutation, and why `step()` does one generation at a time.

### Phase 8 — The entry points and UI (≈ 1.5 hours)
Read `17_App_Main_and_HeadlessRunner`, then `18_UI_and_Util`, then `19_Build_pom`.
**Goal:** explain the biased-vs-random live experiment, JavaFX threading (`Platform.runLater`), and the ROI mask.

### Phase 9 — Choices, then rehearsal (≈ 3 hours)
1. Read `03_Algorithm_and_Data_Structure_Choices` — now that you know the code, the justifications will land.
2. Work through `90_Q_and_A_Bank` — cover the answer, say yours, compare.
3. Do the **trace drill** below.

**Total: ≈ 16 hours**, comfortably done in 4 evenings.

---

## Suggested 4-evening schedule

| Evening | Do | Finish by being able to… |
|---|---|---|
| 1 | Phase 0 + Phase 1 + Phase 2 | Explain the problem and the data model without notes |
| 2 | Phase 3 + Phase 4 | Explain how a candidate is drawn and scored |
| 3 | Phase 5 + Phase 6 + Phase 7 | Explain a full generation and a full stage |
| 4 | Phase 8 + Phase 9 | Give the 5-minute pitch and answer 15 questions cold |

---

## The trace drill (do this the night before)

Close everything. On a blank page, trace **one generation** from memory:

1. `EvolutionRunner.step()` → `stepGaGeneration()`
2. `EvolutionEngine.evolveOneGeneration()`
3. `evaluatePopulation()` → `PyramidFitness.calculateFitness()` → `FastCanvasRenderer.renderProxy()` → downsample → pyramid error
4. elitism copy → 19 × (select, select, crossover, mutate) → new population → evaluate again
5. back in the runner: log, `adaptMutationRates`, check perfect match, check stage end → freeze background → `beginStage(next)`

If you can do that with the class and method names, you know the project.

---

## The 60-second pitch (memorise)

> "My project evolves a painting. The genome is a list of brush strokes — position, angle, length, curvature, colour, opacity and a texture seed. A genetic algorithm with tournament selection, spatial crossover, seven kinds of Gaussian parametric mutation plus structural mutation, and elitism, minimises a multi-resolution pyramid error against a target photo. To keep the search tractable it works coarse-to-fine in stages: large strokes first, then the best result is frozen into a background and smaller strokes are evolved on top. I also made the initialisation *target-informed* — strokes are born along the image's edge direction and with the local colour using a Sobel filter — and I ran a live A/B experiment against fully random initialisation: the informed version converges to roughly 0.065 error versus roughly 0.155 for random. Fitness evaluation is parallelised across cores using a Java2D renderer with per-thread scratch buffers."

## The 5-minute structure

1. **Problem** (30 s): approximate an image with a limited vocabulary of strokes — a black-box optimisation problem with a huge, rugged, mixed continuous/structural search space.
2. **Representation** (45 s): variable-length list of strokes; order matters (painter's algorithm).
3. **Fitness** (60 s): pyramid MSE, luma-weighted, ROI-weighted, optional painterly penalty.
4. **Operators** (60 s): tournament k=3, spatial crossover, mutation menu, elitism.
5. **Control strategy** (60 s): coarse-to-fine stages, frozen backgrounds, adaptive mutation on stagnation.
6. **Evidence & engineering** (45 s): biased vs random result; parallelism; the out-of-memory lesson that led to `ThreadLocal` scratch buffers.

---

## A note on honesty in this pack

The "why" behind some choices is written in the code comments (e.g. why `GENERATIONS_PER_STAGE` was raised, why mutation-rate ceilings were lowered). Where a justification comes from a comment, the walkthrough says so. Where I am explaining *theory that supports a choice* (rather than quoting your own stated reason), it is marked **"Theory support"**. In `90_Q_and_A_Bank` and `03_...` there is a section of **known limitations** — examiners respect a candidate who already knows the weak spots of their own work, so learn those too.


---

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


---

# 02 — Architecture and Data Flow

## 1. Package map (7 packages, 27 files)

| Package | Files | Responsibility |
|---|---|---|
| `src.model` | `Bristle`, `Brush`, `BrushStroke`, `Individual`, `Population`, `InitMode`, `StrokeFactory` | The **data being evolved** (genome + population) and how new genes are created |
| `src.image` | `TargetImageSampler` | **Analyses the target photo once**: colour lookup, Sobel edge-flow angles, mean colour |
| `src.rendering` | `BrushRenderer`, `CanvasRenderer`, `FastCanvasRenderer` | Turns a genome into **pixels** (detailed JavaFX path + fast Java2D path) |
| `src.fitness` | `FitnessFunction`, `PixelFitness`, `PyramidFitness` | **Scores** an individual against the target |
| `src.evolution` | `SelectionStrategy`, `CrossoverStrategy`, `MutationStrategy`, `TournamentSelection`, `OnePointCrossover`, `SpatialCrossover`, `RandomMutation`, `EvolutionEngine` | The **GA operators** and the generation loop |
| `src.app` | `Main`, `HeadlessRunner`, `EvolutionRunner` | **Entry points** and the stage-level **controller** |
| `src.ui` | `MainWindow`, `ControlPanel` | JavaFX **user interface** |
| `src.util` | `FitnessLogger` | CSV logging for convergence plots |

## 2. Dependency direction (who uses whom)

```
            Main / HeadlessRunner                    (entry points)
                     |
        +------------+-------------+
        v                          v
   MainWindow/ControlPanel     EvolutionRunner       (controller: stages, adaptation)
   (UI)                              |
                                     v
                              EvolutionEngine          (one-generation GA loop)
                    +----------------+------------------+----------------+
                    v                v                  v                v
           SelectionStrategy  CrossoverStrategy  MutationStrategy  FitnessFunction   <- interfaces
                    |                |                  |                |
           TournamentSelection SpatialCrossover   RandomMutation    PyramidFitness
                                OnePointCrossover        |                |
                                                         |                v
                                                         |         FastCanvasRenderer (Java2D)
                                                         v                |
                                                    StrokeFactory         |
                                                         |                |
                    +--------------------+---------------+----------------+
                    v                                                     v
        model: Population > Individual > BrushStroke > Brush > Bristle   TargetImageSampler
```

Rule of thumb: **arrows point downwards; `model` and `image` depend on nothing else in the project** (except that `model` uses `TargetImageSampler` for seeding). That is why you study `model` first.

## 3. The containment (data-structure) hierarchy

```
Population                      List<Individual>              (20 individuals)
 └─ Individual                  List<BrushStroke> + double fitness
     └─ BrushStroke             x, y, angle, length, curvature, Color, opacity, seed   ← the GENES
         └─ Brush (shared!)     List<Bristle> + bristleLength/Width/Spacing
             └─ Bristle         offsetX, offsetY, length, width, angle
```

* **One `Brush` object is shared by every stroke** (a reference, not a copy). It is *not* evolved — it is the "tool". Only the stroke parameters are evolved.
* `BrushStroke.copy()` is a **shallow-for-Brush, value-for-primitives** copy: JavaFX `Color` is immutable so sharing it is safe.

## 4. What happens in one generation (the most important flow)

```
EvolutionRunner.step()
  └─ stepGaGeneration()
       └─ EvolutionEngine.evolveOneGeneration()
            1. evaluatePopulation()                     ← parallelStream over 20 individuals
                   fitnessFunction.calculateFitness(ind)
                       FastCanvasRenderer.renderProxy(ind)   (draw strokes as thick curves onto a per-thread BufferedImage)
                       for level in minLevel..3: downsample candidate; weighted luma-MSE vs precomputed target level
                       sum levels (+ painterly penalty)
                   ind.setFitness(...)
            2. best = lowest fitness; bestCopy = deep copy
            3. newPopulation = [bestCopy]               ← ELITISM
            4. children = IntStream.range(0, 19).parallel().map(
                      p1 = tournament(3)   p2 = tournament(3)
                      child = spatialCrossover(p1,p2)
                      mutate(child) )
            5. population = newPopulation + children
            6. evaluatePopulation()                     ← score the new generation
  ← runner logs the best fitness (console + CSV)
  ← adaptMutationRates(best)                            ← escalate/decay mutation
  ← if generationInStage == 20: freeze best as background; beginStage(next)
```

## 5. What happens in one *stage*

```
beginStage(stage):
   - make CanvasRenderer (JavaFX, detailed) + FastCanvasRenderer (Java2D, proxy)
       background = mean colour of target, or the frozen background if one exists
   - make PyramidFitness(minLevel for this stage)
   - make Population(20 individuals × strokeCount(stage), lengths in [min,max](stage))
   - make TournamentSelection(3), SpatialCrossover, RandomMutation(current rates)
   - make EvolutionEngine(..., label="biased-stage7", generationOffset=stage*20)
   - previousGenerationFitness = null    (don't compare across the stage boundary)
... 20 generations ...
end of stage: frozenBackground = fullDetailRender(best)   → becomes the next stage's canvas
```

**Key point:** each stage is a *brand-new GA* (new population, new fitness object) whose canvas already contains all earlier stages' work. Only the *mutation rates* carry over between stages (they live in the runner).

## 6. Two renderers on purpose

| | `BrushRenderer` + `CanvasRenderer` | `FastCanvasRenderer` |
|---|---|---|
| Toolkit | JavaFX `Canvas` | Java2D `BufferedImage` |
| Detail | Every bristle (20 bristles × 80 segments = **1,600 line segments per stroke**) | One thick quadratic curve per stroke (**1 primitive per stroke**) |
| Used for | Showing the user; flattening a finished stage into the next background | Fitness evaluation |
| Thread | **JavaFX Application Thread only** (Canvas snapshot) | **Any thread** (parallel) |
| Reused buffers | New canvas each call | One `BufferedImage` per thread (`ThreadLocal`) |

The proxy approximates the whole brush by a single line whose width equals the brush footprint (`bristleWidth + bristleCount × spacing` = 2 + 20×1 = 22 px).

## 7. Threading model — one of the most "examinable" topics

| Thread | Does |
|---|---|
| **JavaFX Application Thread** | UI, `Platform.runLater` loop in `Main`, `EvolutionRunner.step()`, full-detail renders (`Canvas.snapshot` *must* be on this thread) |
| **ForkJoin common pool workers** (+ caller) | `parallelStream()` in `evaluatePopulation()` and the children-building `IntStream.range(...).parallel()` |

Safety arguments you should be able to give:
1. **Evaluation**: each task reads shared *read-only* data (target levels, background `BufferedImage`) and writes only (a) its own `Individual.fitness`, (b) its own thread's scratch buffers (`ThreadLocal`). No locks needed.
2. **Child creation**: each task reads the *old* population (not modified during the stream) and writes only to the *new child* it just created. `java.util.Random` is internally thread-safe (atomic CAS on the seed), so sharing it is *safe* — but it makes runs **non-deterministic** even though `SEED = 42` (the interleaving of calls to the shared RNG varies). That trade-off is explicitly documented in a comment.
3. **The logger** is `synchronized` so lines never interleave.
4. **Why Java2D for fitness?** JavaFX `Canvas`/`snapshot` requires the FX thread, which would serialise all evaluations. Java2D `BufferedImage` has no such restriction.

## 8. Why the controller is "stepped" (cooperative scheduling)

`EvolutionRunner.step()` performs **one generation** and returns. `Main.stepEvolution` then does:

```java
Platform.runLater(() -> stepEvolution(...));   // schedule the next step; return now
```

So the long optimisation is chopped into small tasks on the FX event queue; between tasks JavaFX can repaint and handle clicks. The alternative — a `while` loop on the FX thread — would freeze the window. (`HeadlessRunner` just loops, since there is no window to keep responsive.)

## 9. External resources and files

| Resource | Purpose |
|---|---|
| `file:C:/Users/matlo/Downloads/imaget.jpg` (hard-coded in `Main` and `HeadlessRunner`) | The target photo; resized to 800×600 |
| `fitness_log_init_comparison.csv` | Written by `Main` (columns `mode,generation,fitness`) — the convergence data for the biased/random experiment |
| `fitness_log_<label>.csv` | Written by `HeadlessRunner` |
| `output.png` | Written by `HeadlessRunner` |
| `pom.xml` | Maven build: Java 21, JavaFX controls 21.0.4, `javafx-maven-plugin` with main class `src.app.Main` |
| `hs_err_pid37204.log` | A JVM crash dump — "Out of Memory Error (os_windows.cpp)". This is the native OOM that the comments in `FastCanvasRenderer` and `PyramidFitness` refer to (thread-local buffer reuse was the fix). |


---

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


---

# 10 — Walkthrough: the `model` package

**Purpose of the package:** the *data* the GA manipulates, plus the factory that makes new genes.
**Study order inside the package:** `Bristle → Brush → BrushStroke → Individual → Population → InitMode → StrokeFactory`.

```
Population ⊃ Individual ⊃ BrushStroke ⊃ Brush ⊃ Bristle
```

Only `BrushStroke` fields are **genes** (they are what mutation changes). `Brush`/`Bristle` are the fixed **tool**.

---

# 1. `Bristle.java` (45 lines) — one hair of the brush

```java
// model/Bristle.java  (lines 1-24)
 1 | package src.model;
 2 | 
 3 | public class Bristle {
 4 |     private double offsetX;
 5 |     private double offsetY;
 6 | 
 7 |     private double length;
 8 |     private double width;
 9 | 
10 |     private double angle;
11 | 
12 |     public Bristle(
13 |             double offsetX,
14 |             double offsetY,
15 |             double length,
16 |             double width,
17 |             double angle
18 |     ) {
19 |         this.offsetX = offsetX;
20 |         this.offsetY = offsetY;
21 |         this.length = length;
22 |         this.width = width;
23 |         this.angle = angle;
24 |     }
```
- **L1** `package src.model;` — the class lives in the `model` package (folder `src/model`).
- **L3** `public class Bristle` — a plain data class (a "value object"): it only stores numbers.
- **L4–5** `offsetX`, `offsetY` — where this bristle sits **relative to the brush centre**. `offsetX` is sideways (across the brush width), `offsetY` is a small forward/back jitter so the bristle tips are not in a perfectly straight line.
- **L7–8** `length`, `width` — how long this bristle paints and how thick its line is.
- **L10** `angle` — a small per-bristle direction error in **degrees** so bristles fan out slightly.
- **L12–24** The constructor takes the five numbers and assigns them with `this.x = x` (L19–23). The parameter names equal the field names, so `this.` is needed to tell them apart.
- There are **no setters** anywhere → once created, a bristle never changes. (Fields aren't declared `final`, but no code can modify them.) That makes sharing one `Brush`/`Bristle` set among all strokes **safe**, including across threads.

```java
// model/Bristle.java  (lines 26-45)
26 |     public double getOffsetX() {
27 |         return offsetX;
28 |     }
29 | 
30 |     public double getOffsetY() {
31 |         return offsetY;
32 |     }
33 | 
34 |     public double getLength() {
35 |         return length;
36 |     }
37 | 
38 |     public double getWidth() {
39 |         return width;
40 |     }
41 | 
42 |     public double getAngle() {
43 |         return angle;
44 |     }
45 | }
```
- **L26–44** Five getters, one per field, each just `return field;`. Getters (not public fields) are Java's encapsulation convention.

**Why this class exists:** to model a brush realistically — a real brush is many hairs. The full renderer draws each bristle; the fast renderer ignores bristles and uses the whole footprint.

---

# 2. `Brush.java` (85 lines) — the brush head: a collection of bristles

```java
// model/Brush.java  (lines 1-34)
 1 | package src.model;
 2 | 
 3 | import java.util.ArrayList;
 4 | import java.util.List;
 5 | import java.util.Random;
 6 | 
 7 | public class Brush {
 8 | 
 9 |     private List<Bristle> bristles;
10 | 
11 |     private double bristleLength;
12 |     private double bristleWidth;
13 |     private double bristleSpacing;
14 | 
15 |     private Random random;
16 | 
17 |     public Brush(
18 |             int bristleCount,
19 |             double bristleLength,
20 |             double bristleWidth,
21 |             double bristleSpacing,
22 |             Random random
23 |     ) {
24 | 
25 |         this.bristleLength = bristleLength;
26 |         this.bristleWidth = bristleWidth;
27 |         this.bristleSpacing = bristleSpacing;
28 | 
29 |         this.bristles = new ArrayList<>();
30 | 
31 |         this.random = random;
32 | 
33 |         createBristles(bristleCount);
34 |     }
```
- **L3–5** Imports: `ArrayList`/`List` for the bristle collection, `Random` for random variation.
- **L9** `List<Bristle> bristles` — declared as the **interface** type `List` (good practice: code against the interface, not `ArrayList`).
- **L11–13** The brush's nominal parameters: `bristleLength`, `bristleWidth`, `bristleSpacing`. They are kept (not just used in construction) because the **fast renderer** needs `bristleWidth` and `bristleSpacing` to compute the footprint width.
- **L15** `Random random` — passed in (**dependency injection**) so the caller controls the seed. `EvolutionRunner` passes its seeded RNG → the brush is identical on every run.
- **L17–34** Constructor: copies parameters (L25–27), creates an empty `ArrayList` (L29), stores the RNG (L31), then calls `createBristles(bristleCount)` (L33).

```java
// model/Brush.java  (lines 36-68)
36 |     private void createBristles(int bristleCount) {
37 | 
38 |         for (int i = 0; i < bristleCount; i++) {
39 | 
40 |             double offsetX =
41 |                     (i - bristleCount / 2.0)
42 |                     * bristleSpacing;
43 | 
44 |             double offsetY =
45 |                     random.nextGaussian() * 2.0;
46 | 
47 |             double length =
48 |                     bristleLength
49 |                     * (0.75 + random.nextDouble() * 0.5);
50 | 
51 |             double width =
52 |                     bristleWidth
53 |                     * (0.7 + random.nextDouble() * 0.6);
54 | 
55 |             double angle =
56 |                     random.nextGaussian() * 4.0;
57 | 
58 |             Bristle bristle = new Bristle(
59 |                     offsetX,
60 |                     offsetY,
61 |                     length,
62 |                     width,
63 |                     angle
64 |             );
65 | 
66 |             bristles.add(bristle);
67 |         }
68 |     }
```
- **L36** `private` helper — only the constructor uses it.
- **L38** loop `i = 0 … bristleCount−1`: one iteration per bristle.
- **L40–42** `offsetX = (i − bristleCount/2.0) × bristleSpacing`. With 20 bristles and spacing 1: values run −10, −9, …, +9. **`bristleCount / 2.0`** uses `2.0` (a double) to avoid integer division. This **centres** the brush on 0 and lays bristles evenly side by side — the "comb" of the brush.
- **L44–45** `offsetY = nextGaussian() × 2.0`. `nextGaussian()` returns a normal(0,1) number; ×2.0 gives σ = 2 px. Bristle tips are staggered a little forward/back.
- **L47–49** `length = bristleLength × (0.75 + nextDouble() × 0.5)`. `nextDouble()` ∈ [0,1) so the multiplier is in [0.75, 1.25): each bristle is 75 %–125 % of nominal length (for nominal 45: 33.75–56.25).
- **L51–53** `width = bristleWidth × (0.7 + nextDouble()×0.6)` → 70 %–130 % of nominal width.
- **L55–56** `angle = nextGaussian() × 4.0` → bristle direction error with σ = 4°.
- **L58–64** Build the `Bristle` object; **L66** add to the list.

**Why random variation?** Perfectly uniform bristles look like a mechanical comb. Variation gives a natural, textured stroke. **Why Gaussian for offsets/angles and uniform for length/width?** Gaussian = most hairs near the ideal with a few outliers (natural scatter); uniform = a bounded range (so no negative/zero length or width can happen).

```java
// model/Brush.java  (lines 70-85)
70 |     public List<Bristle> getBristles() {
71 |         return bristles;
72 |     }
73 | 
74 |     public double getBristleLength() {
75 |         return bristleLength;
76 |     }
77 | 
78 |     public double getBristleWidth() {
79 |         return bristleWidth;
80 |     }
81 | 
82 |     public double getBristleSpacing() {
83 |         return bristleSpacing;
84 |     }
85 | }
```
- **L70–84** Getters. `getBristles()` returns the *internal* list (not a copy) — fine here because nobody mutates it.

**Where it is used:** `EvolutionRunner` line 225: `new Brush(20, 45, 2, 1, random)` = 20 bristles, nominal length 45, width 2, spacing 1. Footprint for the proxy renderer = 2 + 20×1 = **22 px**.

---

# 3. `BrushStroke.java` (147 lines) — one stroke = the GENE GROUP

```java
// model/BrushStroke.java  (lines 1-37)
 1 | /**
 2 |  * 
 3 |  */
 4 | package src.model;
 5 | import javafx.scene.paint.Color;
 6 | 
 7 | /**
 8 |  * 
 9 |  */
10 | public class BrushStroke {
11 |     private Brush brush;
12 | 
13 |     private double x;
14 |     private double y;
15 | 
16 |     private double angle;
17 |     private double length;
18 | 
19 |     /**
20 |      * How much the stroke bows away from a straight line, as a
21 |      * fraction of its length (0 = straight; the sign picks which
22 |      * side it bows toward). Lets strokes follow curved/flow
23 |      * structure in the target rather than only ever being
24 |      * straight segments.
25 |      */
26 |     private double curvature;
27 | 
28 |     private Color color;
29 |     private double opacity;
30 | 
31 |     /**
32 |      * Seeds the renderer's bristle-jitter RNG so the same
33 |      * genome always paints identically (see BrushRenderer).
34 |      * Mutable so evolution can search over bristle textures too
35 |      * (see RandomMutation's seed mutation).
36 |      */
37 |     private int seed;
```
- **L1–3, L7–9** Empty auto-generated Javadoc stubs (harmless).
- **L5** Imports `javafx.scene.paint.Color` (JavaFX colour: red/green/blue/opacity doubles in 0…1; **immutable**).
- **L11** `Brush brush` — a **reference** to the shared brush (not evolved).
- **L13–14** `x`, `y` — stroke **centre** position on the 800×600 canvas.
- **L16** `angle` — direction in **degrees**.
- **L17** `length` — stroke length in pixels.
- **L19–26** `curvature` — bow as a **fraction of length** (0 = straight, sign = which side). Lets strokes follow curved contours.
- **L28** `Color color`, **L29** `opacity` (0…~0.4).
- **L31–37** `int seed` — seeds the renderer's bristle-jitter RNG, so the **same genome always paints the same picture** (determinism of the genotype→phenotype map), and since it is a gene, evolution can search over bristle textures.

```java
// model/BrushStroke.java  (lines 39-59)
39 |     public BrushStroke(
40 |             Brush brush,
41 |             double x,
42 |             double y,
43 |             double angle,
44 |             double length,
45 |             double curvature,
46 |             Color color,
47 |             double opacity,
48 |             int seed
49 |     ) {
50 |         this.brush = brush;
51 |         this.x = x;
52 |         this.y = y;
53 |         this.angle = angle;
54 |         this.length = length;
55 |         this.curvature = curvature;
56 |         this.color = color;
57 |         this.opacity = opacity;
58 |         this.seed = seed;
59 |     }
```
- **L39–59** Constructor taking all 9 values and storing them. Nine arguments is long, but it is the only constructor so every stroke is fully specified.

```java
// model/BrushStroke.java  (lines 61-147)
 61 |     public Brush getBrush() {
 62 |         return brush;
 63 |     }
 64 | 
 65 |     public double getX() {
 66 |         return x;
 67 |     }
 68 | 
 69 |     public double getY() {
 70 |         return y;
 71 |     }
 72 | 
 73 |     public double getAngle() {
 74 |         return angle;
 75 |     }
 76 | 
 77 |     public double getLength() {
 78 |         return length;
 79 |     }
 80 | 
 81 |     public double getCurvature() {
 82 |         return curvature;
 83 |     }
 84 | 
 85 |     public void setCurvature(double curvature) {
 86 |         this.curvature = curvature;
 87 |     }
 88 | 
 89 |     public Color getColor() {
 90 |         return color;
 91 |     }
 92 | 
 93 |     public double getOpacity() {
 94 |         return opacity;
 95 |     }
 96 | 
 97 |     public int getSeed() {
 98 |         return seed;
 99 |     }
100 | 
101 |     public void setSeed(int seed) {
102 |         this.seed = seed;
103 |     }
104 | 
105 |     // Setters
106 |     
107 |     public void setX(double x) {
108 |         this.x = x;
109 |     }
110 | 
111 |     public void setY(double y) {
112 |         this.y = y;
113 |     }
114 | 
115 |     public void setAngle(double angle) {
116 |         this.angle = angle;
117 |     }
118 | 
119 |     public void setLength(double length) {
120 |         this.length = length;
121 |     }
122 | 
123 |     public void setColor(Color color) {
124 |         this.color = color;
125 |     }
126 | 
127 |     public void setOpacity(double opacity) {
128 |         this.opacity = opacity;
129 |     }
130 |     
131 |     public BrushStroke copy() {
132 | 
133 |         return new BrushStroke(
134 |                 brush,
135 |                 x,
136 |                 y,
137 |                 angle,
138 |                 length,
139 |                 curvature,
140 |                 color,
141 |                 opacity,
142 |                 seed
143 |         );
144 |     }
145 |     
146 |     
147 | }
```
- **L61–103** Getters for all nine fields.
- **L85–87, L101–103** `setCurvature`, `setSeed`.
- **L105–129** Remaining setters (`x, y, angle, length, color, opacity`). **All genes have setters** because mutation edits strokes **in place**. The brush has no setter (not evolved).
- **L131–144 `copy()`** — builds a new `BrushStroke` with the same values. Primitives are copied by value; `brush` and `color` are copied by *reference*. That is safe because `Brush` is never modified and `Color` is immutable. This is a **"deep enough" copy**.

**Why `copy()` matters:** crossover and elitism must copy strokes. Otherwise two individuals would share one stroke object and mutating one would silently change the other (an aliasing bug).

**Gene summary:**

| Gene | Type | Created in | Mutated by | Range |
|---|---|---|---|---|
| x, y | double | `StrokeFactory` (uniform over canvas) | `mutatePosition` σ=20 | 0…800, 0…600 |
| angle | double (deg) | flow angle ±10° or uniform 0–360 | `mutateAngle` (re-anchor) | unbounded (only sin/cos used) |
| length | double | uniform [min,max] of stage | `mutateLength` σ=15 | 5…200 |
| curvature | double | N(0, 0.08) | `mutateCurvature` σ=0.15 | −0.9…0.9 |
| color | Color | target colour ± 0.05 or uniform | `mutateColor` | 0…1 each |
| opacity | double | 0.05 + U×0.20 → [0.05,0.25] | `mutateOpacity` σ=0.05 | 0…0.4 |
| seed | int | `random.nextInt()` | `mutateSeed` (re-roll) | any int |

---

# 4. `Individual.java` (92 lines) — one candidate painting (the CHROMOSOME)

```java
// model/Individual.java  (lines 1-17)
 1 | package src.model;
 2 | 
 3 | import java.util.ArrayList;
 4 | import java.util.Collections;
 5 | import java.util.List;
 6 | import java.util.Random;
 7 | 
 8 | import src.image.TargetImageSampler;
 9 | 
10 | public class Individual {
11 | 
12 |     private List<BrushStroke> strokes;
13 |     private double fitness;
14 | 
15 |     public Individual() {
16 |         strokes = new ArrayList<>();
17 |     }
```
- **L3–6** Imports for list, `Collections.swap`, and `Random` (a parameter type of the seeding constructor).
- **L8** `TargetImageSampler` imported for the seeding constructor.
- **L12** `strokes` — the genome: ordered `List<BrushStroke>`. **Order = paint order.**
- **L13** `fitness` — cached score so that selection can compare individuals without re-rendering. Default `0.0` until evaluated (so never read before `evaluatePopulation`).
- **L15–17** **No-argument constructor** → an empty individual. Used by crossover (to build children) and `copyIndividual`.

```java
// model/Individual.java  (lines 19-54)
19 |     /**
20 |      * Creates an individual with random, target-informed brush
21 |      * strokes whose length falls between minLength and
22 |      * maxLength (coarse-to-fine staging uses this to start with
23 |      * large strokes and shrink them in later stages).
24 |      */
25 |     public Individual(
26 |             Brush brush,
27 |             int strokeCount,
28 |             double canvasWidth,
29 |             double canvasHeight,
30 |             TargetImageSampler targetSampler,
31 |             double minLength,
32 |             double maxLength,
33 |             Random random,
34 |             InitMode initMode
35 |     ) {
36 | 
37 |         strokes = new ArrayList<>();
38 | 
39 |         for (int i = 0; i < strokeCount; i++) {
40 | 
41 |             strokes.add(
42 |                     StrokeFactory.createRandomStroke(
43 |                             brush,
44 |                             canvasWidth,
45 |                             canvasHeight,
46 |                             targetSampler,
47 |                             minLength,
48 |                             maxLength,
49 |                             random,
50 |                             initMode
51 |                     )
52 |             );
53 |         }
54 |     }
```
- **L25–35** Second constructor: builds an individual with **random strokes**. Parameters: the shared `brush`, how many strokes, canvas size, the target sampler, the stage's `[minLength, maxLength]`, the RNG, and the `InitMode`.
- **L37** new empty list.
- **L39–53** Loop `strokeCount` times, each time asking `StrokeFactory.createRandomStroke(...)` for a stroke and adding it. Delegating to the factory keeps the construction logic in one place (also used by the add-stroke mutation).

```java
// model/Individual.java  (lines 56-92)
56 |     public void addStroke(BrushStroke stroke) {
57 |         strokes.add(stroke);
58 |     }
59 | 
60 |     public void insertStroke(int index, BrushStroke stroke) {
61 |         strokes.add(index, stroke);
62 |     }
63 | 
64 |     public void removeStroke(int index) {
65 |         strokes.remove(index);
66 |     }
67 | 
68 |     /**
69 |      * Swaps the paint order of two strokes. Strokes overdraw
70 |      * each other, so paint order is a real, evolvable part of
71 |      * the genome rather than something frozen at initialization.
72 |      */
73 |     public void swapStrokes(int indexA, int indexB) {
74 |         Collections.swap(strokes, indexA, indexB);
75 |     }
76 | 
77 |     public List<BrushStroke> getStrokes() {
78 |         return strokes;
79 |     }
80 | 
81 |     public int getStrokeCount() {
82 |         return strokes.size();
83 |     }
84 | 
85 |     public double getFitness() {
86 |         return fitness;
87 |     }
88 | 
89 |     public void setFitness(double fitness) {
90 |         this.fitness = fitness;
91 |     }
92 | }
```
- **L56–58 `addStroke`** — append (used by crossover/copy).
- **L60–62 `insertStroke(index, stroke)`** — `List.add(index, …)` shifts later elements right; used by the add-stroke mutation to insert at a random position in the paint order.
- **L64–66 `removeStroke(index)`** — `List.remove(int)`; the delete mutation.
- **L68–75 `swapStrokes`** — `Collections.swap` exchanges two positions. The Javadoc explains the reason: *paint order is a real, evolvable part of the genome*.
- **L77–83** `getStrokes()`, `getStrokeCount()`.
- **L85–91** `getFitness()` / `setFitness()`.

**Data-structure choice:** `ArrayList` — random access O(1) for crossover/mutation index operations; insert/remove O(n) but n ≤ ~250 and rare.

---

# 5. `Population.java` (63 lines) — the set of candidates

```java
// model/Population.java  (lines 1-51)
 1 | package src.model;
 2 | 
 3 | import java.util.ArrayList;
 4 | import java.util.List;
 5 | import java.util.Random;
 6 | 
 7 | import src.image.TargetImageSampler;
 8 | 
 9 | public class Population {
10 | 
11 |     private List<Individual> individuals;
12 | 
13 |     public Population() {
14 |         individuals = new ArrayList<>();
15 |     }
16 | 
17 |     /**
18 |      * Creates a random initial population.
19 |      */
20 |     public Population(
21 |             int populationSize,
22 |             Brush brush,
23 |             int strokesPerIndividual,
24 |             double canvasWidth,
25 |             double canvasHeight,
26 |             TargetImageSampler targetSampler,
27 |             double minStrokeLength,
28 |             double maxStrokeLength,
29 |             Random random,
30 |             InitMode initMode
31 |     ) {
32 | 
33 |         individuals = new ArrayList<>();
34 | 
35 |         for (int i = 0; i < populationSize; i++) {
36 | 
37 |             Individual individual = new Individual(
38 |                     brush,
39 |                     strokesPerIndividual,
40 |                     canvasWidth,
41 |                     canvasHeight,
42 |                     targetSampler,
43 |                     minStrokeLength,
44 |                     maxStrokeLength,
45 |                     random,
46 |                     initMode
47 |             );
48 | 
49 |             individuals.add(individual);
50 |         }
51 |     }
```
- **L11** `List<Individual> individuals`.
- **L13–15** Empty constructor: the engine builds the *next* generation into an empty `Population`.
- **L20–51** Constructor that creates `populationSize` random individuals. For each (L35–50) it calls the `Individual` seeding constructor with the same parameters and adds the result.
- All individuals share **one `Brush`**, **one `TargetImageSampler`** and **one `Random`**.

```java
// model/Population.java  (lines 53-64)
53 |     public void addIndividual(Individual individual) {
54 |         individuals.add(individual);
55 |     }
56 | 
57 |     public List<Individual> getIndividuals() {
58 |         return individuals;
59 |     }
60 | 
61 |     public int getSize() {
62 |         return individuals.size();
63 |     }
64 | }
```
- **L53–55** `addIndividual`; **L57–59** `getIndividuals` (returns the live list — the engine's `parallelStream()` runs over it); **L61–63** `getSize()`.

**Why a separate `Population` class** rather than a bare `List<Individual>`? It gives the GA concept a name and a place to add population-level behaviour (e.g. size), and matches the interface `SelectionStrategy.select(Population)`.

---

# 6. `InitMode.java` (26 lines) — the experiment switch

```java
// model/InitMode.java  (lines 1-26)
 1 | package src.model;
 2 | 
 3 | /**
 4 |  * Selects how a brand-new stroke's angle and colour are chosen at
 5 |  * birth (StrokeFactory.createRandomStroke), used both for the
 6 |  * initial population and for structural mutation's "add a
 7 |  * stroke" op (RandomMutation), so an entire run stays consistent
 8 |  * about which strategy it's testing.
 9 |  */
10 | public enum InitMode {
11 | 
12 |     /**
13 |      * Angle biased toward the target's local edge/flow direction
14 |      * and colour biased toward the target's pixel colour at that
15 |      * position, each with a small Gaussian perturbation. The
16 |      * default: an informed/seeded initialization.
17 |      */
18 |     TARGET_INFORMED,
19 | 
20 |     /**
21 |      * Angle and colour drawn uniformly at random, independent of
22 |      * the target image. Baseline for comparing against
23 |      * TARGET_INFORMED.
24 |      */
25 |     RANDOM
26 | }
```
- **L10** `public enum InitMode` — a type with exactly two legal values.
- **L18** `TARGET_INFORMED` — angle and colour are biased toward the target (the default; "informed/seeded initialisation").
- **L25** `RANDOM` — angle uniformly random, colour uniformly random: the **baseline** for the comparison.
- **L1–9 Javadoc:** the mode is used both for the initial population *and* for the add-stroke mutation, "so an entire run stays consistent about which strategy it's testing" — i.e. a fair experiment.

**Why an enum instead of a boolean?** Readable at call sites (`InitMode.RANDOM`), extendable to more modes, and type-safe.

---

# 7. `StrokeFactory.java` (120 lines) — where new genes are born

```java
// model/StrokeFactory.java  (lines 1-36)
 1 | package src.model;
 2 | 
 3 | import java.util.Random;
 4 | 
 5 | import javafx.scene.paint.Color;
 6 | 
 7 | import src.image.TargetImageSampler;
 8 | 
 9 | /**
10 |  * Creates low-alpha strokes, either target-informed or fully
11 |  * random depending on InitMode. Shared by Individual's random
12 |  * initialization and RandomMutation's add-stroke structural
13 |  * mutation so both paths stay consistent.
14 |  */
15 | public class StrokeFactory {
16 | 
17 |     /**
18 |      * Curvature is a fraction of stroke length (see
19 |      * BrushStroke.curvature); strokes start close to straight so
20 |      * mutation has to earn any curve rather than starting chaotic.
21 |      */
22 |     private static final double INITIAL_CURVATURE_SIGMA = 0.08;
23 | 
24 |     private StrokeFactory() {
25 |     }
26 | 
27 |     public static BrushStroke createRandomStroke(
28 |             Brush brush,
29 |             double canvasWidth,
30 |             double canvasHeight,
31 |             TargetImageSampler targetSampler,
32 |             double minLength,
33 |             double maxLength,
34 |             Random random,
35 |             InitMode initMode
36 |     ) {
```
- **L15** `public class StrokeFactory` — a **utility class**: only static methods.
- **L22** `INITIAL_CURVATURE_SIGMA = 0.08` — `static final` constant. Comment (L17–21): strokes start nearly straight "so mutation has to earn any curve rather than starting chaotic."
- **L24–25** `private StrokeFactory() {}` — a **private constructor** prevents anyone from instantiating the utility class.
- **L27–36** `createRandomStroke(...)`: all inputs it needs; returns a `BrushStroke`.

```java
// model/StrokeFactory.java  (lines 38-45)
38 |         double x =
39 |                 random.nextDouble() * canvasWidth;
40 | 
41 |         double y =
42 |                 random.nextDouble() * canvasHeight;
43 | 
44 |         double angle;
45 |         Color color;
```
- **L38–42** Position is **uniform over the whole canvas**: `nextDouble()` ∈ [0,1) × width/height.
- **L44–45** Declare `angle` and `color`; they are assigned in either branch below.

```java
// model/StrokeFactory.java  (lines 47-73)
47 |         if (initMode == InitMode.TARGET_INFORMED) {
48 | 
49 |             /*
50 |              * Initialize along the target's local edge/flow
51 |              * direction instead of a uniformly random angle, with a
52 |              * small perturbation so mutation still has somewhere to
53 |              * explore from.
54 |              */
55 |             angle =
56 |                     targetSampler.sampleFlowAngleDegrees(x, y)
57 |                     + random.nextGaussian() * 10.0;
58 | 
59 |             /*
60 |              * Initialize from the target's colour at this position
61 |              * rather than a uniformly random colour.
62 |              */
63 |             Color targetColor =
64 |                     targetSampler.sampleColor(x, y);
65 | 
66 |             color = Color.color(
67 |                     clamp(targetColor.getRed()
68 |                             + random.nextGaussian() * 0.05),
69 |                     clamp(targetColor.getGreen()
70 |                             + random.nextGaussian() * 0.05),
71 |                     clamp(targetColor.getBlue()
72 |                             + random.nextGaussian() * 0.05)
73 |             );
```
- **L47** Branch: `TARGET_INFORMED`?
- **L55–57** `angle = sampleFlowAngleDegrees(x, y) + nextGaussian() × 10.0` — the target's edge direction at that point, plus Gaussian noise with σ = 10° "so mutation still has somewhere to explore from" (L51–53). Without noise every stroke at a given spot would be identical and diversity would collapse.
- **L63–64** `targetColor = sampleColor(x, y)` — the target's pixel colour at (x, y).
- **L66–73** New colour = target colour + N(0, 0.05²) on each channel, **clamped** into [0,1] by `clamp` (valid colour range; `Color.color` throws on out-of-range).

```java
// model/StrokeFactory.java  (lines 75-120)
 75 |         } else {
 76 | 
 77 |             /*
 78 |              * Baseline for comparison: no information from the
 79 |              * target image at all.
 80 |              */
 81 |             angle = random.nextDouble() * 360.0;
 82 | 
 83 |             color = Color.color(
 84 |                     random.nextDouble(),
 85 |                     random.nextDouble(),
 86 |                     random.nextDouble()
 87 |             );
 88 |         }
 89 | 
 90 |         double length =
 91 |                 minLength
 92 |                 + random.nextDouble() * (maxLength - minLength);
 93 | 
 94 |         double curvature =
 95 |                 random.nextGaussian() * INITIAL_CURVATURE_SIGMA;
 96 | 
 97 |         /*
 98 |          * Low alpha so overlapping strokes mix colour smoothly
 99 |          * instead of one stroke overwriting everything beneath.
100 |          */
101 |         double opacity =
102 |                 0.05 + random.nextDouble() * 0.20;
103 | 
104 |         return new BrushStroke(
105 |                 brush,
106 |                 x,
107 |                 y,
108 |                 angle,
109 |                 length,
110 |                 curvature,
111 |                 color,
112 |                 opacity,
113 |                 random.nextInt()
114 |         );
115 |     }
116 | 
117 |     private static double clamp(double value) {
118 |         return Math.max(0.0, Math.min(1.0, value));
119 |     }
120 | }
```
- **L75–88** `else` (RANDOM mode): angle uniform in [0°,360°); colour = three independent uniform random channels. Uses **no target information**.
- **L90–92** `length = min + U × (max − min)` → uniform over the stage's allowed range.
- **L94–95** `curvature = N(0, 0.08²)` — close to straight.
- **L101–102** `opacity = 0.05 + U × 0.20` → [0.05, 0.25) — low alpha so overlapping strokes blend ("mix colour smoothly instead of one stroke overwriting everything beneath", L97–100).
- **L104–114** Return a new `BrushStroke`; `random.nextInt()` (L113) supplies a random texture seed.
- **L117–119** `clamp(value)` = `max(0, min(1, value))`.

**Key design decision:** the **same factory** creates strokes for the initial population *and* the add-stroke mutation, so "informed vs random" is applied consistently. The `if/else` on the mode is the single point where the experiment's two arms differ.


---

# 11 — Walkthrough: `image/TargetImageSampler.java` (193 lines)

**Role:** analyse the target photo **once** at startup and answer two questions in O(1) afterwards:
1. *What colour is the target at canvas position (x, y)?* — `sampleColor`
2. *Which direction should a stroke point here to follow the image's edge?* — `sampleFlowAngleDegrees`

Plus: the average colour of the whole image (`getMeanColor`) and raw access (`getPixelReader`, `getWidth`, `getHeight`) for the fitness function.

**Theory you need for this file:** greyscale/luma, the Sobel operator, gradient direction vs edge direction, `atan2`. (See `01_Project_Idea_and_Theory` §4.2–4.3.)

---

## 1. Fields and constructor

```java
// image/TargetImageSampler.java  (lines 1-46)
 1 | package src.image;
 2 | 
 3 | import javafx.scene.image.Image;
 4 | import javafx.scene.image.PixelReader;
 5 | import javafx.scene.paint.Color;
 6 | 
 7 | /**
 8 |  * Analyses a target image once at startup so the rest of the
 9 |  * pipeline can look up colour and edge-flow direction at any
10 |  * canvas coordinate instead of guessing them via random search.
11 |  */
12 | public class TargetImageSampler {
13 | 
14 |     private final Image image;
15 |     private final PixelReader reader;
16 | 
17 |     private final int width;
18 |     private final int height;
19 | 
20 |     private final double[][] flowAngleDegrees;
21 |     private final Color meanColor;
22 | 
23 |     public TargetImageSampler(
24 |             Image sourceImage,
25 |             int width,
26 |             int height
27 |     ) {
28 | 
29 |         this.width = width;
30 |         this.height = height;
31 | 
32 |         this.image = new Image(
33 |                 sourceImage.getUrl(),
34 |                 width,
35 |                 height,
36 |                 false,
37 |                 true
38 |         );
39 | 
40 |         this.reader = image.getPixelReader();
41 | 
42 |         double[][] luma = computeLuma();
43 | 
44 |         this.flowAngleDegrees = computeFlowAngles(luma);
45 |         this.meanColor = computeMeanColor();
46 |     }
```
- **L3–5** Imports `Image`, `PixelReader`, `Color` from JavaFX.
- **L7–11** Javadoc: "Analyses a target image once at startup so the rest of the pipeline can look up colour and edge-flow direction at any canvas coordinate instead of guessing them via random search." That is the whole philosophy: **pre-compute, then look up**.
- **L14** `final Image image` — the (re)loaded, correctly sized image. `final` = assigned once in the constructor.
- **L15** `final PixelReader reader` — the object used to read individual pixel colours from `image`.
- **L17–18** `width`, `height` — canvas size in pixels (800 × 600).
- **L20** `double[][] flowAngleDegrees` — a pre-computed 2-D table `[y][x]` holding one angle per pixel.
- **L21** `Color meanColor` — average colour of the picture.
- **L23–27** Constructor parameters: the source image and the desired size.
- **L29–30** Remember the size.
- **L32–38** `new Image(url, width, height, preserveRatio=false, smooth=true)`:
  - `sourceImage.getUrl()` — reload the file from its URL…
  - …at **exactly** `width × height` pixels. `false` = do **not** preserve aspect ratio (stretch to fit); `true` = use smooth (bilinear-style) resampling.
  - Why reload instead of using `sourceImage`? It guarantees the pixel grid is exactly the canvas size, so `reader.getColor(x, y)` for every canvas coordinate is valid.
- **L40** `reader = image.getPixelReader()`.
- **L42** `luma = computeLuma()` — a greyscale (brightness) copy of the image.
- **L44** `flowAngleDegrees = computeFlowAngles(luma)` — run Sobel on the greyscale to get edge directions.
- **L45** `meanColor = computeMeanColor()`.

> Note the order matters: `reader` must be set (L40) before `computeLuma()` uses it (L42).

---

## 2. Public lookup methods

```java
// image/TargetImageSampler.java  (lines 48-95)
48 |     /**
49 |      * Colour of the target image at the given canvas position.
50 |      */
51 |     public Color sampleColor(double x, double y) {
52 | 
53 |         int px = clampX((int) Math.round(x));
54 |         int py = clampY((int) Math.round(y));
55 | 
56 |         return reader.getColor(px, py);
57 |     }
58 | 
59 |     /**
60 |      * Direction (degrees) that a stroke should travel to run
61 |      * along the local edge/flow of the target image, i.e.
62 |      * perpendicular to the brightness gradient at this point.
63 |      */
64 |     public double sampleFlowAngleDegrees(double x, double y) {
65 | 
66 |         int px = clampX((int) Math.round(x));
67 |         int py = clampY((int) Math.round(y));
68 | 
69 |         return flowAngleDegrees[py][px];
70 |     }
71 | 
72 |     public Color getMeanColor() {
73 |         return meanColor;
74 |     }
75 | 
76 |     public PixelReader getPixelReader() {
77 |         return reader;
78 |     }
79 | 
80 |     public int getWidth() {
81 |         return width;
82 |     }
83 | 
84 |     public int getHeight() {
85 |         return height;
86 |     }
87 | 
88 |     private int clampX(int x) {
89 |         return Math.max(0, Math.min(width - 1, x));
90 |     }
91 | 
92 |     private int clampY(int y) {
93 |         return Math.max(0, Math.min(height - 1, y));
94 |     }
95 | 
```
- **L51–57 `sampleColor(x, y)`**
  - Strokes have **double** coordinates (e.g. 123.7), pixels are **ints**. `Math.round` picks the nearest pixel; `(int)` converts.
  - `clampX/clampY` (L88–94) force the index into `[0, width−1]` / `[0, height−1]`, because mutation or noise can place a stroke at x = 800.0 exactly or slightly outside, which would throw `IndexOutOfBounds` otherwise.
  - `reader.getColor(px, py)` returns the JavaFX `Color`.
- **L64–70 `sampleFlowAngleDegrees(x, y)`** — same rounding/clamping, then a table lookup `flowAngleDegrees[py][px]`. Note the **row-major order `[y][x]`**: first index = row = y.
- **L72–86** Simple getters. `getPixelReader()` is how `PyramidFitness` reads the target to build its pyramid.
- **L88–94 `clampX/clampY`** — `Math.max(0, Math.min(limit-1, v))` is the standard **clamp** idiom (also used as "clamp to edge" boundary handling for the filter below).

---

## 3. Luma (greyscale) image

```java
// image/TargetImageSampler.java  (lines 96-113)
 96 |     private double[][] computeLuma() {
 97 | 
 98 |         double[][] luma = new double[height][width];
 99 | 
100 |         for (int y = 0; y < height; y++) {
101 |             for (int x = 0; x < width; x++) {
102 | 
103 |                 Color c = reader.getColor(x, y);
104 | 
105 |                 luma[y][x] =
106 |                         0.299 * c.getRed()
107 |                         + 0.587 * c.getGreen()
108 |                         + 0.114 * c.getBlue();
109 |             }
110 |         }
111 | 
112 |         return luma;
113 |     }
```
- **L98** Allocate `luma[height][width]` of doubles.
- **L100–101** Nested loops over every pixel: outer = rows (y), inner = columns (x) — the cache-friendly order for row-major arrays.
- **L103** Read the pixel's colour.
- **L105–108** `luma = 0.299·R + 0.587·G + 0.114·B` — the **ITU-R BT.601 luma** formula. Why not a plain average (R+G+B)/3? Because the eye is far more sensitive to green than blue; this weighting matches perceived brightness, so edges the *eye* sees are the edges Sobel finds.
- **L112** Return the table.

**Why greyscale at all?** Sobel needs a *scalar* field (one number per pixel) to differentiate. Brightness is the usual choice.

---

## 4. Sobel edge-flow angles

```java
// image/TargetImageSampler.java  (lines 115-146)
115 |     /**
116 |      * Sobel gradient direction at every pixel, rotated 90
117 |      * degrees so it points along the edge rather than across it.
118 |      */
119 |     private double[][] computeFlowAngles(double[][] luma) {
120 | 
121 |         double[][] angles = new double[height][width];
122 | 
123 |         for (int y = 0; y < height; y++) {
124 |             for (int x = 0; x < width; x++) {
125 | 
126 |                 double gx = sobelX(luma, x, y);
127 |                 double gy = sobelY(luma, x, y);
128 | 
129 |                 if (Math.abs(gx) < 1e-6
130 |                         && Math.abs(gy) < 1e-6) {
131 | 
132 |                     angles[y][x] = 0.0;
133 |                     continue;
134 |                 }
135 | 
136 |                 double gradientAngle =
137 |                         Math.toDegrees(
138 |                                 Math.atan2(gy, gx)
139 |                         );
140 | 
141 |                 angles[y][x] = gradientAngle + 90.0;
142 |             }
143 |         }
144 | 
145 |         return angles;
146 |     }
```
- **L115–118 Javadoc:** "Sobel gradient direction at every pixel, rotated 90 degrees so it points along the edge rather than across it."
- **L121** Allocate the angle table.
- **L123–124** Loop over every pixel.
- **L126–127** `gx` and `gy` — horizontal and vertical brightness change at (x, y), from the Sobel kernels below.
- **L129–134** If both are tiny (|g| < 10⁻⁶) the pixel is in a **flat region** — there is no meaningful edge direction (and `atan2(0,0)` would return an arbitrary 0). Store `0.0` and `continue` to the next pixel. (So flat areas get strokes at 0°, i.e. horizontal.)
- **L136–139** `gradientAngle = Math.toDegrees(Math.atan2(gy, gx))`. `atan2(y, x)` gives the angle of the vector (gx, gy) in the correct quadrant (range −180…180). `toDegrees` converts from radians because strokes store degrees.
- **L141** `angles[y][x] = gradientAngle + 90.0` — **rotate by 90°.** The gradient points *across* the edge (direction of fastest brightness change); a stroke should travel *along* the edge, which is perpendicular. No need to wrap the result into 0…360 because the renderers only use `sin`/`cos`, which are periodic.

### The Sobel kernels explained

```java
// image/TargetImageSampler.java  (lines 148-165)
148 |     private double sobelX(double[][] luma, int x, int y) {
149 | 
150 |         return sample(luma, x + 1, y - 1) - sample(luma, x - 1, y - 1)
151 |                 + 2 * sample(luma, x + 1, y) - 2 * sample(luma, x - 1, y)
152 |                 + sample(luma, x + 1, y + 1) - sample(luma, x - 1, y + 1);
153 |     }
154 | 
155 |     private double sobelY(double[][] luma, int x, int y) {
156 | 
157 |         return sample(luma, x - 1, y + 1) - sample(luma, x - 1, y - 1)
158 |                 + 2 * sample(luma, x, y + 1) - 2 * sample(luma, x, y - 1)
159 |                 + sample(luma, x + 1, y + 1) - sample(luma, x + 1, y - 1);
160 |     }
161 | 
162 |     private double sample(double[][] luma, int x, int y) {
163 | 
164 |         return luma[clampY(y)][clampX(x)];
165 |     }
```
Sobel estimates the derivative by a weighted difference of neighbouring pixels. Write the 3×3 neighbourhood as

```
a b c        a=(x-1,y-1)  b=(x,y-1)  c=(x+1,y-1)
d e f        d=(x-1,y)    e=(x,y)    f=(x+1,y)
g h i        g=(x-1,y+1)  h=(x,y+1)  i=(x+1,y+1)
```

- **L150–152 `sobelX`** = `(c − a) + 2(f − d) + (i − g)` = right column minus left column, with the middle row weighted ×2. That is the kernel `[-1 0 1; -2 0 2; -1 0 1]`. It responds to **vertical edges** (brightness changing left→right).
- **L157–159 `sobelY`** = `(g − a) + 2(h − b) + (i − c)` = bottom row minus top row, middle column ×2. Kernel `[-1 -2 -1; 0 0 0; 1 2 1]`. It responds to **horizontal edges**.
- The ×2 weights make the centre row/column count more and give some **smoothing** against noise (a plain difference would be noisier).
- **L162–165 `sample(luma, x, y)`** — reads the luma table at a neighbour, **clamping** coordinates so pixels on the image border use their own edge value ("clamp-to-edge" boundary handling) rather than going out of bounds.
- Result is **not divided by 8** — only the *direction* (`atan2`) is used, and scaling both components equally doesn't change the angle.

**Why Sobel and not Canny/Scharr/structure tensor?** Sobel is the simplest standard gradient operator, cheap (one pass), and gives exactly what is needed — a direction per pixel. (A *structure tensor* would give smoother, more robust flow fields; that would be a natural improvement.)

---

## 5. Mean colour

```java
// image/TargetImageSampler.java  (lines 167-193)
167 |     private Color computeMeanColor() {
168 | 
169 |         double r = 0;
170 |         double g = 0;
171 |         double b = 0;
172 | 
173 |         int count = width * height;
174 | 
175 |         for (int y = 0; y < height; y++) {
176 |             for (int x = 0; x < width; x++) {
177 | 
178 |                 Color c = reader.getColor(x, y);
179 | 
180 |                 r += c.getRed();
181 |                 g += c.getGreen();
182 |                 b += c.getBlue();
183 |             }
184 |         }
185 | 
186 |         return Color.color(
187 |                 r / count,
188 |                 g / count,
189 |                 b / count
190 |         );
191 |     }
192 | 
193 | }
```
- **L169–171** Accumulators `r, g, b`.
- **L173** `count = width × height` (int; 480,000 fits easily).
- **L175–184** Sum each channel over all pixels.
- **L186–190** `Color.color(r/count, g/count, b/count)` — the average colour.

**What it's used for:** `EvolutionRunner.beginStage` makes both renderers' **starting canvas** this colour instead of white. [Code says] "transparent strokes start building on a base tone that's already approximately right" — which gives the GA a big head-start: at generation 0 the error is already that of a flat average-colour image, instead of a white page.

(Averaging is done in the stored sRGB values, not in linear light — fine for a starting tone.)

---

## Likely questions on this file
- *Why precompute instead of computing when needed?* Sobel for a pixel costs ~20 reads; strokes are queried thousands of times per generation (mutation + creation). A table makes each query O(1).
- *Why +90°?* Gradient ⟂ edge; strokes should follow edges.
- *Why clamp?* Positions are doubles that mutation can push to the canvas edge; and Sobel needs neighbours of border pixels.
- *What happens in flat regions?* Angle 0 — arbitrary but harmless; noise (σ = 10° at birth, 15° in mutation) plus other mutations still vary it.
- *Thread-safety?* All fields are `final` and the arrays are written only in the constructor, so concurrent **reads** from the parallel streams are safe.


---

# 12 — Walkthrough: the `rendering` package

**Role:** convert a genome (`Individual`) into an image (the **phenotype**).
**Three classes, two paths:**

| Path | Classes | Used for |
|---|---|---|
| **Detailed** (JavaFX) | `BrushRenderer` + `CanvasRenderer` | What the user *sees*; flattening a finished stage into the next background |
| **Fast proxy** (Java2D) | `FastCanvasRenderer` | Fitness evaluation, in parallel |

**Theory you need:** painter's algorithm, alpha blending (`C = αS + (1−α)B`), quadratic Bézier curves, graphics-context state (save/restore), anti-aliasing, round line caps.

**Geometry vocabulary used throughout:**
- `mainAngle` = stroke angle in **radians** (`Math.toRadians`), because `sin`/`cos` use radians.
- **Direction vector** = `(cos θ, sin θ)` — along the stroke.
- **Perpendicular vector** = `(−sin θ, cos θ)` — rotate the direction by +90° — across the stroke.

---

# 1. `BrushRenderer.java` (228 lines)

## 1.1 `render` — full-detail stroke

```java
// rendering/BrushRenderer.java  (lines 1-42)
 1 | package src.rendering;
 2 | 
 3 | import javafx.scene.canvas.GraphicsContext;
 4 | import javafx.scene.paint.Color;
 5 | import javafx.scene.shape.StrokeLineCap;
 6 | import src.model.Bristle;
 7 | import src.model.Brush;
 8 | import src.model.BrushStroke;
 9 | 
10 | import java.util.Random;
11 | 
12 | public class BrushRenderer {
13 | 
14 |     /**
15 |      * Renders a brush stroke onto the canvas.
16 |      *
17 |      * The bristle jitter RNG is seeded from the stroke's own
18 |      * seed gene, so the same genome always paints identically.
19 |      */
20 |     public void render(GraphicsContext gc, BrushStroke stroke) {
21 | 
22 |         Brush brush = stroke.getBrush();
23 | 
24 |         Random random = new Random(stroke.getSeed());
25 | 
26 |         gc.save();
27 | 
28 |         gc.setLineCap(StrokeLineCap.ROUND);
29 |         gc.setStroke(stroke.getColor());
30 | 
31 |         for (Bristle bristle : brush.getBristles()) {
32 | 
33 |             renderBristle(
34 |                     gc,
35 |                     bristle,
36 |                     stroke,
37 |                     random
38 |             );
39 |         }
40 | 
41 |         gc.restore();
42 |     }
```
- **L3–8** Imports: `GraphicsContext` (JavaFX drawing API), `Color`, `StrokeLineCap`, and the model classes.
- **L14–19** Javadoc: "The bristle jitter RNG is seeded from the stroke's own seed gene, so the same genome always paints identically."
- **L20** `render(gc, stroke)` — paints **one stroke** onto the graphics context `gc`.
- **L22** Get the stroke's brush.
- **L24** `new Random(stroke.getSeed())` — a *fresh* RNG seeded by the gene. Same seed ⇒ same sequence of "random" widths ⇒ the same picture every time. This is how a stochastic-looking texture can still be a **deterministic function of the genome** (essential: fitness must be repeatable for the same genome; also lets the seed be an evolvable gene).
- **L26 `gc.save()`** pushes the current graphics state (line width, alpha, stroke colour, cap) on a stack; **L41 `gc.restore()`** pops it. This stops one stroke's settings leaking into the next.
- **L28** Round line caps — each little segment ends in a semicircle, so consecutive segments join smoothly with no gaps.
- **L29** Set the stroke colour once (same colour for all bristles).
- **L31–39** For every bristle, call `renderBristle`.

## 1.2 `renderProxy` — fast, single-curve stroke (JavaFX version)

```java
// rendering/BrushRenderer.java  (lines 44-92)
44 |     /**
45 |      * Renders a stroke as a single thick line approximating the
46 |      * whole brush's footprint, instead of every individual
47 |      * bristle. Used during fitness evaluation, where thousands
48 |      * of strokes are rendered per generation and per-bristle
49 |      * fidelity doesn't affect the fitness ranking enough to be
50 |      * worth its cost. The full render() above is still used for
51 |      * displaying the final result.
52 |      */
53 |     public void renderProxy(GraphicsContext gc, BrushStroke stroke) {
54 | 
55 |         Brush brush = stroke.getBrush();
56 | 
57 |         double mainAngle = Math.toRadians(stroke.getAngle());
58 | 
59 |         double halfLength = stroke.getLength() / 2.0;
60 | 
61 |         double startX = stroke.getX() - Math.cos(mainAngle) * halfLength;
62 |         double startY = stroke.getY() - Math.sin(mainAngle) * halfLength;
63 | 
64 |         double endX = stroke.getX() + Math.cos(mainAngle) * halfLength;
65 |         double endY = stroke.getY() + Math.sin(mainAngle) * halfLength;
66 | 
67 |         double perpendicularX = -Math.sin(mainAngle);
68 |         double perpendicularY = Math.cos(mainAngle);
69 | 
70 |         double bend = stroke.getCurvature() * stroke.getLength();
71 | 
72 |         double controlX = stroke.getX() + perpendicularX * bend;
73 |         double controlY = stroke.getY() + perpendicularY * bend;
74 | 
75 |         double footprintWidth =
76 |                 brush.getBristleWidth()
77 |                 + brush.getBristles().size() * brush.getBristleSpacing();
78 | 
79 |         gc.save();
80 | 
81 |         gc.setLineCap(StrokeLineCap.ROUND);
82 |         gc.setStroke(stroke.getColor());
83 |         gc.setGlobalAlpha(stroke.getOpacity());
84 |         gc.setLineWidth(footprintWidth);
85 | 
86 |         gc.beginPath();
87 |         gc.moveTo(startX, startY);
88 |         gc.quadraticCurveTo(controlX, controlY, endX, endY);
89 |         gc.stroke();
90 | 
91 |         gc.restore();
92 |     }
```
- **L44–52 Javadoc:** the whole brush is approximated by *one thick line* "instead of every individual bristle", used during fitness evaluation "where thousands of strokes are rendered per generation and per-bristle fidelity doesn't affect the fitness ranking enough to be worth its cost".
- **L57** `mainAngle` in radians.
- **L59** `halfLength = length / 2`.
- **L61–62** **Start point** = centre − direction × halfLength.
- **L64–65** **End point** = centre + direction × halfLength. (So the stroke is **centred** on (x, y).)
- **L67–68** The perpendicular unit vector.
- **L70** `bend = curvature × length` — how far the Bézier **control point** sits from the centre, in pixels.
- **L72–73** `control = centre + perpendicular × bend`.
- **L75–77** `footprintWidth = bristleWidth + bristleCount × bristleSpacing` = 2 + 20 × 1 = **22 px**: the width of the whole brush head, so one thick line covers what 20 bristles would.
- **L79** save state. **L81** round caps. **L82** colour. **L83** `setGlobalAlpha(opacity)` — **this is the alpha of the stroke** (the opacity gene). **L84** line width = footprint.
- **L86–89** `beginPath(); moveTo(start); quadraticCurveTo(control, end); stroke();` — draw one **quadratic Bézier** curve. When `curvature = 0` the control point is the centre, so the curve is a straight line.
- **L91** restore state.

> **Geometry check you can quote:** a quadratic Bézier's midpoint is `¼P0 + ½P1 + ¼P2`. With start and end symmetric about the centre, the midpoint deviates from the chord by **half** the control offset = `curvature × length / 2`.

## 1.3 `renderBristle` — one hair, as 80 little segments

```java
// rendering/BrushRenderer.java  (lines 94-146)
 94 |     /**
 95 |      * Renders one bristle travelling along the
 96 |      * complete stroke path.
 97 |      */
 98 |     private void renderBristle(
 99 |             GraphicsContext gc,
100 |             Bristle bristle,
101 |             BrushStroke stroke,
102 |             Random random
103 |     ) {
104 | 
105 |         double mainAngle =
106 |                 Math.toRadians(stroke.getAngle());
107 | 
108 |         /*
109 |          * Position of this bristle within
110 |          * the brush head.
111 |          */
112 |         double perpendicularX =
113 |                 -Math.sin(mainAngle);
114 | 
115 |         double perpendicularY =
116 |                 Math.cos(mainAngle);
117 | 
118 |         double startX =
119 |                 stroke.getX()
120 |                 + perpendicularX * bristle.getOffsetX()
121 |                 + Math.cos(mainAngle) * bristle.getOffsetY();
122 | 
123 |         double startY =
124 |                 stroke.getY()
125 |                 + perpendicularY * bristle.getOffsetX()
126 |                 + Math.sin(mainAngle) * bristle.getOffsetY();
127 | 
128 |         /*
129 |          * Individual bristles don't all travel
130 |          * exactly the same distance.
131 |          */
132 |         double bristleLength =
133 |                 stroke.getLength()
134 |                 * (bristle.getLength() / 50.0);
135 | 
136 |         /*
137 |          * Small random variation in direction.
138 |          */
139 |         double angleVariation =
140 |                 Math.toRadians(
141 |                         bristle.getAngle()
142 |                 );
143 | 
144 |         double finalAngle =
145 |                 mainAngle + angleVariation;
146 | 
```
- **L94–97 Javadoc:** a bristle "travelling along the complete stroke path".
- **L105–106** `mainAngle` in radians.
- **L112–116** Perpendicular unit vector (across the brush).
- **L118–121** **Start X** = stroke.x + perp.x × `offsetX` + cos × `offsetY`. The bristle's `offsetX` shifts it **sideways** (that's the comb layout); its `offsetY` shifts it **along** the stroke (staggered tips).
- **L123–126** Same for Y with `sin`.
- **L132–134** `bristleLength = stroke.length × (bristle.length / 50)`. The bristle's own length (33.75–56.25 for nominal 45) divided by 50 → a factor ≈ 0.675…1.125. So bristles travel *different* distances ("Individual bristles don't all travel exactly the same distance").
- **L139–142** `angleVariation` = the bristle's small direction error (σ ≈ 4°) in radians.
- **L144–145** `finalAngle = mainAngle + angleVariation`.

```java
// rendering/BrushRenderer.java  (lines 147-228)
147 |         /*
148 |          * Draw the bristle as a sequence of
149 |          * small connected paint deposits.
150 |          */
151 |         int segments = 80;
152 | 
153 |         double previousX = startX;
154 |         double previousY = startY;
155 | 
156 |         for (int i = 1; i <= segments; i++) {
157 | 
158 |             double progress =
159 |                     (double) i / segments;
160 | 
161 |             /*
162 |              * Add a small amount of irregularity
163 |              * to the bristle path.
164 |              */
165 |             double jitter =
166 |                     Math.sin(progress * Math.PI * 3
167 |                             + bristle.getOffsetX())
168 |                     * 0.8;
169 | 
170 |             /*
171 |              * The stroke's overall curvature: zero at both ends
172 |              * and maximal at the midpoint, matching a quadratic
173 |              * Bezier from the stroke's start to end whose control
174 |              * point sits curvature*length off the straight line
175 |              * (see BrushRenderer.renderProxy, which draws exactly
176 |              * that curve). All bristles bow together since this
177 |              * only depends on the stroke, not the bristle.
178 |              */
179 |             double bend =
180 |                     2 * progress * (1 - progress)
181 |                     * stroke.getCurvature() * stroke.getLength();
182 | 
183 |             double currentX =
184 |                     startX
185 |                     + Math.cos(finalAngle)
186 |                     * bristleLength
187 |                     * progress
188 |                     + perpendicularX * (jitter + bend);
189 | 
190 |             double currentY =
191 |                     startY
192 |                     + Math.sin(finalAngle)
193 |                     * bristleLength
194 |                     * progress
195 |                     + perpendicularY * (jitter + bend);
196 | 
197 |             /*
198 |              * Paint becomes slightly weaker toward
199 |              * the end of the stroke.
200 |              */
201 |             double paintStrength =
202 |                     1.0 - progress * 0.35;
203 | 
204 |             gc.setGlobalAlpha(
205 |                     stroke.getOpacity()
206 |                     * paintStrength
207 |             );
208 | 
209 |             /*
210 |              * Slight variation in bristle width.
211 |              */
212 |             double width =
213 |                     bristle.getWidth()
214 |                     * (0.8 + random.nextDouble() * 0.4);
215 | 
216 |             gc.setLineWidth(width);
217 | 
218 |             gc.strokeLine(
219 |                     previousX,
220 |                     previousY,
221 |                     currentX,
222 |                     currentY
223 |             );
224 | 
225 |             previousX = currentX;
226 |             previousY = currentY;
227 |         }
228 |     }
```
- **L151** `segments = 80` — the bristle is drawn as 80 short connected lines.
- **L153–154** Start the "pen" at the bristle's start.
- **L156** Loop `i = 1…80`.
- **L158–159** `progress = i/80` ∈ (0, 1]: how far along the stroke.
- **L165–168** `jitter = sin(progress × 3π + offsetX) × 0.8` — a gentle wobble (about 1.5 sine waves along the stroke, amplitude 0.8 px). Adding `offsetX` as a **phase** makes each bristle wobble differently (otherwise they'd all wobble in lockstep and look like a rigid sheet).
- **L179–181** `bend = 2 × progress × (1 − progress) × curvature × length` — the stroke's curvature. `2t(1−t)` is the Bézier **control-point weight** (the middle term of the quadratic Bézier). It is **0 at both ends and max (0.5) at the middle**, so the bristle bows smoothly. The Javadoc (L170–178) says it matches `renderProxy`'s curve. The bend depends only on the stroke, so **all bristles bow together**.
- **L183–188** `currentX = startX + cos(finalAngle) × bristleLength × progress + perp.x × (jitter + bend)`: move forward along the bristle's direction by the fraction completed, then offset sideways by wobble + bend.
- **L190–195** Same for Y.
- **L201–202** `paintStrength = 1 − progress × 0.35` → paint fades to 65 % by the end ("Paint becomes slightly weaker toward the end of the stroke") — like a real brush running out of paint.
- **L204–207** `setGlobalAlpha(opacity × paintStrength)`.
- **L212–214** `width = bristle.width × (0.8 + random.nextDouble() × 0.4)` — each segment's width varies 80–120 % (this is where the **seeded RNG** is consumed).
- **L216** set line width. **L218–223** `strokeLine(previous → current)`.
- **L225–226** the current point becomes the next segment's start.

**Cost:** 20 bristles × 80 segments = **1,600 `strokeLine` calls per stroke**; 100–200 strokes ⇒ up to 320,000 per preview. That is why this path is *never* used inside the fitness loop.

---

# 2. `CanvasRenderer.java` (128 lines) — whole-painting renderer (JavaFX)

```java
// rendering/CanvasRenderer.java  (lines 1-57)
 1 | package src.rendering;
 2 | 
 3 | import javafx.scene.canvas.Canvas;
 4 | import javafx.scene.canvas.GraphicsContext;
 5 | import javafx.scene.image.Image;
 6 | import javafx.scene.image.WritableImage;
 7 | import javafx.scene.paint.Color;
 8 | 
 9 | import src.model.BrushStroke;
10 | import src.model.Individual;
11 | 
12 | public class CanvasRenderer {
13 | 
14 |     private double width;
15 |     private double height;
16 | 
17 |     private Color backgroundColor;
18 | 
19 |     /**
20 |      * Nullable. When set (by a completed coarse-to-fine stage),
21 |      * this is drawn as the background instead of a flat fill,
22 |      * so the next stage's strokes build on top of it.
23 |      */
24 |     private Image backgroundImage;
25 | 
26 |     private BrushRenderer brushRenderer;
27 | 
28 |     public CanvasRenderer(
29 |             double width,
30 |             double height
31 |     ) {
32 |         this(width, height, Color.WHITE);
33 |     }
34 | 
35 |     /**
36 |      * @param backgroundColor Canvas colour before any strokes
37 |      *        are painted. Initializing this to the target
38 |      *        image's mean colour (rather than white) means
39 |      *        transparent strokes start building on a base tone
40 |      *        that's already approximately right.
41 |      */
42 |     public CanvasRenderer(
43 |             double width,
44 |             double height,
45 |             Color backgroundColor
46 |     ) {
47 |         this.width = width;
48 |         this.height = height;
49 |         this.backgroundColor = backgroundColor;
50 | 
51 |         this.brushRenderer =
52 |                 new BrushRenderer();
53 |     }
54 | 
55 |     public void setBackgroundImage(Image backgroundImage) {
56 |         this.backgroundImage = backgroundImage;
57 |     }
```
- **L14–15** `width`, `height` — canvas size.
- **L17** `Color backgroundColor` — the starting colour.
- **L19–24** `Image backgroundImage` — **nullable**. When set, it replaces the flat colour: it is the *frozen result of earlier stages*.
- **L26** `BrushRenderer brushRenderer` — the delegate that draws individual strokes.
- **L28–33** Convenience constructor → white background (calls the main constructor via `this(...)`).
- **L35–53** Main constructor. The Javadoc explains the choice of background: using the target's **mean colour** (not white) "means transparent strokes start building on a base tone that's already approximately right".
- **L55–57** `setBackgroundImage` — called by `EvolutionRunner.beginStage` when moving to the next stage.

```java
// rendering/CanvasRenderer.java  (lines 59-128)
 59 |     /**
 60 |      * Fast render used during fitness evaluation (proxy strokes).
 61 |      */
 62 |     public Image renderToImage(Individual individual) {
 63 |         return render(individual, false);
 64 |     }
 65 | 
 66 |     /**
 67 |      * Full bristle-detail render, used for display and for
 68 |      * flattening a completed stage into the next stage's
 69 |      * background.
 70 |      */
 71 |     public Image renderToImageFull(Individual individual) {
 72 |         return render(individual, true);
 73 |     }
 74 | 
 75 |     private Image render(
 76 |             Individual individual,
 77 |             boolean fullDetail
 78 |     ) {
 79 | 
 80 |         // Create an off-screen canvas
 81 |         Canvas canvas =
 82 |                 new Canvas(width, height);
 83 | 
 84 |         GraphicsContext gc =
 85 |                 canvas.getGraphicsContext2D();
 86 | 
 87 |         if (backgroundImage != null) {
 88 |             gc.drawImage(backgroundImage, 0, 0, width, height);
 89 |         } else {
 90 |             gc.setFill(backgroundColor);
 91 |             gc.fillRect(0, 0, width, height);
 92 |         }
 93 | 
 94 |         for (BrushStroke stroke :
 95 |                 individual.getStrokes()) {
 96 | 
 97 |             if (fullDetail) {
 98 |                 brushRenderer.render(gc, stroke);
 99 |             } else {
100 |                 brushRenderer.renderProxy(gc, stroke);
101 |             }
102 |         }
103 | 
104 |         /*
105 |          * Convert the canvas into an image.
106 |          */
107 |         WritableImage image =
108 |                 new WritableImage(
109 |                         (int) width,
110 |                         (int) height
111 |                 );
112 | 
113 |         canvas.snapshot(
114 |                 null,
115 |                 image
116 |         );
117 | 
118 |         return image;
119 |     }
120 | 
121 |     public double getWidth() {
122 |         return width;
123 |     }
124 | 
125 |     public double getHeight() {
126 |         return height;
127 |     }
128 | }
```
- **L62–64 `renderToImage`** → `render(individual, false)` — proxy strokes (legacy; used only by the old `PixelFitness`).
- **L71–73 `renderToImageFull`** → `render(individual, true)` — full bristle detail (display + freeze).
- **L75–119 `render`**:
  - **L81–82** Create an **off-screen** `Canvas` (not shown on screen).
  - **L84–85** Get its `GraphicsContext`.
  - **L87–92** Background: draw the frozen image if there is one, otherwise fill with the flat colour.
  - **L94–102** **Painter's algorithm**: loop over the strokes **in list order** and draw each; later strokes cover earlier ones. Branch on `fullDetail`.
  - **L107–111** Create a `WritableImage` of the same size (casting doubles to ints).
  - **L113–116 `canvas.snapshot(null, image)`** — render the canvas contents into the image. **This must run on the JavaFX Application Thread.** That constraint is the reason a second, Java2D renderer exists for parallel fitness.
  - **L118** return the image.
- **L121–127** getters.

---

# 3. `FastCanvasRenderer.java` (199 lines) — thread-safe proxy renderer (Java2D)

## 3.1 Why it exists

```java
// rendering/FastCanvasRenderer.java  (lines 1-34)
 1 | package src.rendering;
 2 | 
 3 | import java.awt.BasicStroke;
 4 | import java.awt.Color;
 5 | import java.awt.Graphics2D;
 6 | import java.awt.RenderingHints;
 7 | import java.awt.geom.QuadCurve2D;
 8 | import java.awt.image.BufferedImage;
 9 | 
10 | import javafx.scene.image.Image;
11 | import javafx.scene.image.PixelReader;
12 | 
13 | import src.model.Brush;
14 | import src.model.BrushStroke;
15 | import src.model.Individual;
16 | 
17 | /**
18 |  * Java2D counterpart to CanvasRenderer's fast/proxy path, used
19 |  * exclusively during fitness evaluation. Rendering onto a
20 |  * BufferedImage instead of a JavaFX Canvas has no dependency on
21 |  * the JavaFX Application Thread, so a whole population's fitness
22 |  * can be evaluated in parallel across CPU cores (see
23 |  * EvolutionEngine.evaluatePopulation) instead of being serialized
24 |  * on the FX thread. Display rendering (full bristle detail, shown
25 |  * to the user) still goes through CanvasRenderer/BrushRenderer,
26 |  * unaffected by this class.
27 |  */
28 | public class FastCanvasRenderer {
29 | 
30 |     private final int width;
31 |     private final int height;
32 | 
33 |     private final Color backgroundColor;
34 | 
```
- **L3–8** Java2D (`java.awt`) imports: `BasicStroke`, `Graphics2D`, `RenderingHints`, `QuadCurve2D`, `BufferedImage`. **L10–11** JavaFX `Image`/`PixelReader` (used only to import a frozen background).
- **L17–27 Javadoc (key paragraph):** rendering onto a `BufferedImage` "has no dependency on the JavaFX Application Thread, so a whole population's fitness can be evaluated in parallel across CPU cores … instead of being serialized on the FX thread."
- **L30–31** `final int width/height`. **L33** `final Color backgroundColor` — `java.awt.Color` (not JavaFX).

```java
// rendering/FastCanvasRenderer.java  (lines 35-72)
35 |     /**
36 |      * Nullable. When set (by a completed coarse-to-fine stage),
37 |      * this is drawn as the background instead of a flat fill, so
38 |      * the next stage's strokes build on top of it. Copied once per
39 |      * stage, not per evaluation.
40 |      */
41 |     private BufferedImage backgroundImage;
42 | 
43 |     /**
44 |      * One scratch image per worker thread, reused across every
45 |      * evaluation that thread performs instead of allocating a
46 |      * fresh image each time. A long run evaluates a huge number of
47 |      * individuals (population size x generations x however many
48 |      * stages it takes to converge), and with a parallel population
49 |      * evaluation each thread redraws its own buffer independently,
50 |      * so per-thread reuse is both safe and where the allocation
51 |      * savings actually add up: unbounded per-call allocation here
52 |      * is what drove a multi-hour run into a native
53 |      * out-of-memory crash (extreme GC churn, not a logic bug).
54 |      */
55 |     private final ThreadLocal<BufferedImage> scratchImage;
56 | 
57 |     public FastCanvasRenderer(
58 |             int width,
59 |             int height,
60 |             javafx.scene.paint.Color backgroundColor
61 |     ) {
62 |         this.width = width;
63 |         this.height = height;
64 |         this.backgroundColor = toAwtColor(backgroundColor);
65 | 
66 |         this.scratchImage = ThreadLocal.withInitial(() -> new BufferedImage(
67 |                 this.width, this.height, BufferedImage.TYPE_INT_RGB));
68 |     }
69 | 
70 |     public void setBackgroundImage(Image fxImage) {
71 |         this.backgroundImage = toBufferedImage(fxImage);
72 |     }
```
- **L41** `BufferedImage backgroundImage` — nullable, a pixel copy of the frozen JavaFX background, "Copied once per stage, not per evaluation."
- **L43–55 Javadoc + L55** `ThreadLocal<BufferedImage> scratchImage`: **one scratch image per worker thread**, reused for every evaluation. The comment records the lesson: unbounded per-call allocation "drove a multi-hour run into a native out-of-memory crash (extreme GC churn, not a logic bug)".
- **L57–68** Constructor stores size, converts the JavaFX colour to AWT (`toAwtColor`), and creates the `ThreadLocal` with `ThreadLocal.withInitial(...)`: **the lambda runs lazily, the first time each thread calls `.get()`**, creating an 800×600 `TYPE_INT_RGB` image (4 bytes/pixel, no alpha channel — the canvas is always opaque).
- **L70–72** `setBackgroundImage` converts the frozen JavaFX image once.

## 3.2 `renderProxy(Individual)`

```java
// rendering/FastCanvasRenderer.java  (lines 74-110)
 74 |     /**
 75 |      * Renders a stroke as a single thick line approximating the
 76 |      * whole brush's footprint (matching BrushRenderer.renderProxy),
 77 |      * onto this thread's reused scratch BufferedImage. Safe to
 78 |      * call concurrently from multiple threads: each thread only
 79 |      * ever touches its own scratch image, and all threads only
 80 |      * read (never write) the shared backgroundImage. The returned
 81 |      * image is only valid until this thread's next renderProxy()
 82 |      * call - callers must finish reading it (as
 83 |      * PyramidFitness.calculateFitness does, synchronously, before
 84 |      * returning) rather than retaining it.
 85 |      */
 86 |     public BufferedImage renderProxy(Individual individual) {
 87 | 
 88 |         BufferedImage image = scratchImage.get();
 89 | 
 90 |         Graphics2D g2 = image.createGraphics();
 91 | 
 92 |         g2.setRenderingHint(
 93 |                 RenderingHints.KEY_ANTIALIASING,
 94 |                 RenderingHints.VALUE_ANTIALIAS_ON);
 95 | 
 96 |         if (backgroundImage != null) {
 97 |             g2.drawImage(backgroundImage, 0, 0, width, height, null);
 98 |         } else {
 99 |             g2.setColor(backgroundColor);
100 |             g2.fillRect(0, 0, width, height);
101 |         }
102 | 
103 |         for (BrushStroke stroke : individual.getStrokes()) {
104 |             drawProxyStroke(g2, stroke);
105 |         }
106 | 
107 |         g2.dispose();
108 | 
109 |         return image;
110 |     }
```
- **L74–85 Javadoc — thread-safety argument:** each thread touches only its own scratch image; all threads only *read* the shared `backgroundImage`; and the returned image is only valid until this thread's next call — callers must finish reading it first (`PyramidFitness.calculateFitness` does).
- **L88** `scratchImage.get()` — this thread's own image.
- **L90** `createGraphics()` — get a `Graphics2D` to draw into it.
- **L92–94** **Anti-aliasing ON** — smooth edges; matches the smooth look and avoids jagged "staircase" error.
- **L96–101** Reset the canvas: draw the frozen background (stretched to `width×height`) or fill with the flat mean colour. **This overwrites the previous individual's picture**, which is why reuse is safe.
- **L103–105** Draw each stroke **in order** (painter's algorithm).
- **L107** `g2.dispose()` — release native graphics resources (important to avoid leaks over millions of calls).
- **L109** return the scratch image.

## 3.3 `drawProxyStroke`

```java
// rendering/FastCanvasRenderer.java  (lines 112-154)
112 |     private void drawProxyStroke(Graphics2D g2, BrushStroke stroke) {
113 | 
114 |         double mainAngle = Math.toRadians(stroke.getAngle());
115 |         double halfLength = stroke.getLength() / 2.0;
116 | 
117 |         double startX = stroke.getX() - Math.cos(mainAngle) * halfLength;
118 |         double startY = stroke.getY() - Math.sin(mainAngle) * halfLength;
119 | 
120 |         double endX = stroke.getX() + Math.cos(mainAngle) * halfLength;
121 |         double endY = stroke.getY() + Math.sin(mainAngle) * halfLength;
122 | 
123 |         double perpendicularX = -Math.sin(mainAngle);
124 |         double perpendicularY = Math.cos(mainAngle);
125 | 
126 |         double bend = stroke.getCurvature() * stroke.getLength();
127 | 
128 |         double controlX = stroke.getX() + perpendicularX * bend;
129 |         double controlY = stroke.getY() + perpendicularY * bend;
130 | 
131 |         Brush brush = stroke.getBrush();
132 | 
133 |         float footprintWidth = (float) (
134 |                 brush.getBristleWidth()
135 |                 + brush.getBristles().size() * brush.getBristleSpacing());
136 | 
137 |         javafx.scene.paint.Color fxColor = stroke.getColor();
138 | 
139 |         int alpha = (int) Math.round(clamp01(stroke.getOpacity()) * 255);
140 | 
141 |         g2.setColor(new Color(
142 |                 (float) fxColor.getRed(),
143 |                 (float) fxColor.getGreen(),
144 |                 (float) fxColor.getBlue(),
145 |                 alpha / 255f));
146 | 
147 |         g2.setStroke(new BasicStroke(
148 |                 Math.max(footprintWidth, 0.1f),
149 |                 BasicStroke.CAP_ROUND,
150 |                 BasicStroke.JOIN_ROUND));
151 | 
152 |         g2.draw(new QuadCurve2D.Double(
153 |                 startX, startY, controlX, controlY, endX, endY));
154 |     }
```
- **L114–129** The **same geometry** as `BrushRenderer.renderProxy`: start/end = centre ∓ direction × halfLength; control = centre + perpendicular × (curvature × length).
- **L131–135** Footprint width (22 px), cast to `float` as `BasicStroke` requires.
- **L137** `fxColor` — the stroke's JavaFX colour.
- **L139** `alpha = round(clamp01(opacity) × 255)` — AWT colours use an alpha of 0…255.
- **L141–145** `g2.setColor(new Color(r, g, b, alpha/255f))` — a colour *with* transparency, so `draw` blends with what is already there (source-over compositing).
- **L147–150** `BasicStroke(width, CAP_ROUND, JOIN_ROUND)`; `Math.max(footprintWidth, 0.1f)` guards against a zero/negative width.
- **L152–153** `g2.draw(new QuadCurve2D.Double(start, control, end))` — draw the Bézier outline with that thick pen.

## 3.4 Helpers

```java
// rendering/FastCanvasRenderer.java  (lines 156-199)
156 |     /**
157 |      * Copies a JavaFX Image into a BufferedImage pixel-for-pixel.
158 |      * Both represent pixels as packed ARGB ints, so this is a
159 |      * direct copy with no colour-space work, and avoids pulling in
160 |      * the javafx.swing module just for this one conversion.
161 |      */
162 |     private static BufferedImage toBufferedImage(Image fxImage) {
163 | 
164 |         int w = (int) Math.round(fxImage.getWidth());
165 |         int h = (int) Math.round(fxImage.getHeight());
166 | 
167 |         BufferedImage buffered = new BufferedImage(
168 |                 w, h, BufferedImage.TYPE_INT_RGB);
169 | 
170 |         PixelReader reader = fxImage.getPixelReader();
171 | 
172 |         for (int y = 0; y < h; y++) {
173 |             for (int x = 0; x < w; x++) {
174 |                 buffered.setRGB(x, y, reader.getArgb(x, y));
175 |             }
176 |         }
177 | 
178 |         return buffered;
179 |     }
180 | 
181 |     private static Color toAwtColor(javafx.scene.paint.Color c) {
182 |         return new Color(
183 |                 (float) c.getRed(),
184 |                 (float) c.getGreen(),
185 |                 (float) c.getBlue());
186 |     }
187 | 
188 |     private static double clamp01(double value) {
189 |         return Math.max(0.0, Math.min(1.0, value));
190 |     }
191 | 
192 |     public int getWidth() {
193 |         return width;
194 |     }
195 | 
196 |     public int getHeight() {
197 |         return height;
198 |     }
199 | }
```
- **L156–179 `toBufferedImage`** — copy a JavaFX `Image` into a `BufferedImage` pixel by pixel via `getArgb(x,y)` → `setRGB(x,y,argb)`. The Javadoc: both use packed 32-bit ARGB, so "a direct copy with no colour-space work, and avoids pulling in the javafx.swing module just for this one conversion" (i.e. no `SwingFXUtils` dependency, keeping `pom.xml` to `javafx-controls`).
- **L181–186 `toAwtColor`** — JavaFX doubles (0…1) → AWT floats.
- **L188–190 `clamp01`** — clamp to [0, 1].
- **L192–198** getters.

---

## Comparison table (memorise)

| | `BrushRenderer.render` | `BrushRenderer.renderProxy` | `FastCanvasRenderer.drawProxyStroke` |
|---|---|---|---|
| Primitive | 20 bristles × 80 segments | 1 quadratic Bézier | 1 quadratic Bézier |
| API | JavaFX `GraphicsContext` | JavaFX `GraphicsContext` | Java2D `Graphics2D` |
| Thread | FX thread | FX thread | any thread |
| Anti-aliasing | JavaFX default | JavaFX default | explicitly ON |
| Used in the GA loop? | no (display + freeze) | legacy (`PixelFitness`) | **yes (every fitness call)** |

## Likely questions
- *Why two render paths?* Speed + thread-safety for fitness; fidelity for display.
- *Why does the seed gene exist?* Deterministic texture; evolvable texture.
- *What is `ThreadLocal`?* A variable with a separate copy per thread — so each worker gets its own scratch image without locks or sharing.
- *Does the proxy exactly match the final picture?* No — see `03_…` limitation #2: the proxy is centred on (x, y), while the detailed bristle render starts at (x, y) and runs forward about 0.68–1.13 × the stroke length. The proxy is an approximation used for ranking.


---

# 13 — Walkthrough: the `fitness` package

**Role:** score an `Individual`. **Lower = better** (it is an *error*).
**Three files:** `FitnessFunction` (interface), `PixelFitness` (the first, simple version — unused now), `PyramidFitness` (the real one).

This is the **objective function** of the optimisation problem — the most examinable file after `EvolutionRunner`.

---

# 1. `FitnessFunction.java` (9 lines) — the contract

```java
// fitness/FitnessFunction.java  (lines 1-10)
 1 | package src.fitness;
 2 | 
 3 | import src.model.Individual;
 4 | 
 5 | public interface FitnessFunction {
 6 | 
 7 |     double calculateFitness(
 8 |             Individual individual
 9 |     );
10 | }
```
- **L5** `public interface FitnessFunction` — an interface: a promise of behaviour with no implementation.
- **L7–9** One method: `double calculateFitness(Individual individual)`.

**Why an interface?** The **Strategy pattern**: `EvolutionEngine` only knows "something that scores an individual". You can swap `PixelFitness` ↔ `PyramidFitness` (or anything else) without editing the engine. That is how the project evolved from a simple metric to a pyramid metric without rewriting the GA.

---

# 2. `PixelFitness.java` (83 lines) — version 1: full-resolution squared error

```java
// fitness/PixelFitness.java  (lines 1-28)
 1 | package src.fitness;
 2 | 
 3 | import javafx.scene.image.Image;
 4 | import javafx.scene.image.PixelReader;
 5 | import javafx.scene.paint.Color;
 6 | 
 7 | import src.image.TargetImageSampler;
 8 | import src.model.Individual;
 9 | import src.rendering.CanvasRenderer;
10 | 
11 | public class PixelFitness implements FitnessFunction {
12 | 
13 |     private TargetImageSampler targetSampler;
14 |     private CanvasRenderer renderer;
15 | 
16 |     public PixelFitness(
17 |             TargetImageSampler targetSampler,
18 |             CanvasRenderer renderer
19 |     ) {
20 | 
21 |         this.targetSampler = targetSampler;
22 |         this.renderer = renderer;
23 |     }
24 | 
25 |     @Override
26 |     public double calculateFitness(
27 |             Individual individual
28 |     ) {
```
- **L11** `implements FitnessFunction` — fulfils the contract.
- **L13–14** Needs the target sampler (to read the target) and a **JavaFX** `CanvasRenderer` (to draw the candidate).
- **L16–23** Constructor stores both.

```java
// fitness/PixelFitness.java  (lines 30-83)
30 |         // Render candidate painting
31 |         Image candidateImage =
32 |                 renderer.renderToImage(individual);
33 | 
34 |         int width =
35 |                 targetSampler.getWidth();
36 | 
37 |         int height =
38 |                 targetSampler.getHeight();
39 | 
40 |         PixelReader targetReader =
41 |                 targetSampler.getPixelReader();
42 | 
43 |         PixelReader candidateReader =
44 |                 candidateImage.getPixelReader();
45 | 
46 |         double totalError = 0.0;
47 | 
48 |         /*
49 |          * Compare every pixel.
50 |          */
51 |         for (int y = 0; y < height; y++) {
52 | 
53 |             for (int x = 0; x < width; x++) {
54 | 
55 |                 Color target =
56 |                         targetReader.getColor(x, y);
57 | 
58 |                 Color candidate =
59 |                         candidateReader.getColor(x, y);
60 | 
61 |                 double redDifference =
62 |                         target.getRed()
63 |                         - candidate.getRed();
64 | 
65 |                 double greenDifference =
66 |                         target.getGreen()
67 |                         - candidate.getGreen();
68 | 
69 |                 double blueDifference =
70 |                         target.getBlue()
71 |                         - candidate.getBlue();
72 | 
73 |                 double error =
74 |                         (redDifference * redDifference)
75 |                         + (greenDifference * greenDifference)
76 |                         + (blueDifference * blueDifference);
77 | 
78 |                 totalError += error;
79 |             }
80 |         }
81 | 
82 |         return totalError;
83 |     }
```
- **L31–32** Render the candidate to an image (proxy mode via `CanvasRenderer.renderToImage`).
- **L34–44** Width/height and the two `PixelReader`s (target & candidate).
- **L46** `totalError = 0`.
- **L51–80** Visit **every pixel**: read both colours (L55–59), take per-channel differences (L61–71), form the **squared Euclidean RGB distance** `dr² + dg² + db²` (L73–76), accumulate (L78).
- **L82** return the **sum** (not the mean).

**Why was it replaced?**
1. **Single resolution** → weak signal for large-scale layout (see pyramid rationale).
2. **Channels weighted equally** (no luma weighting) and **no ROI**.
3. **JavaFX Canvas** → must run on the FX thread → cannot be parallelised.
4. `reader.getColor` allocates a `Color` object per pixel (×2 per pixel × 480,000 pixels × every individual) → heavy garbage.
5. Not normalised (the scale depends on image size).

It is kept in the repo as the **baseline/first iteration**; `EvolutionRunner` does not use it.

---

# 3. `PyramidFitness.java` (457 lines) — the real objective function

## 3.1 The formula (learn this by heart)

For each pyramid level ℓ from `minLevel` to 3, with target image `T_ℓ`, candidate image `C_ℓ` (both downsampled by ×2^ℓ using box averaging) and ROI weight map `W_ℓ`:

```
E_ℓ = ( Σ_{y,x}  W_ℓ(y,x) · [ 0.299·(T_r − C_r)² + 0.587·(T_g − C_g)² + 0.114·(T_b − C_b)² ] )  /  Σ_{y,x} W_ℓ(y,x)

fitness = Σ_{ℓ = minLevel}^{3}  E_ℓ   +   painterlyWeight × 0.05 × painterlyPenalty(individual)
```

Everything in the file implements this.

## 3.2 Constants and fields

```java
// fitness/PyramidFitness.java  (lines 1-56)
 1 | package src.fitness;
 2 | 
 3 | import java.awt.image.BufferedImage;
 4 | import java.util.Arrays;
 5 | 
 6 | import javafx.scene.image.PixelReader;
 7 | import javafx.scene.paint.Color;
 8 | 
 9 | import src.image.TargetImageSampler;
10 | import src.model.BrushStroke;
11 | import src.model.Individual;
12 | import src.rendering.FastCanvasRenderer;
13 | 
14 | /**
15 |  * Multi-resolution (Gaussian-pyramid-style) MSE: full-resolution
16 |  * pixel error alone gives a weak signal about large-scale
17 |  * composition, so error is measured at coarser downsampled
18 |  * levels too and summed across levels. RGB channels are
19 |  * luma-weighted so error in perceptually brighter channels
20 |  * counts more. An optional per-pixel ROI weight (e.g. from an
21 |  * interactive brush) further upweights regions the user cares
22 |  * about most.
23 |  *
24 |  * Renders candidates via FastCanvasRenderer (Java2D/BufferedImage)
25 |  * rather than a JavaFX Canvas, so this class has no JavaFX
26 |  * Application Thread dependency and calculateFitness() is safe to
27 |  * call concurrently across a population (see
28 |  * EvolutionEngine.evaluatePopulation).
29 |  */
30 | public class PyramidFitness implements FitnessFunction {
31 | 
32 |     private static final int LEVELS = 4;
33 | 
34 |     private static final double LUMA_R = 0.299;
35 |     private static final double LUMA_G = 0.587;
36 |     private static final double LUMA_B = 0.114;
37 | 
38 |     // Reference values a "very painterly" individual is judged
39 |     // against: few strokes, long strokes, noticeably curved
40 |     // strokes. Chosen to be plausible targets given this project's
41 |     // stroke-count/length schedule, not hard limits - the penalty
42 |     // just keeps growing (via the min(...,1) clamp it doesn't, but
43 |     // the ratio can still exceed these) the further an individual
44 |     // is from them.
45 |     private static final double PAINTERLY_REFERENCE_STROKE_COUNT = 60;
46 |     private static final double PAINTERLY_REFERENCE_LENGTH = 110;
47 |     private static final double PAINTERLY_REFERENCE_CURVATURE = 0.35;
48 | 
49 |     /**
50 |      * How much a "very painterly" penalty can add to fitness at
51 |      * painterlyWeight=1, in the same units as pixel error. Chosen
52 |      * to be a real nudge without being able to swamp accuracy
53 |      * entirely, given this project's typical pixel-fitness values.
54 |      */
55 |     private static final double PAINTERLY_MAX_PENALTY = 0.05;
56 | 
```
- **L14–29 Javadoc:** "Multi-resolution (Gaussian-pyramid-style) MSE: full-resolution pixel error alone gives a weak signal about large-scale composition, so error is measured at coarser downsampled levels too and summed across levels. RGB channels are luma-weighted … An optional per-pixel ROI weight … further upweights regions the user cares about most." Also: it renders through `FastCanvasRenderer`, so it has "no JavaFX Application Thread dependency and calculateFitness() is safe to call concurrently".
- **L32** `LEVELS = 4` → scales ÷1, ÷2, ÷4, ÷8.
- **L34–36** Luma weights 0.299 / 0.587 / 0.114 (sum = 1, so a pixel's weighted error stays within [0, 1]).
- **L38–47** Reference values for a "very painterly" picture: **60 strokes**, **average length 110**, **average |curvature| 0.35**.
- **L49–55** `PAINTERLY_MAX_PENALTY = 0.05`: the most the penalty can add (at slider = 1), "a real nudge without being able to swamp accuracy".

> *Note on the comment at L41–44:* it is garbled — what it means is that each penalty component is **clamped to [0,1]**, so the penalty cannot grow without bound.

```java
// fitness/PyramidFitness.java  (lines 57-97)
57 |     private final FastCanvasRenderer renderer;
58 | 
59 |     private final int fullWidth;
60 |     private final int fullHeight;
61 | 
62 |     private final int minLevel;
63 | 
64 |     /**
65 |      * 0 = fitness is pure pixel accuracy (the original behaviour).
66 |      * 1 = fitness also substantially rewards "painterly" traits:
67 |      * fewer, longer, more curved strokes. Set from the UI's
68 |      * faithful/painterly slider so the user sets the tradeoff and
69 |      * the GA optimizes it, rather than the user hand-picking
70 |      * individual strokes.
71 |      */
72 |     private final double painterlyWeight;
73 | 
74 |     private final int[] levelWidths = new int[LEVELS];
75 |     private final int[] levelHeights = new int[LEVELS];
76 | 
77 |     private final double[][][][] targetLevels = new double[LEVELS][][][];
78 |     private final double[][][] weightLevels = new double[LEVELS][][];
79 |     private final double[] totalWeightPerLevel = new double[LEVELS];
80 | 
81 |     /**
82 |      * One set of per-level candidate buffers per worker thread,
83 |      * overwritten and reused on every evaluation instead of
84 |      * allocated fresh. The full-resolution level alone is ~11MB
85 |      * (800x600x3 doubles); reallocating that per individual per
86 |      * generation is what drove a long run into a native
87 |      * out-of-memory crash from GC churn, not a logic bug.
88 |      */
89 |     private final ThreadLocal<double[][][][]> scratchCandidateLevels =
90 |             ThreadLocal.withInitial(() -> {
91 |                 double[][][][] levels = new double[LEVELS][][][];
92 |                 for (int level = 0; level < LEVELS; level++) {
93 |                     levels[level] = new double[levelHeights[level]]
94 |                             [levelWidths[level]][3];
95 |                 }
96 |                 return levels;
97 |             });
```
- **L57** `FastCanvasRenderer renderer` — the Java2D renderer.
- **L59–60** full-resolution size; **L62** `minLevel` — first level included; **L72** `painterlyWeight` (0…1; from the UI slider).
- **L74–75** `levelWidths[]`, `levelHeights[]` — size of each level.
- **L77** `targetLevels[level][y][x][channel]` — the **pre-computed target at each level** (4-D array: level → row → column → R/G/B).
- **L78** `weightLevels[level][y][x]` — ROI weights per level.
- **L79** `totalWeightPerLevel[level]` — Σ weights per level (the denominator).
- **L81–97** `ThreadLocal<double[][][][]> scratchCandidateLevels` — each thread gets its own set of buffers for the candidate's pyramid. Javadoc: the full-res level alone is "~11 MB (800×600×3 doubles)"; reallocating that per individual per generation drove the native OOM crash. `ThreadLocal.withInitial` allocates them once per thread, on first use, sized from `levelHeights/levelWidths`.

## 3.3 Constructors — precomputation

```java
// fitness/PyramidFitness.java  (lines 99-172)
 99 |     public PyramidFitness(
100 |             TargetImageSampler targetSampler,
101 |             FastCanvasRenderer renderer
102 |     ) {
103 |         this(targetSampler, renderer, null, 0, 0);
104 |     }
105 | 
106 |     /**
107 |      * @param roiWeight nullable full-resolution [y][x] weight
108 |      *        map; 1.0 everywhere is used when null.
109 |      * @param minLevel skips pyramid levels finer than this (0 =
110 |      *        full resolution, LEVELS-1 = coarsest) when summing
111 |      *        error. Early coarse-to-fine stages pass a higher
112 |      *        minLevel: comparing at full resolution is both the
113 |      *        most expensive part of an evaluation and, per the
114 |      *        pyramid rationale above, the weakest signal about
115 |      *        large-scale composition while strokes are still
116 |      *        coarse, so skipping it is a genuine speedup, not just
117 |      *        a lower-quality shortcut.
118 |      * @param painterlyWeight 0..1, see the field doc above.
119 |      */
120 |     public PyramidFitness(
121 |             TargetImageSampler targetSampler,
122 |             FastCanvasRenderer renderer,
123 |             double[][] roiWeight,
124 |             int minLevel,
125 |             double painterlyWeight
126 |     ) {
127 | 
128 |         this.renderer = renderer;
129 |         this.minLevel = minLevel;
130 |         this.painterlyWeight = painterlyWeight;
131 | 
132 |         this.fullWidth = targetSampler.getWidth();
133 |         this.fullHeight = targetSampler.getHeight();
134 | 
135 |         double[][] weight =
136 |                 roiWeight != null
137 |                 ? roiWeight
138 |                 : uniformWeight(fullWidth, fullHeight);
139 | 
140 |         for (int level = 0; level < LEVELS; level++) {
141 | 
142 |             int divisor = 1 << level;
143 | 
144 |             int w = Math.max(1, fullWidth / divisor);
145 |             int h = Math.max(1, fullHeight / divisor);
146 | 
147 |             levelWidths[level] = w;
148 |             levelHeights[level] = h;
149 | 
150 |             targetLevels[level] = downsampleRGB(
151 |                     targetSampler.getPixelReader(),
152 |                     fullWidth, fullHeight,
153 |                     w, h
154 |             );
155 | 
156 |             weightLevels[level] = downsampleScalar(
157 |                     weight,
158 |                     fullWidth, fullHeight,
159 |                     w, h
160 |             );
161 | 
162 |             double totalWeight = 0.0;
163 | 
164 |             for (int y = 0; y < h; y++) {
165 |                 for (int x = 0; x < w; x++) {
166 |                     totalWeight += weightLevels[level][y][x];
167 |                 }
168 |             }
169 | 
170 |             totalWeightPerLevel[level] = totalWeight;
171 |         }
172 |     }
```
- **L99–104** Short constructor → delegates with `roiWeight = null`, `minLevel = 0`, `painterlyWeight = 0` (the "original behaviour": pure pixel accuracy, all levels).
- **L106–119 Javadoc for the main constructor:**
  - `roiWeight` — nullable `[y][x]` full-res map; uniform 1.0 if null.
  - `minLevel` — skip finer levels; justified because full-res comparison is "the most expensive part of an evaluation and … the weakest signal about large-scale composition while strokes are still coarse, so skipping it is a genuine speedup, not just a lower-quality shortcut".
  - `painterlyWeight` — 0..1.
- **L128–130** store renderer, minLevel, painterlyWeight.
- **L132–133** full-resolution dimensions from the sampler.
- **L135–138** `weight` = given ROI map, or `uniformWeight` (all 1.0).
- **L140** loop over the 4 levels.
- **L142** `divisor = 1 << level` — bit shift: 1, 2, 4, 8.
- **L144–145** `w = max(1, fullWidth/divisor)`, `h = …` — level size (e.g. 800×600, 400×300, 200×150, 100×75); `max(1, …)` guards tiny images.
- **L147–148** record sizes.
- **L150–154** `targetLevels[level] = downsampleRGB(targetReader, …)` — **precompute the target pyramid once.** Every future evaluation reuses it (saves 4 downsamples per call).
- **L156–160** `weightLevels[level] = downsampleScalar(weight, …)`.
- **L162–170** Sum all weights at this level into `totalWeightPerLevel[level]`.

## 3.4 `calculateFitness` — the heart

```java
// fitness/PyramidFitness.java  (lines 174-238)
174 |     @Override
175 |     public double calculateFitness(Individual individual) {
176 | 
177 |         BufferedImage candidateImage = renderer.renderProxy(individual);
178 | 
179 |         double[][][][] candidateLevels = scratchCandidateLevels.get();
180 | 
181 |         double totalError = 0.0;
182 | 
183 |         for (int level = minLevel; level < LEVELS; level++) {
184 | 
185 |             int w = levelWidths[level];
186 |             int h = levelHeights[level];
187 | 
188 |             double[][][] candidateLevel = candidateLevels[level];
189 | 
190 |             downsampleRGB(
191 |                     candidateImage,
192 |                     fullWidth, fullHeight,
193 |                     w, h,
194 |                     candidateLevel
195 |             );
196 | 
197 |             double[][][] targetLevel = targetLevels[level];
198 |             double[][] weightLevel = weightLevels[level];
199 | 
200 |             double levelError = 0.0;
201 | 
202 |             for (int y = 0; y < h; y++) {
203 |                 for (int x = 0; x < w; x++) {
204 | 
205 |                     double dr =
206 |                             targetLevel[y][x][0]
207 |                             - candidateLevel[y][x][0];
208 | 
209 |                     double dg =
210 |                             targetLevel[y][x][1]
211 |                             - candidateLevel[y][x][1];
212 | 
213 |                     double db =
214 |                             targetLevel[y][x][2]
215 |                             - candidateLevel[y][x][2];
216 | 
217 |                     double pixelError =
218 |                             LUMA_R * dr * dr
219 |                             + LUMA_G * dg * dg
220 |                             + LUMA_B * db * db;
221 | 
222 |                     levelError +=
223 |                             pixelError * weightLevel[y][x];
224 |                 }
225 |             }
226 | 
227 |             // Average per unit weight so levels with fewer
228 |             // pixels aren't automatically weighted lower.
229 |             totalError += levelError / totalWeightPerLevel[level];
230 |         }
231 | 
232 |         if (painterlyWeight > 0) {
233 |             totalError += painterlyWeight * PAINTERLY_MAX_PENALTY
234 |                     * painterlyPenalty(individual);
235 |         }
236 | 
237 |         return totalError;
238 |     }
```
- **L177** `candidateImage = renderer.renderProxy(individual)` — draw the candidate on this thread's scratch image.
- **L179** `candidateLevels = scratchCandidateLevels.get()` — this thread's buffers.
- **L181** `totalError = 0`.
- **L183** `for level = minLevel … 3` — **levels finer than `minLevel` are skipped entirely** (not even downsampled).
- **L185–186** level size; **L188** this level's candidate buffer.
- **L190–195** `downsampleRGB(candidateImage, …, candidateLevel)` — fill the buffer by box-averaging the candidate (the BufferedImage overload that **writes into** the supplied array — no allocation).
- **L197–198** Fetch the precomputed target and weights for this level.
- **L200** `levelError = 0`.
- **L202–225** For every pixel at this level:
  - **L205–215** `dr, dg, db` = target − candidate per channel.
  - **L217–220** `pixelError = 0.299·dr² + 0.587·dg² + 0.114·db²`.
  - **L222–223** `levelError += pixelError × weight` (ROI weighting).
- **L227–229** `totalError += levelError / totalWeightPerLevel[level]` — divide by the total weight → a **weighted mean** per level. Comment: "Average per unit weight so levels with fewer pixels aren't automatically weighted lower." Without this, level 0 (480,000 px) would outweigh level 3 (7,500 px) by 64× simply by pixel count.
- **L232–235** If `painterlyWeight > 0`, add `painterlyWeight × 0.05 × painterlyPenalty(individual)`.
- **L237** return.

**Range:** each `E_ℓ ∈ [0,1]`; so fitness ≤ 4 − minLevel's missing levels. Stage 0 (levels 2,3): ≤ 2; stage 1 (levels 1–3): ≤ 3; stage ≥ 2 (all four): ≤ 4. **This explains why fitness values jump at stage boundaries** and why the runner says they are "not comparable".

**Complexity per evaluation** (W×H = 480,000, S strokes):
- Render: O(S × stroke area) (anti-aliased fills).
- Downsampling: each included level reads **all** 480,000 source pixels (box-filter from the full image) → up to 4 × 480,000 ≈ **1.9 M `getRGB` calls**.
- Error loops: Σ level sizes ≈ 1.33 × 480,000 ≈ 640 k pixel operations.

## 3.5 The painterly penalty

```java
// fitness/PyramidFitness.java  (lines 240-280)
240 |     /**
241 |      * 0 for an individual that already matches the "painterly"
242 |      * reference (few, long, curved strokes); grows the further it
243 |      * is from that in stroke count, average length, and average
244 |      * curvature. Added to pixel error (scaled by painterlyWeight)
245 |      * rather than replacing it, so accuracy is nudged toward a
246 |      * painterly style rather than abandoned for one.
247 |      */
248 |     private double painterlyPenalty(Individual individual) {
249 | 
250 |         int strokeCount = individual.getStrokeCount();
251 | 
252 |         double totalLength = 0;
253 |         double totalAbsCurvature = 0;
254 | 
255 |         for (BrushStroke stroke : individual.getStrokes()) {
256 |             totalLength += stroke.getLength();
257 |             totalAbsCurvature += Math.abs(stroke.getCurvature());
258 |         }
259 | 
260 |         double avgLength =
261 |                 strokeCount > 0 ? totalLength / strokeCount : 0;
262 | 
263 |         double avgAbsCurvature =
264 |                 strokeCount > 0 ? totalAbsCurvature / strokeCount : 0;
265 | 
266 |         double countPenalty = clamp01(
267 |                 strokeCount / PAINTERLY_REFERENCE_STROKE_COUNT - 1);
268 | 
269 |         double lengthPenalty = clamp01(
270 |                 1 - avgLength / PAINTERLY_REFERENCE_LENGTH);
271 | 
272 |         double curvaturePenalty = clamp01(
273 |                 1 - avgAbsCurvature / PAINTERLY_REFERENCE_CURVATURE);
274 | 
275 |         return (countPenalty + lengthPenalty + curvaturePenalty) / 3.0;
276 |     }
277 | 
278 |     private static double clamp01(double value) {
279 |         return Math.max(0.0, Math.min(1.0, value));
280 |     }
```
- **L248–250** read stroke count.
- **L252–258** accumulate total length and total |curvature| across strokes.
- **L260–264** averages (guarding against division by zero when there are no strokes).
- **L266–267** `countPenalty = clamp01(strokeCount/60 − 1)` — **0 for ≤ 60 strokes, 1 for ≥ 120**. More strokes ⇒ less painterly.
- **L269–270** `lengthPenalty = clamp01(1 − avgLength/110)` — 0 for average length ≥ 110, 1 for length 0. Shorter ⇒ penalised.
- **L272–273** `curvaturePenalty = clamp01(1 − avgAbsCurvature/0.35)` — 0 once the average |curvature| reaches 0.35. Straighter ⇒ penalised. (Absolute value so both bow directions count.)
- **L275** average of the three → in [0, 1].
- **L278–280** `clamp01`.

**Why a penalty term?** It is a **penalty method** for soft preferences: "painterly" isn't a hard constraint; it's a trade-off the *user* sets with the slider while the GA optimises it. Accuracy is "nudged toward a painterly style rather than abandoned for one" (L243–246).

**Honest observation:** with the stage stroke counts (100–200) the count penalty is already ≈ 0.67–1 so it barely varies; the useful pressure comes from length and curvature. And in all logged experiments the slider was 0, so this term was **off**.

## 3.6 Helpers: uniform weights and the three downsamplers

```java
// fitness/PyramidFitness.java  (lines 282-347)
282 |     private static double[][] uniformWeight(int width, int height) {
283 | 
284 |         double[][] weight = new double[height][width];
285 | 
286 |         for (double[] row : weight) {
287 |             Arrays.fill(row, 1.0);
288 |         }
289 | 
290 |         return weight;
291 |     }
292 | 
293 |     private static double[][][] downsampleRGB(
294 |             PixelReader reader,
295 |             int srcWidth, int srcHeight,
296 |             int dstWidth, int dstHeight
297 |     ) {
298 | 
299 |         double[][][] out = new double[dstHeight][dstWidth][3];
300 | 
301 |         double scaleX = (double) srcWidth / dstWidth;
302 |         double scaleY = (double) srcHeight / dstHeight;
303 | 
304 |         for (int dy = 0; dy < dstHeight; dy++) {
305 | 
306 |             int y0 = (int) Math.floor(dy * scaleY);
307 | 
308 |             int y1 = Math.min(
309 |                     srcHeight,
310 |                     Math.max(y0 + 1, (int) Math.floor((dy + 1) * scaleY))
311 |             );
312 | 
313 |             for (int dx = 0; dx < dstWidth; dx++) {
314 | 
315 |                 int x0 = (int) Math.floor(dx * scaleX);
316 | 
317 |                 int x1 = Math.min(
318 |                         srcWidth,
319 |                         Math.max(x0 + 1, (int) Math.floor((dx + 1) * scaleX))
320 |                 );
321 | 
322 |                 double r = 0;
323 |                 double g = 0;
324 |                 double b = 0;
325 |                 int count = 0;
326 | 
327 |                 for (int y = y0; y < y1; y++) {
328 |                     for (int x = x0; x < x1; x++) {
329 | 
330 |                         Color c = reader.getColor(x, y);
331 | 
332 |                         r += c.getRed();
333 |                         g += c.getGreen();
334 |                         b += c.getBlue();
335 | 
336 |                         count++;
337 |                     }
338 |                 }
339 | 
340 |                 out[dy][dx][0] = r / count;
341 |                 out[dy][dx][1] = g / count;
342 |                 out[dy][dx][2] = b / count;
343 |             }
344 |         }
345 | 
346 |         return out;
347 |     }
```
- **L282–291 `uniformWeight`** — `new double[height][width]` then `Arrays.fill(row, 1.0)` per row.
- **L293–347 `downsampleRGB(PixelReader …)`** — builds the **target** pyramid level (JavaFX reader), allocating its output:
  - **L299** output `[dstHeight][dstWidth][3]`.
  - **L301–302** `scaleX = srcWidth/dstWidth` (a double: 1, 2, 4, 8 here).
  - **L304–311** for each destination row `dy`: the source row range `[y0, y1)`. `y0 = floor(dy × scaleY)`; `y1 = min(srcHeight, max(y0+1, floor((dy+1) × scaleY)))`. The `max(y0+1, …)` guarantees at least one source row; the `min(srcHeight, …)` stops overrun. For ÷2, destination row `dy` covers source rows `2dy` and `2dy+1`.
  - **L313–320** the same for columns.
  - **L322–338** sum `r,g,b` over the block and count pixels (`reader.getColor`).
  - **L340–342** **divide by count** → the block's **average** colour. This is a **box filter**: the simplest low-pass + decimation.

```java
// fitness/PyramidFitness.java  (lines 349-410)
349 |     /**
350 |      * Same downsampling as the PixelReader overload above (used
351 |      * for the target, precomputed once at construction), but
352 |      * reading from the Java2D candidate render instead. Both
353 |      * BufferedImage.getRGB and JavaFX's colours pack channels the
354 |      * same way (0-255 per channel), just accessed differently.
355 |      *
356 |      * Writes into the caller-provided (reused, per-thread) out
357 |      * array rather than allocating a new one every evaluation.
358 |      */
359 |     private static void downsampleRGB(
360 |             BufferedImage image,
361 |             int srcWidth, int srcHeight,
362 |             int dstWidth, int dstHeight,
363 |             double[][][] out
364 |     ) {
365 | 
366 |         double scaleX = (double) srcWidth / dstWidth;
367 |         double scaleY = (double) srcHeight / dstHeight;
368 | 
369 |         for (int dy = 0; dy < dstHeight; dy++) {
370 | 
371 |             int y0 = (int) Math.floor(dy * scaleY);
372 | 
373 |             int y1 = Math.min(
374 |                     srcHeight,
375 |                     Math.max(y0 + 1, (int) Math.floor((dy + 1) * scaleY))
376 |             );
377 | 
378 |             for (int dx = 0; dx < dstWidth; dx++) {
379 | 
380 |                 int x0 = (int) Math.floor(dx * scaleX);
381 | 
382 |                 int x1 = Math.min(
383 |                         srcWidth,
384 |                         Math.max(x0 + 1, (int) Math.floor((dx + 1) * scaleX))
385 |                 );
386 | 
387 |                 double r = 0;
388 |                 double g = 0;
389 |                 double b = 0;
390 |                 int count = 0;
391 | 
392 |                 for (int y = y0; y < y1; y++) {
393 |                     for (int x = x0; x < x1; x++) {
394 | 
395 |                         int argb = image.getRGB(x, y);
396 | 
397 |                         r += ((argb >> 16) & 0xFF) / 255.0;
398 |                         g += ((argb >> 8) & 0xFF) / 255.0;
399 |                         b += (argb & 0xFF) / 255.0;
400 | 
401 |                         count++;
402 |                     }
403 |                 }
404 | 
405 |                 out[dy][dx][0] = r / count;
406 |                 out[dy][dx][1] = g / count;
407 |                 out[dy][dx][2] = b / count;
408 |             }
409 |         }
410 |     }
```
- **L359–410 `downsampleRGB(BufferedImage … , double[][][] out)`** — identical algorithm but reads the **candidate** from a `BufferedImage`:
  - **L395** `argb = image.getRGB(x, y)` — packed 32-bit int `0xAARRGGBB`.
  - **L397–399** unpack with shifts and masks: `(argb >> 16) & 0xFF` = red, `(argb >> 8) & 0xFF` = green, `argb & 0xFF` = blue; `/255.0` → 0…1. (This avoids creating `Color` objects — fast.)
  - Result is written **into the caller-provided `out`** array, so no allocation.

```java
// fitness/PyramidFitness.java  (lines 412-457)
412 |     private static double[][] downsampleScalar(
413 |             double[][] src,
414 |             int srcWidth, int srcHeight,
415 |             int dstWidth, int dstHeight
416 |     ) {
417 | 
418 |         double[][] out = new double[dstHeight][dstWidth];
419 | 
420 |         double scaleX = (double) srcWidth / dstWidth;
421 |         double scaleY = (double) srcHeight / dstHeight;
422 | 
423 |         for (int dy = 0; dy < dstHeight; dy++) {
424 | 
425 |             int y0 = (int) Math.floor(dy * scaleY);
426 | 
427 |             int y1 = Math.min(
428 |                     srcHeight,
429 |                     Math.max(y0 + 1, (int) Math.floor((dy + 1) * scaleY))
430 |             );
431 | 
432 |             for (int dx = 0; dx < dstWidth; dx++) {
433 | 
434 |                 int x0 = (int) Math.floor(dx * scaleX);
435 | 
436 |                 int x1 = Math.min(
437 |                         srcWidth,
438 |                         Math.max(x0 + 1, (int) Math.floor((dx + 1) * scaleX))
439 |                 );
440 | 
441 |                 double sum = 0;
442 |                 int count = 0;
443 | 
444 |                 for (int y = y0; y < y1; y++) {
445 |                     for (int x = x0; x < x1; x++) {
446 |                         sum += src[y][x];
447 |                         count++;
448 |                     }
449 |                 }
450 | 
451 |                 out[dy][dx] = sum / count;
452 |             }
453 |         }
454 | 
455 |         return out;
456 |     }
457 | }
```
- **L412–456 `downsampleScalar`** — the same box-average for the ROI weight map `[y][x]` (one number per pixel, no channels).

## Likely questions on this file
- *Why sum levels rather than pick one?* Coarse levels give a smooth, large-scale signal; the fine level gives detail. The sum rewards both. It also smooths the fitness landscape (small misalignments hurt less at coarse levels).
- *Why divide by total weight?* So each level is a weighted *mean* in [0,1], and so ROI weights don't change the overall scale.
- *Why luma weights?* Perceptual importance of channels (BT.601).
- *Why precompute the target pyramid?* It never changes within a stage; computing it once saves ~4 downsamples per evaluation × 40 evaluations per generation.
- *Why skip levels early (`minLevel`)?* Speed, and the fine level is a weak signal when strokes are huge.
- *Is the fitness comparable across stages?* No — number of included levels, stroke counts and background differ.
- *Thread safety?* Shared state is read-only after construction; per-thread state sits in `ThreadLocal`s.
- *Weakness?* MSE in RGB isn't perceptually uniform; box filter isn't Gaussian; the pyramid re-reads the full image per level (a cascade would be cheaper).


---

# 14 — Walkthrough: GA operators (`evolution` package, part 1)

**Files covered:** `SelectionStrategy`, `CrossoverStrategy`, `MutationStrategy` (interfaces) → `TournamentSelection` → `OnePointCrossover` → `SpatialCrossover` → `RandomMutation`.
(`EvolutionEngine` is in the next file, `15`.)

These are the **genetic operators**. Learn them as three questions:
1. **Selection** — *who* gets to reproduce?
2. **Crossover** — *how* do two parents combine?
3. **Mutation** — *how* is a child perturbed?

---

# 1. The three interfaces (the Strategy pattern)

```java
// evolution/SelectionStrategy.java  (lines 1-9)
1 | package src.evolution;
2 | 
3 | import src.model.Individual;
4 | import src.model.Population;
5 | 
6 | public interface SelectionStrategy {
7 |     
8 |     public Individual select(Population population);
9 | }
```
- **L6–8** `Individual select(Population population)` — pick one parent. (The stray `public` and tab indentation at L8 are cosmetic: interface methods are public anyway.)

```java
// evolution/CrossoverStrategy.java  (lines 1-10)
 1 | package src.evolution;
 2 | 
 3 | import src.model.Individual;
 4 | 
 5 | public interface CrossoverStrategy {
 6 | 
 7 |     Individual crossover(
 8 |             Individual parent1,
 9 |             Individual parent2
10 |     );
```
- **L7–9** `Individual crossover(Individual parent1, Individual parent2)` — returns a **new** child.

```java
// evolution/MutationStrategy.java  (lines 1-9)
1 | package src.evolution;
2 | 
3 | import src.model.Individual;
4 | 
5 | public interface MutationStrategy {
6 | 
7 |     void mutate(
8 |             Individual individual
9 |     );
```
- **L7–9** `void mutate(Individual individual)` — **modifies the individual in place** (returns `void`). This is why crossover must hand mutation *copies*, never shared strokes.

**Why interfaces?** `EvolutionEngine` depends only on these three types, so any operator can be swapped without touching the engine — essential for experimenting (e.g. one-point vs spatial crossover). It is the **Strategy design pattern**.

---

# 2. `TournamentSelection.java` (51 lines)

```java
// evolution/TournamentSelection.java  (lines 1-51)
 1 | package src.evolution;
 2 | 
 3 | import java.util.Random;
 4 | 
 5 | import src.model.Individual;
 6 | import src.model.Population;
 7 | import src.evolution.SelectionStrategy;
 8 | 
 9 | public class TournamentSelection implements SelectionStrategy {
10 | 
11 |     private Random random;
12 | 
13 |     private int tournamentSize;
14 | 
15 |     public TournamentSelection(
16 |             int tournamentSize,
17 |             Random random
18 |     ) {
19 |         this.tournamentSize = tournamentSize;
20 |         this.random = random;
21 |     }
22 | 
23 |     @Override
24 |     public Individual select(Population population) {
25 | 
26 |         Individual best = null;
27 | 
28 |         for (int i = 0;
29 |                 i < tournamentSize;
30 |                 i++) {
31 | 
32 |             int index =
33 |                     random.nextInt(
34 |                             population.getSize()
35 |                     );
36 | 
37 |             Individual candidate =
38 |                     population
39 |                             .getIndividuals()
40 |                             .get(index);
41 | 
42 |             if (best == null
43 |                     || candidate.getFitness()
44 |                     < best.getFitness()) {
45 | 
46 |                 best = candidate;
47 |             }
48 |         }
49 | 
50 |         return best;
51 |     }
```
- **L7** (redundant) import of `SelectionStrategy`; it's in the same package so the import isn't needed. Harmless.
- **L9** implements `SelectionStrategy`.
- **L11** `Random random` — injected RNG. **L13** `tournamentSize` — *k*. **L15–21** constructor stores both. (`EvolutionRunner` uses `k = 3`.)
- **L23–24** `select(population)`.
- **L26** `best = null` — "no champion yet".
- **L28–48** Repeat *k* times:
  - **L32–35** `index = random.nextInt(population.getSize())` — a random position 0…N−1. **Sampling is with replacement**: the same individual could be drawn twice in one tournament.
  - **L37–40** get that individual.
  - **L42–46** if there's no champion yet **or** the challenger's fitness is **strictly lower** (`<`) → it becomes the champion. **Lower fitness = better** because fitness is an error. On a tie the earlier champion is kept.
- **L50** return the winner.

**Algorithm in words:** *pick k at random, return the best of them.*

**Selection-pressure numbers (N = 20, k = 3):** the best individual wins a tournament with probability `1 − (19/20)³ ≈ 14.3 %`; the worst with `(1/20)³ ≈ 0.0125 %`; an average-ranked individual somewhere in between. So: fitter = more likely, but *everyone* has a chance → diversity is preserved.

**Why tournament?** Comparison-only (robust to fitness scale — which here changes per stage), O(k), parallel-safe (reads only), single tunable pressure parameter. See `03_…` A6.

**Thread safety:** `select` only *reads* the population and the fitness values; `Random` methods are thread-safe. So it can be called from the parallel child-creation stream.

---

# 3. `OnePointCrossover.java` (73 lines) — the first/baseline crossover (unused now)

```java
// evolution/OnePointCrossover.java  (lines 1-44)
 1 | package src.evolution;
 2 | 
 3 | import java.util.Random;
 4 | 
 5 | import src.model.BrushStroke;
 6 | import src.model.Individual;
 7 | 
 8 | public class OnePointCrossover implements CrossoverStrategy {
 9 | 
10 |     private Random random;
11 | 
12 |     public OnePointCrossover(Random random) {
13 |         this.random = random;
14 |     }
15 | 
16 |     @Override
17 |     public Individual crossover(Individual parent1, Individual parent2) {
18 | 
19 |         Individual child = new Individual();
20 | 
21 |         int size1 = parent1.getStrokeCount();
22 | 
23 |         int size2 = parent2.getStrokeCount();
24 | 
25 |         /*
26 |          * Use the smaller parent's size
27 |          * so that both parents have enough
28 |          * strokes for the crossover.
29 |          */
30 |         int crossoverSize = Math.min(size1, size2);
31 | 
32 |         /*
33 |          * If there aren't enough strokes
34 |          * for crossover, return a copy of
35 |          * parent 1.
36 |          */
37 |         if (crossoverSize < 2) {
38 | 
39 |             for (BrushStroke stroke : parent1.getStrokes()) {
40 |                 child.addStroke(stroke);
41 |             }
42 | 
43 |             return child;
44 |         }
```
- **L10–14** holds an RNG.
- **L19** `child = new Individual()` — empty.
- **L21–23** parent stroke counts.
- **L25–30** `crossoverSize = min(size1, size2)` — the smaller parent's size, so index `i` exists in both parents.
- **L32–44** If fewer than 2 strokes, copy parent 1's strokes into the child and return. **Note:** `child.addStroke(stroke)` here adds the *same stroke objects* (no `copy()`), so the child would share objects with parent 1 — a latent aliasing bug (harmless in practice because this path never happens with ≥ 20 strokes, and the class is unused).

```java
// evolution/OnePointCrossover.java  (lines 46-73)
46 |         /*
47 |          * Select a random crossover point.
48 |          *
49 |          * Example:
50 |          *
51 |          * 20 strokes
52 |          * crossover point = 8
53 |          */
54 |         int crossoverPoint = 1 + random.nextInt(crossoverSize - 1);
55 | 
56 |         /*
57 |          * Take the first part from parent 1.
58 |          */
59 |         for (int i = 0; i < crossoverPoint;  i++) {
60 | 
61 |             child.addStroke(parent1.getStrokes().get(i).copy());
62 |         }
63 | 
64 |         /*
65 |          * Take the second part from parent 2.
66 |          */
67 |         for (int i = crossoverPoint; i < crossoverSize; i++) {
68 | 
69 |             child.addStroke(parent2.getStrokes().get(i).copy());
70 |         }
71 | 
72 |         return child;
73 |     }
```
- **L54** `crossoverPoint = 1 + random.nextInt(crossoverSize − 1)` — a cut position in `[1, crossoverSize−1]` (never 0 or the end, so both parents contribute).
- **L59–62** child takes strokes `0 … cut−1` from parent 1 (copied with `copy()`).
- **L67–70** child takes strokes `cut … crossoverSize−1` from parent 2.
- Strokes of the longer parent beyond `crossoverSize` are discarded.

**Why replaced:** *stroke index has no spatial meaning*, so splicing by index mixes unrelated marks. See next section.

---

# 4. `SpatialCrossover.java` (90 lines) — the crossover actually used

```java
// evolution/SpatialCrossover.java  (lines 1-59)
 1 | package src.evolution;
 2 | 
 3 | import java.util.Random;
 4 | 
 5 | import src.model.BrushStroke;
 6 | import src.model.Individual;
 7 | 
 8 | /**
 9 |  * Splits the canvas along a random line and takes each parent's
10 |  * strokes from one side. Index-based crossover recombines
11 |  * unrelated marks in unrelated places, since stroke index has
12 |  * no spatial meaning; this preserves genuinely meaningful
13 |  * building blocks, since fitness itself is spatially
14 |  * decomposable.
15 |  */
16 | public class SpatialCrossover implements CrossoverStrategy {
17 | 
18 |     private final Random random;
19 |     private final double canvasWidth;
20 |     private final double canvasHeight;
21 | 
22 |     public SpatialCrossover(
23 |             double canvasWidth,
24 |             double canvasHeight,
25 |             Random random
26 |     ) {
27 |         this.canvasWidth = canvasWidth;
28 |         this.canvasHeight = canvasHeight;
29 |         this.random = random;
30 |     }
31 | 
32 |     @Override
33 |     public Individual crossover(Individual parent1, Individual parent2) {
34 | 
35 |         double theta = random.nextDouble() * Math.PI * 2;
36 | 
37 |         double nx = Math.cos(theta);
38 |         double ny = Math.sin(theta);
39 | 
40 |         double offset = randomOffset(nx, ny);
41 | 
42 |         Individual child = new Individual();
43 | 
44 |         for (BrushStroke stroke : parent1.getStrokes()) {
45 | 
46 |             if (project(stroke, nx, ny) < offset) {
47 |                 child.addStroke(stroke.copy());
48 |             }
49 |         }
50 | 
51 |         for (BrushStroke stroke : parent2.getStrokes()) {
52 | 
53 |             if (project(stroke, nx, ny) >= offset) {
54 |                 child.addStroke(stroke.copy());
55 |             }
56 |         }
57 | 
58 |         return child;
59 |     }
```
- **L8–15 Javadoc (memorise):** "Splits the canvas along a random line and takes each parent's strokes from one side. Index-based crossover recombines unrelated marks in unrelated places, since stroke index has no spatial meaning; this preserves genuinely meaningful building blocks, since fitness itself is spatially decomposable."
- **L18–20** `final random, canvasWidth, canvasHeight`. **L22–30** constructor.
- **L35** `theta = random.nextDouble() × 2π` — a uniformly random **direction** for the line's normal.
- **L37–38** `(nx, ny) = (cos θ, sin θ)` — the **unit normal** of the dividing line.
- **L40** `offset = randomOffset(nx, ny)` — where along that normal the line sits.
- **L42** empty child.
- **L44–49** For each stroke of **parent 1**: if `project(stroke) < offset` (stroke is on the "negative" side) → add a **copy**.
- **L51–56** For each stroke of **parent 2**: if `project(stroke) ≥ offset` ("positive" side) → add a **copy**.
- **L58** return the child.

**The geometry:** the line is the set of points `p` with `p·n = offset`. A stroke at (x, y) has "signed position" `x·nx + y·ny` (a dot product = the coordinate along `n`). Strokes with a smaller value are on one side, larger on the other. Using `<` for parent 1 and `≥` for parent 2 means the two ranges **partition** the plane exactly (no stroke position is used twice or missed).

```java
// evolution/SpatialCrossover.java  (lines 61-90)
61 |     private double project(BrushStroke stroke, double nx, double ny) {
62 |         return stroke.getX() * nx + stroke.getY() * ny;
63 |     }
64 | 
65 |     /**
66 |      * Picks a random offset guaranteed to actually cross the
67 |      * canvas, by bounding it to the projections of the four
68 |      * corners.
69 |      */
70 |     private double randomOffset(double nx, double ny) {
71 | 
72 |         double[] cornersX = { 0, canvasWidth, 0, canvasWidth };
73 |         double[] cornersY = { 0, 0, canvasHeight, canvasHeight };
74 | 
75 |         double min = Double.MAX_VALUE;
76 |         double max = -Double.MAX_VALUE;
77 | 
78 |         for (int i = 0; i < 4; i++) {
79 | 
80 |             double proj =
81 |                     cornersX[i] * nx
82 |                     + cornersY[i] * ny;
83 | 
84 |             min = Math.min(min, proj);
85 |             max = Math.max(max, proj);
86 |         }
87 | 
88 |         return min + random.nextDouble() * (max - min);
89 |     }
90 | }
```
- **L61–63 `project`** — dot product `x·nx + y·ny`.
- **L65–69 Javadoc** — "Picks a random offset guaranteed to actually cross the canvas, by bounding it to the projections of the four corners."
- **L72–73** corner coordinates `(0,0), (W,0), (0,H), (W,H)`.
- **L75–76** `min = +∞`, `max = −∞` (`Double.MAX_VALUE` / `−Double.MAX_VALUE`).
- **L78–86** project each corner onto `n` and track min and max. The canvas (a convex rectangle) projects onto the interval `[min, max]`.
- **L88** `offset = min + U × (max − min)` — uniform inside that interval, so the line **always cuts through the canvas** (a random offset could otherwise miss it and make the child a copy of one parent).

**Properties to state:**
- The child inherits **parent 1's work on one region and parent 2's on the other** — recombining *regions*, i.e. genuine building blocks.
- The child's **stroke count is not fixed** (it's however many strokes land on each side), so the genome length varies.
- Strokes are copied, so parents are untouched.
- Paint order in the child: parent 1's strokes (in their original relative order) come first, then parent 2's. Since the two sets are in different regions this barely matters except near the boundary (long strokes can straddle the line).

---

# 5. `RandomMutation.java` (396 lines)

## 5.1 Constants and fields

```java
// evolution/RandomMutation.java  (lines 1-69)
 1 | package src.evolution;
 2 | 
 3 | import java.util.Random;
 4 | 
 5 | import javafx.scene.paint.Color;
 6 | 
 7 | import src.image.TargetImageSampler;
 8 | import src.model.Brush;
 9 | import src.model.BrushStroke;
10 | import src.model.Individual;
11 | import src.model.InitMode;
12 | import src.model.StrokeFactory;
13 | 
14 | public class RandomMutation
15 |         implements MutationStrategy {
16 | 
17 |     private static final int MIN_STROKE_COUNT = 20;
18 |     private static final double MAX_ABS_CURVATURE = 0.9;
19 | 
20 |     private Random random;
21 | 
22 |     private double mutationRate;
23 | 
24 |     /**
25 |      * Chance, per mutate() call, of one structural change
26 |      * (add/delete/reorder a stroke) happening to the individual.
27 |      */
28 |     private double structuralMutationRate;
29 | 
30 |     /**
31 |      * Multiplies every parametric mutation's Gaussian sigma
32 |      * (position/angle/length/colour/opacity). EvolutionRunner
33 |      * decays this over time for finer creep as a stage refines,
34 |      * and boosts it back up on stagnation for a bigger kick.
35 |      */
36 |     private double mutationSigmaScale;
37 | 
38 |     private double canvasWidth;
39 |     private double canvasHeight;
40 | 
41 |     private TargetImageSampler targetSampler;
42 |     private Brush brush;
43 |     private InitMode initMode;
44 | 
45 |     public RandomMutation(
46 |             double mutationRate,
47 |             double structuralMutationRate,
48 |             double mutationSigmaScale,
49 |             double canvasWidth,
50 |             double canvasHeight,
51 |             TargetImageSampler targetSampler,
52 |             Brush brush,
53 |             Random random,
54 |             InitMode initMode
55 |     ) {
56 | 
57 |         this.random = random;
58 | 
59 |         this.mutationRate = mutationRate;
60 |         this.structuralMutationRate = structuralMutationRate;
61 |         this.mutationSigmaScale = mutationSigmaScale;
62 | 
63 |         this.canvasWidth = canvasWidth;
64 |         this.canvasHeight = canvasHeight;
65 | 
66 |         this.targetSampler = targetSampler;
67 |         this.brush = brush;
68 |         this.initMode = initMode;
69 |     }
```
- **L17** `MIN_STROKE_COUNT = 20` — deletion never takes an individual below 20 strokes.
- **L18** `MAX_ABS_CURVATURE = 0.9` — curvature clamp.
- **L22** `mutationRate` — probability *per stroke* that it gets a parametric mutation.
- **L24–28** `structuralMutationRate` — probability *per individual* that one structural change happens.
- **L30–36** `mutationSigmaScale` — a multiplier on **every** Gaussian σ. The runner decays it for finer creep and boosts it on stagnation.
- **L38–39** canvas size (for clamping positions). **L41–43** `targetSampler`, `brush`, `initMode` (needed for the add-stroke operator and for angle/colour re-anchoring).
- **L45–69** constructor stores everything.

```java
// evolution/RandomMutation.java  (lines 71-86)
71 |     /**
72 |      * Lets EvolutionRunner's per-generation adaptive control push
73 |      * updated rates/sigma into an already-constructed instance,
74 |      * instead of only being able to set them once at construction.
75 |      */
76 |     public void setMutationRate(double mutationRate) {
77 |         this.mutationRate = mutationRate;
78 |     }
79 | 
80 |     public void setStructuralMutationRate(double structuralMutationRate) {
81 |         this.structuralMutationRate = structuralMutationRate;
82 |     }
83 | 
84 |     public void setMutationSigmaScale(double mutationSigmaScale) {
85 |         this.mutationSigmaScale = mutationSigmaScale;
86 |     }
```
- **L76–86** Three setters. Javadoc: they let `EvolutionRunner`'s **per-generation adaptive control** push new rates into an *already-constructed* instance.

## 5.2 `mutate` — the dispatcher

```java
// evolution/RandomMutation.java  (lines 88-145)
 88 |     @Override
 89 |     public void mutate(
 90 |             Individual individual
 91 |     ) {
 92 | 
 93 |         for (BrushStroke stroke :
 94 |                 individual.getStrokes()) {
 95 | 
 96 |             /*
 97 |              * Decide whether this stroke mutates.
 98 |              */
 99 |             if (random.nextDouble()
100 |                     > mutationRate) {
101 | 
102 |                 continue;
103 |             }
104 | 
105 |             /*
106 |              * Randomly choose what property
107 |              * of the stroke to mutate.
108 |              */
109 |             int mutationType =
110 |                     random.nextInt(7);
111 | 
112 |             switch (mutationType) {
113 | 
114 |                 case 0:
115 |                     mutatePosition(stroke);
116 |                     break;
117 | 
118 |                 case 1:
119 |                     mutateAngle(stroke);
120 |                     break;
121 | 
122 |                 case 2:
123 |                     mutateLength(stroke);
124 |                     break;
125 | 
126 |                 case 3:
127 |                     mutateColor(stroke);
128 |                     break;
129 | 
130 |                 case 4:
131 |                     mutateOpacity(stroke);
132 |                     break;
133 | 
134 |                 case 5:
135 |                     mutateSeed(stroke);
136 |                     break;
137 | 
138 |                 case 6:
139 |                     mutateCurvature(stroke);
140 |                     break;
141 |             }
142 |         }
143 | 
144 |         mutateStructure(individual);
145 |     }
```
- **L93–94** loop over every stroke of the individual.
- **L99–103** `if (random.nextDouble() > mutationRate) continue;` — with probability `1 − rate` skip this stroke; so each stroke mutates with probability **= rate** (baseline 0.10 → ≈ 10 % of the strokes per child, i.e. ≈ 10–20 strokes).
- **L109–110** `mutationType = random.nextInt(7)` — one of 7 operators, uniformly.
- **L112–141** `switch`: 0 position, 1 angle, 2 length, 3 colour, 4 opacity, 5 seed, 6 curvature. Each `case` ends with `break` (otherwise Java would "fall through" into the next case).
- **L144** after the stroke loop: `mutateStructure(individual)`. It is *after* the loop so the list isn't structurally modified while being iterated (that would throw `ConcurrentModificationException`).

**Why only one operator per selected stroke?** Keeps each mutation a small, attributable change (like a minimal step in a neighbourhood search) rather than rewriting everything.

## 5.3 Structural mutation

```java
// evolution/RandomMutation.java  (lines 147-209)
147 |     /**
148 |      * Stroke count and paint order are evolvable too: a stroke
149 |      * can be added or removed, and any two strokes can swap
150 |      * paint order. These are the moves parametric mutation
151 |      * (position/angle/length/colour/opacity) cannot make, since
152 |      * they change the shape of the genome rather than a value
153 |      * within it.
154 |      */
155 |     private void mutateStructure(Individual individual) {
156 | 
157 |         if (random.nextDouble() > structuralMutationRate) {
158 |             return;
159 |         }
160 | 
161 |         int strokeCount = individual.getStrokeCount();
162 | 
163 |         int operation = random.nextInt(3);
164 | 
165 |         switch (operation) {
166 | 
167 |             case 0: {
168 |                 BrushStroke newStroke =
169 |                         StrokeFactory.createRandomStroke(
170 |                                 brush,
171 |                                 canvasWidth,
172 |                                 canvasHeight,
173 |                                 targetSampler,
174 |                                 20,
175 |                                 120,
176 |                                 random,
177 |                                 initMode
178 |                         );
179 | 
180 |                 individual.insertStroke(
181 |                         random.nextInt(strokeCount + 1),
182 |                         newStroke
183 |                 );
184 | 
185 |                 break;
186 |             }
187 | 
188 |             case 1: {
189 |                 if (strokeCount > MIN_STROKE_COUNT) {
190 |                     individual.removeStroke(
191 |                             random.nextInt(strokeCount)
192 |                     );
193 |                 }
194 | 
195 |                 break;
196 |             }
197 | 
198 |             case 2: {
199 |                 if (strokeCount >= 2) {
200 |                     int indexA = random.nextInt(strokeCount);
201 |                     int indexB = random.nextInt(strokeCount);
202 | 
203 |                     individual.swapStrokes(indexA, indexB);
204 |                 }
205 | 
206 |                 break;
207 |             }
208 |         }
209 |     }
```
- **L147–154 Javadoc:** stroke count and paint order are evolvable — "the moves parametric mutation cannot make, since they change the shape of the genome rather than a value within it."
- **L157–159** with probability `1 − structuralRate`, do nothing and return.
- **L161** current stroke count; **L163** `operation = nextInt(3)`.
- **Case 0 — add (L167–186):** make a new stroke via the **shared** `StrokeFactory.createRandomStroke(...)` with length range **20–120** (hard-coded) and the run's `initMode` (so informed/random stays consistent), then `insertStroke` at a random index `0 … strokeCount` (inclusive of the end, so it can also go on top).
  - Braces `{ … }` after `case 0:` give a local scope for `newStroke`.
- **Case 1 — delete (L188–196):** only if `strokeCount > MIN_STROKE_COUNT`; remove a random stroke.
- **Case 2 — swap (L198–207):** needs ≥ 2 strokes; pick two random indices (could coincide, then it's a no-op) and swap — changes **paint order**.

> **Honest note:** the add-stroke length range (20–120) ignores the current stage; in late stages strokes are tiny (max ≈ 10 px) so a newly added stroke is much larger than the rest. Also adding strokes lets the count grow beyond the stage's nominal count.

## 5.4 The seven parametric mutations

```java
// evolution/RandomMutation.java  (lines 211-246)
211 |     private void mutatePosition(
212 |             BrushStroke stroke
213 |     ) {
214 | 
215 |         double newX =
216 |                 stroke.getX()
217 |                 + random.nextGaussian() * 20 * mutationSigmaScale;
218 | 
219 |         double newY =
220 |                 stroke.getY()
221 |                 + random.nextGaussian() * 20 * mutationSigmaScale;
222 | 
223 |         /*
224 |          * Keep stroke inside canvas.
225 |          */
226 |         newX =
227 |                 Math.max(
228 |                         0,
229 |                         Math.min(
230 |                                 canvasWidth,
231 |                                 newX
232 |                         )
233 |                 );
234 | 
235 |         newY =
236 |                 Math.max(
237 |                         0,
238 |                         Math.min(
239 |                                 canvasHeight,
240 |                                 newY
241 |                         )
242 |                 );
243 | 
244 |         stroke.setX(newX);
245 |         stroke.setY(newY);
246 |     }
```
**Position (L211–246)**
- **L215–217** `newX = x + N(0,1) × 20 × sigmaScale` — Gaussian step of σ = 20 px (× scale). **L219–221** same for y.
- **L226–242** clamp into `[0, canvasWidth]` / `[0, canvasHeight]` — keeps strokes on the canvas.
- **L244–245** write back.

```java
// evolution/RandomMutation.java  (lines 248-291)
248 |     /**
249 |      * Re-anchors to the target's local edge/flow direction at the
250 |      * stroke's current position rather than drifting the existing
251 |      * angle, mirroring mutateColor. Strokes are born with a fully
252 |      * random angle (see StrokeFactory), so without this anchor
253 |      * they'd have to find the right orientation via a slow,
254 |      * undirected Gaussian walk.
255 |      */
256 |     private void mutateAngle(
257 |             BrushStroke stroke
258 |     ) {
259 | 
260 |         double targetAngle =
261 |                 targetSampler.sampleFlowAngleDegrees(
262 |                         stroke.getX(),
263 |                         stroke.getY()
264 |                 );
265 | 
266 |         double newAngle =
267 |                 targetAngle
268 |                 + random.nextGaussian() * 15 * mutationSigmaScale;
269 | 
270 |         stroke.setAngle(newAngle);
271 |     }
272 | 
273 |     private void mutateLength(
274 |             BrushStroke stroke
275 |     ) {
276 | 
277 |         double newLength =
278 |                 stroke.getLength()
279 |                 + random.nextGaussian() * 15 * mutationSigmaScale;
280 | 
281 |         newLength =
282 |                 Math.max(
283 |                         5,
284 |                         Math.min(
285 |                                 200,
286 |                                 newLength
287 |                         )
288 |                 );
289 | 
290 |         stroke.setLength(newLength);
291 |     }
```
**Angle (L248–271) — guided mutation**
- **L260–264** look up the target's **flow angle at the stroke's current position**.
- **L266–268** `newAngle = flowAngle + N(0,1) × 15 × scale` — **re-anchor** rather than perturb the old angle (Javadoc: otherwise strokes "have to find the right orientation via a slow, undirected Gaussian walk").
- **L270** set it.

**Length (L273–291)**
- **L277–279** `newLength = length + N × 15 × scale`.
- **L281–288** clamp to **[5, 200]**.

```java
// evolution/RandomMutation.java  (lines 293-352)
293 |     /**
294 |      * Re-samples the target's colour at the stroke's current
295 |      * position rather than drifting the existing colour, so
296 |      * mutation stays anchored to what the target actually looks
297 |      * like there instead of doing a blind random walk.
298 |      */
299 |     private void mutateColor(
300 |             BrushStroke stroke
301 |     ) {
302 | 
303 |         Color targetColor =
304 |                 targetSampler.sampleColor(
305 |                         stroke.getX(),
306 |                         stroke.getY()
307 |                 );
308 | 
309 |         double red =
310 |                 clamp(
311 |                         targetColor.getRed()
312 |                         + random.nextGaussian() * 0.05 * mutationSigmaScale
313 |                 );
314 | 
315 |         double green =
316 |                 clamp(
317 |                         targetColor.getGreen()
318 |                         + random.nextGaussian() * 0.05 * mutationSigmaScale
319 |                 );
320 | 
321 |         double blue =
322 |                 clamp(
323 |                         targetColor.getBlue()
324 |                         + random.nextGaussian() * 0.05 * mutationSigmaScale
325 |                 );
326 | 
327 |         stroke.setColor(
328 |                 Color.color(
329 |                         red,
330 |                         green,
331 |                         blue
332 |                 )
333 |         );
334 |     }
335 | 
336 |     private void mutateOpacity(
337 |             BrushStroke stroke
338 |     ) {
339 | 
340 |         double newOpacity =
341 |                 stroke.getOpacity()
342 |                 + random.nextGaussian() * 0.05 * mutationSigmaScale;
343 | 
344 |         /*
345 |          * Capped low so strokes keep mixing rather than any
346 |          * single stroke overwriting everything beneath it.
347 |          */
348 |         newOpacity =
349 |                 clamp(newOpacity, 0.0, 0.4);
350 | 
351 |         stroke.setOpacity(newOpacity);
352 |     }
```
**Colour (L293–334) — guided mutation**
- **L303–306** sample the target colour at the stroke's position.
- **L309–325** each channel = target channel + `N × 0.05 × scale`, **clamped** to [0,1] with the 1-argument `clamp`.
- **L327–333** `Color.color(red, green, blue)`.
- Javadoc: "stays anchored to what the target actually looks like there instead of doing a blind random walk."

**Opacity (L336–352)**
- **L340–342** `+ N × 0.05 × scale`; **L348–349** `clamp(…, 0.0, 0.4)` — "Capped low so strokes keep mixing rather than any single stroke overwriting everything beneath it."

```java
// evolution/RandomMutation.java  (lines 354-396)
354 |     /**
355 |      * Gaussian creep on how much the stroke bows away from
356 |      * straight (see BrushStroke.curvature). Clamped well short of
357 |      * a full loop so strokes stay recognisably brush-like.
358 |      */
359 |     private void mutateCurvature(BrushStroke stroke) {
360 | 
361 |         double newCurvature =
362 |                 stroke.getCurvature()
363 |                 + random.nextGaussian() * 0.15 * mutationSigmaScale;
364 | 
365 |         newCurvature = clamp(newCurvature, -MAX_ABS_CURVATURE, MAX_ABS_CURVATURE);
366 | 
367 |         stroke.setCurvature(newCurvature);
368 |     }
369 | 
370 |     /**
371 |      * Reassigns the bristle-jitter seed to a fresh random value,
372 |      * so evolution can search over bristle textures too (see
373 |      * BrushStroke.seed / BrushRenderer). Unlike the other
374 |      * parametric mutations this isn't a Gaussian creep around the
375 |      * current value: the seed has no meaningful "nearby" value, so
376 |      * mutating it is a full re-roll, not scaled by
377 |      * mutationSigmaScale.
378 |      */
379 |     private void mutateSeed(BrushStroke stroke) {
380 |         stroke.setSeed(random.nextInt());
381 |     }
382 | 
383 |     private double clamp(double value) {
384 |         return clamp(value, 0.0, 1.0);
385 |     }
386 | 
387 |     private double clamp(double value, double min, double max) {
388 | 
389 |         return Math.max(
390 |                 min,
391 |                 Math.min(
392 |                         max,
393 |                         value
394 |                 )
395 |         );
396 |     }
```
**Curvature (L354–368)** — `+ N × 0.15 × scale`, clamped to ±0.9 ("well short of a full loop so strokes stay recognisably brush-like").

**Seed (L370–381)** — `stroke.setSeed(random.nextInt())`: a **full re-roll**, *not* scaled by sigma. Javadoc: "the seed has no meaningful 'nearby' value, so mutating it is a full re-roll". (Changing a PRNG seed by ±1 gives a completely unrelated sequence, so Gaussian creep would be meaningless.)

**Helpers (L383–396)** — `clamp(v)` = clamp to [0,1]; `clamp(v, min, max)` = `max(min, min(max, v))`. (Method **overloading**.)

---

## Summary table of every operator

| Operator | Level | Probability | Rule | σ / range |
|---|---|---|---|---|
| Selection | population | each parent | best of k=3 random picks | k = 3 |
| Spatial crossover | pair | every child | split by random line | — |
| Position | stroke | rate × 1/7 | Gaussian step, clamp | σ=20 px |
| Angle | stroke | rate × 1/7 | flow angle + Gaussian | σ=15° |
| Length | stroke | rate × 1/7 | Gaussian step, clamp | σ=15, [5,200] |
| Colour | stroke | rate × 1/7 | target colour + Gaussian | σ=0.05 |
| Opacity | stroke | rate × 1/7 | Gaussian step, clamp | σ=0.05, [0,0.4] |
| Seed | stroke | rate × 1/7 | re-roll | — |
| Curvature | stroke | rate × 1/7 | Gaussian step, clamp | σ=0.15, ±0.9 |
| Add stroke | individual | structRate × 1/3 | `StrokeFactory`, random index | length 20–120 |
| Delete stroke | individual | structRate × 1/3 | random, only if > 20 | — |
| Swap order | individual | structRate × 1/3 | swap two random indices | — |

(σ values above are multiplied by `mutationSigmaScale`.) Baseline: rate 0.10, structuralRate 0.15, scale 1.0.

## Likely questions
- *Why Gaussian?* Local refinement with occasional larger moves; standard for real-valued genes.
- *Why do angle and colour re-anchor to the target?* Domain knowledge inside the operator gives faster correction than a blind walk.
- *Why a seed gene?* Texture is part of the look; evolvable but deterministic.
- *What does `mutationSigmaScale` do and who changes it?* Scales all σ; `EvolutionRunner.adaptMutationRates` raises it on stagnation and lets it decay (down to 0.15) while improving.
- *Is mutation applied to the elite?* No — the elite copy is added directly; only the 19 children are mutated.
- *Why structural mutation?* To explore genome *shape* (count, order), which value-mutation cannot change.


---

# 15 — Walkthrough: `evolution/EvolutionEngine.java` (270 lines)

**Role:** the **GA loop for one population**. It knows *how* to run a generation but not *which* operators or fitness it is using (those are injected through interfaces). One `EvolutionEngine` instance = one **stage's** GA (the runner builds a new one per stage).

**Key ideas:** elitism, generational replacement, parallel evaluation, parallel child creation.

---

## 1. Fields and constructors

```java
// evolution/EvolutionEngine.java  (lines 1-46)
 1 | package src.evolution;
 2 | 
 3 | import java.util.List;
 4 | import java.util.stream.Collectors;
 5 | import java.util.stream.IntStream;
 6 | 
 7 | import src.fitness.FitnessFunction;
 8 | import src.model.Individual;
 9 | import src.model.Population;
10 | import src.util.FitnessLogger;
11 | 
12 | public class EvolutionEngine {
13 | 
14 |     private Population population;
15 | 
16 |     private FitnessFunction fitnessFunction;
17 | 
18 |     private SelectionStrategy selectionStrategy;
19 |     private CrossoverStrategy crossoverStrategy;
20 |     private MutationStrategy mutationStrategy;
21 | 
22 |     private int populationSize;
23 | 
24 |     private FitnessLogger logger;
25 |     private String stageLabel;
26 |     private int generationOffset;
27 | 
28 |     public EvolutionEngine(
29 |             Population population,
30 |             FitnessFunction fitnessFunction,
31 |             SelectionStrategy selectionStrategy,
32 |             CrossoverStrategy crossoverStrategy,
33 |             MutationStrategy mutationStrategy
34 |     ) {
35 |         this(
36 |                 population,
37 |                 fitnessFunction,
38 |                 selectionStrategy,
39 |                 crossoverStrategy,
40 |                 mutationStrategy,
41 |                 null,
42 |                 "GA",
43 |                 0
44 |         );
45 |     }
46 | 
```
- **L3–5** imports: `List`, `Collectors` (to gather stream results into a list), `IntStream` (a stream of `int`s).
- **L14** `Population population` — **not final**: replaced each generation.
- **L16** `FitnessFunction fitnessFunction`.
- **L18–20** the three operator strategies (interfaces!).
- **L22** `populationSize` — remembered so every generation has the same size.
- **L24–26** `logger` (nullable), `stageLabel`, `generationOffset` — logging metadata.
- **L28–45** Convenience constructor: no logger, label `"GA"`, offset 0 → calls the full constructor.

```java
// evolution/EvolutionEngine.java  (lines 47-88)
47 |     /**
48 |      * @param logger nullable CSV fitness logger.
49 |      * @param stageLabel identifies this run in the CSV (e.g.
50 |      *        "GA-stage0") when running as one stage of a
51 |      *        layered coarse-to-fine pipeline.
52 |      * @param generationOffset added to the generation number
53 |      *        reported/logged, so a multi-stage run produces one
54 |      *        continuous convergence curve instead of each stage
55 |      *        restarting at generation 1.
56 |      */
57 |     public EvolutionEngine(
58 |             Population population,
59 |             FitnessFunction fitnessFunction,
60 |             SelectionStrategy selectionStrategy,
61 |             CrossoverStrategy crossoverStrategy,
62 |             MutationStrategy mutationStrategy,
63 |             FitnessLogger logger,
64 |             String stageLabel,
65 |             int generationOffset
66 |     ) {
67 | 
68 |         this.population = population;
69 | 
70 |         this.fitnessFunction =
71 |                 fitnessFunction;
72 | 
73 |         this.selectionStrategy =
74 |                 selectionStrategy;
75 | 
76 |         this.crossoverStrategy =
77 |                 crossoverStrategy;
78 | 
79 |         this.mutationStrategy =
80 |                 mutationStrategy;
81 | 
82 |         this.populationSize =
83 |                 population.getSize();
84 | 
85 |         this.logger = logger;
86 |         this.stageLabel = stageLabel;
87 |         this.generationOffset = generationOffset;
88 |     }
```
- **L47–56 Javadoc:** `stageLabel` identifies a run in the CSV (e.g. "GA-stage0"); `generationOffset` "is added to the generation number reported/logged, so a multi-stage run produces one continuous convergence curve instead of each stage restarting at generation 1."
- **L57–88** Full constructor: stores each argument; `populationSize = population.getSize()` (L82).

---

## 2. `evaluatePopulation` — parallel fitness evaluation

```java
// evolution/EvolutionEngine.java  (lines 90-108)
 90 |     /**
 91 |      * Evaluate every individual in the population, in parallel
 92 |      * across CPU cores. Safe because each individual is
 93 |      * independent and PyramidFitness's Java2D rendering path has
 94 |      * no JavaFX Application Thread dependency and no shared
 95 |      * mutable state across evaluations.
 96 |      */
 97 |     public void evaluatePopulation() {
 98 | 
 99 |         population.getIndividuals()
100 |                 .parallelStream()
101 |                 .forEach(individual -> {
102 | 
103 |                     double fitness =
104 |                             fitnessFunction.calculateFitness(individual);
105 | 
106 |                     individual.setFitness(fitness);
107 |                 });
108 |     }
```
- **L90–96 Javadoc:** safe because "each individual is independent and PyramidFitness's Java2D rendering path has no JavaFX Application Thread dependency and no shared mutable state across evaluations."
- **L99** `population.getIndividuals()` → the `ArrayList`.
- **L100** `.parallelStream()` — a stream whose elements are processed by **multiple threads** (the common ForkJoin pool: roughly `cores − 1` workers plus the calling thread).
- **L101–107** `.forEach(individual -> { fitness = fitnessFunction.calculateFitness(individual); individual.setFitness(fitness); })`. Each task computes a score and stores it on its own individual → **no shared write**, hence no lock needed.
- When `forEach` returns, all tasks are complete (a happens-before guarantee), so the fitness values are visible to the calling thread.

**Why parallel here?** Evaluating 20 independent individuals is *embarrassingly parallel*, and fitness is by far the most expensive part of a generation. Near-linear speed-up in cores.

---

## 3. `evolveOneGeneration` — one generation (the most important method)

```java
// evolution/EvolutionEngine.java  (lines 110-177)
110 |     /**
111 |      * Run one generation of evolution.
112 |      */
113 |     public void evolveOneGeneration() {
114 | 
115 |         // Evaluate current population
116 |         evaluatePopulation();
117 | 
118 |         // Keep the best individual
119 |         Individual best =
120 |                 getBestIndividual();
121 | 
122 |         Individual bestCopy =
123 |                 copyIndividual(best);
124 | 
125 |         Population newPopulation =
126 |                 new Population();
127 | 
128 |         // Elitism:
129 |         // Preserve the best individual
130 |         // unchanged in the next generation.
131 |         newPopulation.addIndividual(
132 |                 bestCopy
133 |         );
134 | 
135 |         // Create the rest of the population in parallel across CPU
136 |         // cores, the same way evaluatePopulation() does. Safe
137 |         // because each task only ever touches its own new child
138 |         // (selection reads the old, unmodified `population`;
139 |         // crossover/mutation only write to the child they just
140 |         // created) and java.util.Random's nextX() methods are
141 |         // internally thread-safe. The one tradeoff: with multiple
142 |         // threads racing to draw from the single shared Random,
143 |         // generation order is no longer deterministic run-to-run
144 |         // even with a fixed seed (evaluatePopulation's parallelism
145 |         // didn't have this effect, since it never consumes Random).
146 |         List<Individual> children =
147 |                 IntStream.range(0, populationSize - 1)
148 |                         .parallel()
149 |                         .mapToObj(i -> {
150 | 
151 |                             Individual parent1 =
152 |                                     selectionStrategy.select(population);
153 | 
154 |                             Individual parent2 =
155 |                                     selectionStrategy.select(population);
156 | 
157 |                             Individual child =
158 |                                     crossoverStrategy.crossover(
159 |                                             parent1, parent2);
160 | 
161 |                             mutationStrategy.mutate(child);
162 | 
163 |                             return child;
164 |                         })
165 |                         .collect(Collectors.toList());
166 | 
167 |         for (Individual child : children) {
168 |             newPopulation.addIndividual(child);
169 |         }
170 | 
171 |         // Replace old population
172 |         population =
173 |                 newPopulation;
174 | 
175 |         // Evaluate the new population
176 |         evaluatePopulation();
177 |     }
```
Step by step:

1. **L116 `evaluatePopulation()`** — score the current population. (After the first generation this is redundant, because step 6 of the previous generation already scored it — a possible optimisation. For the first generation of a stage it *is* needed.)
2. **L119–120** `best = getBestIndividual()` (lowest fitness).
3. **L122–123** `bestCopy = copyIndividual(best)` — a **deep copy**, so the elite in the next generation is independent of the old population object.
4. **L125–126** `newPopulation = new Population()` (empty).
5. **L128–133 — ELITISM:** add `bestCopy` *unchanged* as the first member. It is **not** mutated, so the best-so-far fitness can never get worse.
6. **L135–145 comment:** child creation is also parallel. It is safe because "each task only ever touches its own new child" (selection reads the old population, which is not modified during this stream), and `java.util.Random` is thread-safe. **Trade-off stated in the comment:** with many threads racing on one shared `Random`, results are **no longer deterministic** run-to-run even with a fixed seed.
7. **L146–165 — build 19 children in parallel:**
   - **L147** `IntStream.range(0, populationSize − 1)` — the integers 0…18 (19 values = N − 1, since 1 slot is the elite).
   - **L148** `.parallel()`.
   - **L149** `.mapToObj(i -> { … })` — turns each number into a child:
     - **L151–155** `parent1`, `parent2` = two independent **tournament selections** (the same individual may be chosen twice).
     - **L157–159** `child = crossoverStrategy.crossover(parent1, parent2)`.
     - **L161** `mutationStrategy.mutate(child)` — in place.
     - **L163** return the child.
   - **L165** `.collect(Collectors.toList())` — gather into a `List<Individual>`.
8. **L167–169** add all children to `newPopulation` (sequentially — adding to an `ArrayList` isn't thread-safe, so this is done after the parallel part).
9. **L172–173** `population = newPopulation` — **generational replacement** (the whole population is replaced, except that elitism re-injects the best).
10. **L176** `evaluatePopulation()` — score the new generation so `getBestIndividual()` is meaningful to the caller.

**Algorithm name:** this is a **(μ + λ)-flavoured generational GA with elitism of 1**: population N = 20, 1 elite + 19 offspring.

**Cost per generation:** 2 × 20 = **40 fitness evaluations** (one set redundant, see step 1).

---

## 4. `evolve(n)` — convenience loop with logging

```java
// evolution/EvolutionEngine.java  (lines 179-213)
179 |     /**
180 |      * Run multiple generations.
181 |      */
182 |     public void evolve(
183 |             int generations
184 |     ) {
185 | 
186 |         for (int generation = 0;
187 |                 generation < generations;
188 |                 generation++) {
189 | 
190 |             evolveOneGeneration();
191 | 
192 |             Individual best =
193 |                     getBestIndividual();
194 | 
195 |             int globalGeneration =
196 |                     generationOffset + generation + 1;
197 | 
198 |             System.out.println(
199 |                     "Generation "
200 |                     + globalGeneration
201 |                     + " | Best fitness: "
202 |                     + best.getFitness()
203 |             );
204 | 
205 |             if (logger != null) {
206 |                 logger.log(
207 |                         stageLabel,
208 |                         globalGeneration,
209 |                         best.getFitness()
210 |                 );
211 |             }
212 |         }
213 |     }
```
- **L182–184** `evolve(int generations)`.
- **L186–190** loop calling `evolveOneGeneration()`.
- **L192–193** `best`.
- **L195–196** `globalGeneration = generationOffset + generation + 1` — continuous numbering across stages.
- **L198–203** print "Generation N | Best fitness: F".
- **L205–211** if a logger exists, write a CSV row `(stageLabel, globalGeneration, bestFitness)`.

> Note: `EvolutionRunner` does **not** call `evolve(n)`; it calls `evolveOneGeneration()` directly (one step at a time, so the UI can refresh) and does its own printing and logging. `evolve` is the simple "run to completion" API.

---

## 5. Best individual, accessors, copy

```java
// evolution/EvolutionEngine.java  (lines 215-270)
215 |     /**
216 |      * Return the best individual.
217 |      *
218 |      * Lower fitness is better because
219 |      * PixelFitness currently returns error.
220 |      */
221 |     public Individual getBestIndividual() {
222 | 
223 |         Individual best = null;
224 | 
225 |         for (Individual individual :
226 |                 population.getIndividuals()) {
227 | 
228 |             if (best == null
229 |                     || individual.getFitness()
230 |                     < best.getFitness()) {
231 | 
232 |                 best = individual;
233 |             }
234 |         }
235 | 
236 |         return best;
237 |     }
238 | 
239 |     /**
240 |      * Get the current population.
241 |      */
242 |     public Population getPopulation() {
243 | 
244 |         return population;
245 |     }
246 | 
247 |     /**
248 |      * Make a copy of an individual.
249 |      */
250 |     private Individual copyIndividual(
251 |             Individual original
252 |     ) {
253 | 
254 |         Individual copy =
255 |                 new Individual();
256 | 
257 |         for (var stroke :
258 |                 original.getStrokes()) {
259 | 
260 |             copy.addStroke(
261 |                     stroke.copy()
262 |             );
263 |         }
264 | 
265 |         copy.setFitness(
266 |                 original.getFitness()
267 |         );
268 | 
269 |         return copy;
270 |     }
```
- **L221–237 `getBestIndividual`** — a **linear scan** for the minimum fitness (O(N)). The Javadoc: "Lower fitness is better because PixelFitness currently returns error." (The comment still mentions `PixelFitness`; the same applies to `PyramidFitness`.) `best == null ||` handles the first element.
- **L242–245** `getPopulation()`.
- **L250–270 `copyIndividual`** — new `Individual`, then for each stroke `copy.addStroke(stroke.copy())` (L260–262), then copy the fitness (L265–267) so the elite doesn't have to be re-scored to be compared. `var stroke` (L257) uses Java's local-variable type inference.

---

## Why this design?

| Choice | Reason |
|---|---|
| Strategy interfaces for fitness/selection/crossover/mutation | Swap algorithms without touching the loop |
| Elitism = 1 | Guarantee monotone best fitness within a stage |
| Full generational replacement | Simple, standard GA; with elitism no regression |
| Parallel evaluation | Fitness dominates run time; individuals independent |
| Parallel children | Selection/crossover/mutation are cheap individually but the 19 children are independent |
| `population` replaced, not mutated | The old population is read-only during child creation → race-free |

## Likely questions
- *Where is elitism?* L119–133.
- *Is it safe to share one `Random` across threads?* Yes for correctness (`Random` uses atomic compare-and-set), but it's a contention point and destroys exact reproducibility.
- *What is the stopping criterion of the engine?* None — the engine just runs the generations it is told to; the runner decides when to stop/advance stage.
- *Why 19 children?* N − 1 (one slot for the elite).
- *Is the elite re-evaluated?* Yes in the final `evaluatePopulation()` (it is part of the population) — a small redundancy.
- *Why does this method mutate `population` (a field) from a parallel context?* It doesn't: the field is assigned only on the calling thread after the parallel stream has finished.


---

# 16 — Walkthrough: `app/EvolutionRunner.java` (531 lines)

**Role:** the **controller / orchestrator** of the whole run. It sits *above* `EvolutionEngine`:

| Level | Class | Scope |
|---|---|---|
| Whole run | **`EvolutionRunner`** | stages, background freezing, mutation-rate adaptation, stopping rule, logging |
| One stage | `EvolutionEngine` | 20 generations of a GA on one population |
| One generation | `EvolutionEngine.evolveOneGeneration()` | select → crossover → mutate → evaluate |

This is the file where all the **strategy ideas** of the project meet: coarse-to-fine stages, frozen backgrounds, pyramid-level schedule, adaptive mutation, stepped execution.

---

## 1. Class Javadoc — read it as the project's summary

```java
// app/EvolutionRunner.java  (lines 24-50)
24 | /**
25 |  * Orchestrates the evolution pipeline one small step at a time
26 |  * (one GA generation) so a caller on the JavaFX Application
27 |  * Thread can render a live preview between steps instead of
28 |  * blocking until completion.
29 |  *
30 |  * Layered coarse-to-fine GA stages: each stage evolves a small
31 |  * batch of strokes (large strokes first, shrinking in later
32 |  * stages), then the stage's best individual is flattened into a
33 |  * frozen background image that the next stage paints on top of.
34 |  * This keeps each stage's search space small and constant
35 |  * regardless of how many total strokes have accumulated, at the
36 |  * cost of being unable to revisit an earlier stage's mistakes.
37 |  *
38 |  * There is no stroke, generation, stage, or time budget: after
39 |  * the initial ramp defined by STAGE_STROKE_COUNTS/STAGE_MIN_LENGTH/
40 |  * STAGE_MAX_LENGTH, more stages keep being added indefinitely
41 |  * (with progressively finer strokes). The only thing that stops
42 |  * the run is the best individual's fitness reaching
43 |  * PERFECT_FITNESS_EPSILON (an exact, or floating-point-exact,
44 |  * pixel match to the target). In practice, for a photographic
45 |  * target rendered with brush strokes, that is effectively
46 |  * unreachable, so a run may simply continue until interrupted.
47 |  *
48 |  * Logs fitness-per-generation to a CSV for convergence plots.
49 |  */
50 | public class EvolutionRunner {
```
- **L24–29** "Orchestrates the evolution pipeline one small step at a time (one GA generation) so a caller on the JavaFX Application Thread can render a live preview between steps instead of blocking until completion."
- **L30–37** Layered coarse-to-fine GA stages: each stage evolves a small batch of strokes, then the stage's best is **flattened into a frozen background image** that the next stage paints on top of. Benefit: constant small search space. Cost: "unable to revisit an earlier stage's mistakes."
- **L38–47** **No budget**: stages continue indefinitely with finer strokes; the only stop is `PERFECT_FITNESS_EPSILON` — "in practice … effectively unreachable, so a run may simply continue until interrupted."
- **L48** Logs fitness per generation to CSV.

---

## 2. Constants (every number has a reason)

```java
// app/EvolutionRunner.java  (lines 52-94)
52 |     private static final long SEED = 42L;
53 | 
54 |     private static final int POPULATION_SIZE = 20;
55 | 
56 |     /**
57 |      * Strokes are now born with a fully random angle/colour (see
58 |      * StrokeFactory) and only self-correct via mutation
59 |      * (mutateAngle/mutateColor re-anchor to the target), which
60 |      * touches a random subset of strokes per generation rather
61 |      * than fixing them all at once. 8 generations wasn't enough
62 |      * of a window for that correction to catch up before a stage
63 |      * freezes its strokes permanently, so fitness was regressing
64 |      * stage over stage instead of converging. Raised so freshly
65 |      * random-born strokes get more chances to snap toward the
66 |      * target before being locked in.
67 |      */
68 |     private static final int GENERATIONS_PER_STAGE = 20;
69 | 
70 |     // Coarse-to-fine: fewer, larger strokes first; more, smaller
71 |     // strokes in later stages. Stages beyond this array keep
72 |     // using the same stroke count while shrinking the stroke
73 |     // length further (see minLengthForStage/maxLengthForStage),
74 |     // so refinement can continue indefinitely instead of stopping
75 |     // at a fixed stroke budget.
76 |     private static final int[] STAGE_STROKE_COUNTS = { 100, 150, 200 };
77 |     private static final double[] STAGE_MIN_LENGTH = { 80, 40, 15 };
78 |     private static final double[] STAGE_MAX_LENGTH = { 220, 120, 60 };
79 | 
80 |     private static final double STAGE_LENGTH_SHRINK_FACTOR = 1.4;
81 |     private static final double MIN_STROKE_LENGTH_FLOOR = 4;
82 |     private static final double MAX_STROKE_LENGTH_FLOOR = 10;
83 | 
84 |     /**
85 |      * Minimum pyramid level (see PyramidFitness) compared during
86 |      * each of the initial ramp's stages: 0 = full resolution,
87 |      * higher = coarser-only. Comparing at full resolution is both
88 |      * the most expensive part of an evaluation and, while strokes
89 |      * are still coarse, the weakest signal about large-scale
90 |      * composition, so early stages skip it. Stages beyond the
91 |      * ramp reuse the last (finest, all-levels) entry, matching how
92 |      * the stroke-length schedule extrapolates.
93 |      */
94 |     private static final int[] STAGE_MIN_PYRAMID_LEVEL = { 2, 1, 0 };
```
| Line | Constant | Value | Meaning |
|---|---|---|---|
| L52 | `SEED` | 42 | RNG seed (for reproducible *intent*) |
| L54 | `POPULATION_SIZE` | 20 | individuals per stage |
| L68 | `GENERATIONS_PER_STAGE` | 20 | generations before freezing |
| L76 | `STAGE_STROKE_COUNTS` | {100, 150, 200} | strokes per individual in stages 0,1,2 (and every later stage = 200) |
| L77 | `STAGE_MIN_LENGTH` | {80, 40, 15} | shortest stroke at birth |
| L78 | `STAGE_MAX_LENGTH` | {220, 120, 60} | longest stroke at birth |
| L80 | `STAGE_LENGTH_SHRINK_FACTOR` | 1.4 | each stage after the ramp divides lengths by 1.4 |
| L81–82 | `MIN/MAX_STROKE_LENGTH_FLOOR` | 4 / 10 | lengths never shrink below this |
| L94 | `STAGE_MIN_PYRAMID_LEVEL` | {2, 1, 0} | first pyramid level compared |

- **L56–67 comment on `GENERATIONS_PER_STAGE`:** strokes self-correct only via mutation touching a random subset per generation; **8 generations wasn't enough** before a stage "freezes its strokes permanently", so fitness regressed stage over stage; raised to **20** so freshly born strokes get more chances to snap toward the target before being locked in. *(The comment's wording about "fully random" is slightly stale: the default is now target-informed.)*
- **L70–75:** coarse-to-fine; "Stages beyond this array keep using the same stroke count while shrinking the stroke length further."
- **L84–93:** the pyramid-level schedule and why: full resolution is "both the most expensive part of an evaluation and, while strokes are still coarse, the weakest signal about large-scale composition, so early stages skip it."

### The schedule you should be able to recite

| Stage | Strokes | Min length | Max length | Lowest pyramid level compared | Levels summed |
|---|---|---|---|---|---|
| 0 | 100 | 80 | 220 | 2 (÷4) | 2 (÷4, ÷8) |
| 1 | 150 | 40 | 120 | 1 (÷2) | 3 |
| 2 | 200 | 15 | 60 | 0 (full) | 4 |
| 3 | 200 | 10.7 | 42.9 | 0 | 4 |
| 4 | 200 | 7.7 | 30.6 | 0 | 4 |
| 5 | 200 | 5.5 | 21.9 | 0 | 4 |
| 6 | 200 | **4** (floor) | 15.6 | 0 | 4 |
| 7 | 200 | 4 | 11.2 | 0 | 4 |
| ≥ 8 | 200 | 4 | **10** (floor) | 0 | 4 |

From stage 8 onward every stage searches **exactly the same** parameter range — which is precisely why the adaptive mutation was added (next).

---

## 3. Adaptive-mutation constants

```java
// app/EvolutionRunner.java  (lines 96-149)
 96 |     // Adaptive mutation: once stroke length bottoms out at the
 97 |     // floors above, every further stage searches an identical
 98 |     // parameter range, so fixed mutation rates/magnitudes tend to
 99 |     // let the population settle and stop improving. Escalating
100 |     // rate, structural rate, and step-size sigma together when
101 |     // progress barely improves on the generation before reintroduces
102 |     // variation; all three decay back toward baseline once
103 |     // progress resumes, rather than staying permanently high.
104 |     // Adjusted every single generation (see adaptMutationRates)
105 |     // rather than only at stage boundaries, so a stall gets reacted
106 |     // to - and recovered from - within a stage instead of only
107 |     // after it ends.
108 |     private static final double BASE_MUTATION_RATE = 0.10;
109 |     private static final double BASE_STRUCTURAL_MUTATION_RATE = 0.15;
110 |     private static final double BASE_MUTATION_SIGMA_SCALE = 1.0;
111 | 
112 |     /*
113 |      * Lowered from the original 0.6/0.6/2.0 ceilings: with fully
114 |      * random birth angle/colour, an uncorrected stroke is much
115 |      * worse than it used to be, and structural mutation's "add a
116 |      * stroke" op (RandomMutation.mutateStructure) injects a fresh
117 |      * uncorrected one straight into the individual. Regressing
118 |      * fitness kept reading as stagnation and pinning rates at the
119 |      * old, higher ceiling, which added chaos faster than mutation
120 |      * could correct it - a self-reinforcing spiral. Lower ceilings
121 |      * still let stagnation-escape kick in, just without being able
122 |      * to flood the population with random strokes.
123 |      */
124 |     private static final double MAX_MUTATION_RATE = 0.3;
125 |     private static final double MAX_STRUCTURAL_MUTATION_RATE = 0.25;
126 |     private static final double MAX_MUTATION_SIGMA_SCALE = 1.4;
127 |     private static final double MIN_MUTATION_SIGMA_SCALE = 0.15;
128 |     private static final double MUTATION_RATE_GROWTH_FACTOR = 1.4;
129 |     private static final double MUTATION_RATE_DECAY_FACTOR = 0.85;
130 | 
131 |     /**
132 |      * Below this relative improvement, a single generation counts
133 |      * as "stagnating". Much smaller than the 0.01 (1%) this project
134 |      * used when escalation was judged per-stage (20 generations of
135 |      * accumulated improvement): a single generation's improvement
136 |      * is naturally a fraction of a whole stage's, so reusing 0.01
137 |      * here would read nearly every generation as stagnating and
138 |      * pin rates at their ceiling almost immediately.
139 |      */
140 |     private static final double STAGNATION_RELATIVE_IMPROVEMENT_THRESHOLD = 0.002;
141 | 
142 |     /**
143 |      * Fitness (lower = better, see PyramidFitness) at or below
144 |      * which the best individual is considered a perfect match to
145 |      * the target. Zero is the mathematically exact match; a tiny
146 |      * positive epsilon is used instead purely to tolerate
147 |      * floating-point noise, not to accept a "close enough" result.
148 |      */
149 |     private static final double PERFECT_FITNESS_EPSILON = 1e-9;
```
- **L96–106 comment:** once lengths bottom out "every further stage searches an identical parameter range, so fixed mutation rates/magnitudes tend to let the population settle and stop improving." Escalating **rate, structural rate and σ-scale together** when progress barely improves reintroduces variation; all three decay back once progress resumes. It runs **every generation**, not only per stage.
- **L108–110 baselines:** `BASE_MUTATION_RATE = 0.10`, `BASE_STRUCTURAL_MUTATION_RATE = 0.15`, `BASE_MUTATION_SIGMA_SCALE = 1.0`.
- **L112–123 comment (important design story):** ceilings were **lowered** from 0.6/0.6/2.0. With random-born strokes, an uncorrected stroke is costly, and structural "add stroke" injects one. "Regressing fitness kept reading as stagnation and pinning rates at the old, higher ceiling, which added chaos faster than mutation could correct it — a self-reinforcing spiral."
- **L124–129:** `MAX_MUTATION_RATE = 0.3`, `MAX_STRUCTURAL_MUTATION_RATE = 0.25`, `MAX_MUTATION_SIGMA_SCALE = 1.4`, `MIN_MUTATION_SIGMA_SCALE = 0.15`, `GROWTH_FACTOR = 1.4`, `DECAY_FACTOR = 0.85`.
- **L131–140 `STAGNATION_RELATIVE_IMPROVEMENT_THRESHOLD = 0.002`** (0.2 %): "Much smaller than the 0.01 (1 %) this project used when escalation was judged per-stage … a single generation's improvement is naturally a fraction of a whole stage's."
- **L142–149 `PERFECT_FITNESS_EPSILON = 1e-9`:** zero is the exact match; the epsilon only tolerates floating-point noise, "not to accept a 'close enough' result."

> **Evidence from your CSV (computed for this study guide):** within a stage, the best fitness **never increased** (0 increases across ~29,865 generations) — direct proof that elitism works. And by the 0.2 % rule, the *biased* run counts as "stagnating" in ≈ 87–90 % of generations after generation ~60 (so its mutation rate sits at or near the 0.3 ceiling most of the time), while the *random* run stagnates in ≈ 42 % (it is still finding larger gains). A fair question to expect: *"so the controller is saturated?"* — yes, in the plateau regime it effectively runs at the high-variation settings, which is the intended "keep exploring when stuck" behaviour.

---

## 4. Fields

```java
// app/EvolutionRunner.java  (lines 151-187)
151 |     private enum Phase { GA_STAGE, DONE }
152 | 
153 |     private final TargetImageSampler targetSampler;
154 |     private final double canvasWidth;
155 |     private final double canvasHeight;
156 |     private final double[][] roiWeight;
157 |     private final double painterlyWeight;
158 | 
159 |     private final Random random = new Random(SEED);
160 |     private final Brush brush;
161 |     private final FitnessLogger logger;
162 |     private final InitMode initMode;
163 |     private final String runLabel;
164 | 
165 |     private Phase phase = Phase.GA_STAGE;
166 | 
167 |     private int stageIndex;
168 |     private int generationInStage;
169 |     private EvolutionEngine currentEngine;
170 |     private CanvasRenderer currentStageRenderer;
171 |     private FastCanvasRenderer currentStageFastRenderer;
172 |     private Image frozenBackground;
173 | 
174 |     private double mutationRate = BASE_MUTATION_RATE;
175 |     private double structuralMutationRate = BASE_STRUCTURAL_MUTATION_RATE;
176 |     private double mutationSigmaScale = BASE_MUTATION_SIGMA_SCALE;
177 | 
178 |     /**
179 |      * Reset to null at the start of every stage (see beginStage),
180 |      * so a stage's first generation - whose fitness jumps due to
181 |      * the fresh batch of strokes just added, not real regression -
182 |      * is never compared against the previous stage's very different
183 |      * scale (stroke count/pyramid level can both change per stage).
184 |      */
185 |     private Double previousGenerationFitness;
186 | 
187 |     private RandomMutation currentMutation;
```
- **L151** `private enum Phase { GA_STAGE, DONE }` — a two-state machine (an enum declared inside the class).
- **L153–157** `final` inputs: `targetSampler`, canvas size, `roiWeight` (nullable), `painterlyWeight`.
- **L159** `Random random = new Random(SEED)` — **one RNG for the whole runner**, shared by the brush, populations, operators.
- **L160–163** `brush`, `logger`, `initMode`, `runLabel`.
- **L165** `phase = Phase.GA_STAGE`.
- **L167–172** state of the *current* stage: `stageIndex`, `generationInStage`, `currentEngine`, the two renderers, and **`frozenBackground`** (the accumulated painting so far; `null` until the first stage completes).
- **L174–176** the **current adaptive values** (start at the baselines). They live in the *runner*, so they **persist across stages**.
- **L178–185** `Double previousGenerationFitness` — the **boxed, nullable** type is deliberate: `null` = "no previous value". Reset to `null` at every stage start so a stage's first generation isn't compared with the previous stage's differently-scaled fitness.
- **L187** `currentMutation` — keep a reference so the adaptation code can call its setters.

---

## 5. Constructor

```java
// app/EvolutionRunner.java  (lines 189-229)
189 |     /**
190 |      * @param roiWeight nullable full-resolution [y][x] fitness
191 |      *        weight map from the interactive ROI brush.
192 |      * @param painterlyWeight 0..1; how much fitness rewards
193 |      *        "painterly" traits (fewer, longer, more curved
194 |      *        strokes) alongside pixel accuracy. See
195 |      *        PyramidFitness.
196 |      * @param initMode whether new strokes (initial population and
197 |      *        structural mutation's add-stroke op) are born
198 |      *        target-informed or fully random. See StrokeFactory.
199 |      * @param runLabel identifies this run (e.g. "biased",
200 |      *        "random") in console output and in the shared CSV's
201 |      *        mode column, so multiple runs can share one log file
202 |      *        and be told apart in a plot.
203 |      * @param logger CSV fitness logger, owned and closed by the
204 |      *        caller (may be shared across multiple EvolutionRunner
205 |      *        instances run side by side).
206 |      */
207 |     public EvolutionRunner(
208 |             TargetImageSampler targetSampler,
209 |             double canvasWidth,
210 |             double canvasHeight,
211 |             double[][] roiWeight,
212 |             double painterlyWeight,
213 |             InitMode initMode,
214 |             String runLabel,
215 |             FitnessLogger logger
216 |     ) {
217 |         this.targetSampler = targetSampler;
218 |         this.canvasWidth = canvasWidth;
219 |         this.canvasHeight = canvasHeight;
220 |         this.roiWeight = roiWeight;
221 |         this.painterlyWeight = painterlyWeight;
222 |         this.initMode = initMode;
223 |         this.runLabel = runLabel;
224 | 
225 |         this.brush = new Brush(20, 45, 2, 1, random);
226 |         this.logger = logger;
227 | 
228 |         beginStage(0);
229 |     }
```
- **L189–206 Javadoc:** `roiWeight` from the brush UI; `painterlyWeight` 0..1 from the slider; `initMode`; `runLabel` ("biased"/"random") so **multiple runs can share one CSV** and be told apart; `logger` "owned and closed by the caller".
- **L217–223** store inputs.
- **L225** `brush = new Brush(20, 45, 2, 1, random)` — 20 bristles, length 45, width 2, spacing 1. Created **once** and shared by every stroke in every stage. Because it uses the seeded RNG first, **both runners (biased and random) get an identical brush**.
- **L226** logger.
- **L228** `beginStage(0)` — builds stage 0 immediately, so the runner is ready to `step()` right after construction.

---

## 6. `beginStage` — build a brand-new GA for a stage

```java
// app/EvolutionRunner.java  (lines 231-306)
231 |     private void beginStage(int stage) {
232 | 
233 |         stageIndex = stage;
234 |         generationInStage = 0;
235 | 
236 |         currentStageRenderer = new CanvasRenderer(
237 |                 canvasWidth,
238 |                 canvasHeight,
239 |                 targetSampler.getMeanColor()
240 |         );
241 | 
242 |         currentStageFastRenderer = new FastCanvasRenderer(
243 |                 (int) canvasWidth,
244 |                 (int) canvasHeight,
245 |                 targetSampler.getMeanColor()
246 |         );
247 | 
248 |         if (frozenBackground != null) {
249 |             currentStageRenderer.setBackgroundImage(frozenBackground);
250 |             currentStageFastRenderer.setBackgroundImage(frozenBackground);
251 |         }
252 | 
253 |         FitnessFunction fitness = new PyramidFitness(
254 |                 targetSampler,
255 |                 currentStageFastRenderer,
256 |                 roiWeight,
257 |                 minPyramidLevelForStage(stage),
258 |                 painterlyWeight
259 |         );
260 | 
261 |         Population population = new Population(
262 |                 POPULATION_SIZE,
263 |                 brush,
264 |                 strokeCountForStage(stage),
265 |                 canvasWidth,
266 |                 canvasHeight,
267 |                 targetSampler,
268 |                 minLengthForStage(stage),
269 |                 maxLengthForStage(stage),
270 |                 random,
271 |                 initMode
272 |         );
273 | 
274 |         SelectionStrategy selection =
275 |                 new TournamentSelection(3, random);
276 | 
277 |         CrossoverStrategy crossover =
278 |                 new SpatialCrossover(canvasWidth, canvasHeight, random);
279 | 
280 |         currentMutation = new RandomMutation(
281 |                 mutationRate,
282 |                 structuralMutationRate,
283 |                 mutationSigmaScale,
284 |                 canvasWidth,
285 |                 canvasHeight,
286 |                 targetSampler,
287 |                 brush,
288 |                 random,
289 |                 initMode
290 |         );
291 | 
292 |         currentEngine = new EvolutionEngine(
293 |                 population,
294 |                 fitness,
295 |                 selection,
296 |                 crossover,
297 |                 currentMutation,
298 |                 logger,
299 |                 runLabel + "-stage" + stage,
300 |                 stage * GENERATIONS_PER_STAGE
301 |         );
302 | 
303 |         previousGenerationFitness = null;
304 | 
305 |         phase = Phase.GA_STAGE;
306 |     }
```
- **L233–234** record the stage number, reset `generationInStage`.
- **L236–240** new `CanvasRenderer` (JavaFX, detailed) with the **target's mean colour** as base.
- **L242–246** new `FastCanvasRenderer` (Java2D, proxy) with the same mean colour.
- **L248–251** if a **frozen background** exists, give it to *both* renderers → this stage paints on top of all earlier work.
- **L253–259** new `PyramidFitness(target, fastRenderer, roiWeight, minPyramidLevelForStage(stage), painterlyWeight)` — a **new fitness object per stage** because its precomputed target pyramid is shared but the *renderer/background* and `minLevel` differ.
- **L261–272** new random `Population` of `POPULATION_SIZE` individuals with `strokeCountForStage(stage)` strokes each and the stage's length range.
- **L274–275** `TournamentSelection(3, random)`.
- **L277–278** `SpatialCrossover(canvasWidth, canvasHeight, random)`.
- **L280–290** new `RandomMutation(...)` initialised with the **current** adaptive rates (so adaptation carries across stages).
- **L292–301** new `EvolutionEngine(population, fitness, selection, crossover, mutation, logger, runLabel + "-stage" + stage, stage × GENERATIONS_PER_STAGE)` — label like `biased-stage7`, generation offset `stage × 20` so numbering is continuous.
- **L303** `previousGenerationFitness = null`.
- **L305** `phase = GA_STAGE`.

> **Important concept:** each stage starts with a **fresh random population** (not the previous stage's survivors). Continuity comes from the *background image*, not from the genomes. The previous stage's strokes are frozen into pixels.

---

## 7. Stage-schedule helper methods

```java
// app/EvolutionRunner.java  (lines 308-358)
308 |     /**
309 |      * Stroke count for a given stage index. Stages beyond the
310 |      * tuned initial ramp reuse its last stroke count indefinitely
311 |      * (only stroke length keeps shrinking further).
312 |      */
313 |     private int strokeCountForStage(int stage) {
314 |         return STAGE_STROKE_COUNTS[Math.min(stage, STAGE_STROKE_COUNTS.length - 1)];
315 |     }
316 | 
317 |     /**
318 |      * Minimum stroke length for a given stage index, extrapolating
319 |      * past the tuned ramp by shrinking geometrically (with a
320 |      * floor) so refinement can keep going instead of stopping at a
321 |      * fixed stage count.
322 |      */
323 |     private double minLengthForStage(int stage) {
324 | 
325 |         if (stage < STAGE_MIN_LENGTH.length) {
326 |             return STAGE_MIN_LENGTH[stage];
327 |         }
328 | 
329 |         int extraStages = stage - STAGE_MIN_LENGTH.length + 1;
330 |         double shrunk = STAGE_MIN_LENGTH[STAGE_MIN_LENGTH.length - 1]
331 |                 / Math.pow(STAGE_LENGTH_SHRINK_FACTOR, extraStages);
332 | 
333 |         return Math.max(MIN_STROKE_LENGTH_FLOOR, shrunk);
334 |     }
335 | 
336 |     private double maxLengthForStage(int stage) {
337 | 
338 |         if (stage < STAGE_MAX_LENGTH.length) {
339 |             return STAGE_MAX_LENGTH[stage];
340 |         }
341 | 
342 |         int extraStages = stage - STAGE_MAX_LENGTH.length + 1;
343 |         double shrunk = STAGE_MAX_LENGTH[STAGE_MAX_LENGTH.length - 1]
344 |                 / Math.pow(STAGE_LENGTH_SHRINK_FACTOR, extraStages);
345 | 
346 |         return Math.max(MAX_STROKE_LENGTH_FLOOR, shrunk);
347 |     }
348 | 
349 |     /**
350 |      * Minimum (i.e. coarsest cutoff) pyramid level to include when
351 |      * scoring a stage. Stages beyond the tuned initial ramp reuse
352 |      * its last entry (0, full resolution), once strokes are fine
353 |      * enough that full-detail comparison is worth its cost.
354 |      */
355 |     private int minPyramidLevelForStage(int stage) {
356 |         return STAGE_MIN_PYRAMID_LEVEL[
357 |                 Math.min(stage, STAGE_MIN_PYRAMID_LEVEL.length - 1)];
358 |     }
```
- **L313–315 `strokeCountForStage`** — `STAGE_STROKE_COUNTS[min(stage, length−1)]` → stages 0,1,2 use 100,150,200; every later stage reuses 200. The `Math.min` is the "**clamp to last entry**" extrapolation.
- **L323–334 `minLengthForStage`**:
  - inside the table → use it;
  - beyond it: `extraStages = stage − 3 + 1`; `shrunk = lastValue / 1.4^extraStages` (**geometric decay**), then `max(floor, shrunk)`.
  - e.g. stage 3: 15/1.4 = 10.7; stage 4: 15/1.96 = 7.65; …; stage 6: 3.9 → floor **4**.
- **L336–347 `maxLengthForStage`** — same, from 60, floor **10**.
- **L355–358 `minPyramidLevelForStage`** — table with clamp-to-last: stage ≥ 2 → 0 (full resolution).

**Why geometric shrinkage?** Brush sizes in classical painterly rendering (Hertzmann) fall by a constant factor between layers (each layer's brush is a fixed fraction of the previous one); geometric decay also gives *diminishing* absolute change, matching diminishing remaining detail.

---

## 8. `step()` and the state machine

```java
// app/EvolutionRunner.java  (lines 360-379)
360 |     /**
361 |      * Advances the run by one GA generation. Safe to call
362 |      * repeatedly from the JavaFX Application Thread between
363 |      * renders; each call does a small, bounded amount of work.
364 |      *
365 |      * @return true if there is more work to do, false once a
366 |      *         perfect match has been found.
367 |      */
368 |     public boolean step() {
369 | 
370 |         if (phase == Phase.GA_STAGE) {
371 |             stepGaGeneration();
372 |         }
373 | 
374 |         return phase != Phase.DONE;
375 |     }
376 | 
377 |     private void finish() {
378 |         phase = Phase.DONE;
379 |     }
```
- **L368–375 `step()`** — if in `GA_STAGE`, run one generation; return `true` if there's more to do (`phase != DONE`). The Javadoc: "Safe to call repeatedly from the JavaFX Application Thread … each call does a small, bounded amount of work." This is the **cooperative-scheduling hook** used by `Main`.
- **L377–379 `finish()`** — set `DONE`.

---

## 9. `stepGaGeneration` — one generation plus bookkeeping

```java
// app/EvolutionRunner.java  (lines 381-436)
381 |     private void stepGaGeneration() {
382 | 
383 |         currentEngine.evolveOneGeneration();
384 |         generationInStage++;
385 | 
386 |         Individual best = currentEngine.getBestIndividual();
387 |         int globalGeneration = stageIndex * GENERATIONS_PER_STAGE + generationInStage;
388 | 
389 |         System.out.println(
390 |                 "[" + runLabel + "] Generation " + globalGeneration
391 |                 + " | Best fitness: " + best.getFitness());
392 | 
393 |         logger.log(runLabel + "-stage" + stageIndex, globalGeneration, best.getFitness());
394 | 
395 |         adaptMutationRates(best.getFitness());
396 |         previousGenerationFitness = best.getFitness();
397 | 
398 |         if (best.getFitness() <= PERFECT_FITNESS_EPSILON) {
399 | 
400 |             frozenBackground = currentStageRenderer.renderToImageFull(best);
401 | 
402 |             System.out.println(
403 |                     "[" + runLabel + "] Perfect match found at generation "
404 |                     + globalGeneration + "; stopping.");
405 | 
406 |             finish();
407 |             return;
408 |         }
409 | 
410 |         if (generationInStage >= GENERATIONS_PER_STAGE) {
411 | 
412 |             frozenBackground = currentStageRenderer.renderToImageFull(best);
413 | 
414 |             double stageFitness = best.getFitness();
415 | 
416 |             boolean pyramidLevelChanged =
417 |                     stageIndex > 0
418 |                     && minPyramidLevelForStage(stageIndex)
419 |                     != minPyramidLevelForStage(stageIndex - 1);
420 | 
421 |             System.out.println(
422 |                     "[" + runLabel + "] Stage " + stageIndex + " complete. Fitness="
423 |                     + stageFitness
424 |                     + (pyramidLevelChanged
425 |                             ? " (not comparable to the previous stage:"
426 |                             + " pyramid detail changed)" : "")
427 |                     + ". mutationRate=" + mutationRate
428 |                     + " structuralMutationRate=" + structuralMutationRate
429 |                     + " mutationSigmaScale=" + mutationSigmaScale
430 |                     + ". Starting stage " + (stageIndex + 1)
431 |                     + " (no stage limit; runs until a perfect match"
432 |                     + " is found).");
433 | 
434 |             beginStage(stageIndex + 1);
435 |         }
436 |     }
```
- **L383** `currentEngine.evolveOneGeneration()` — the actual GA step (see file 15).
- **L384** `generationInStage++`.
- **L386** `best = currentEngine.getBestIndividual()`.
- **L387** `globalGeneration = stageIndex × 20 + generationInStage`.
- **L389–391** console line: `[biased] Generation 123 | Best fitness: …`.
- **L393** CSV row (label e.g. `biased-stage6`).
- **L395** `adaptMutationRates(best.getFitness())` — escalate/decay (section 10).
- **L396** remember this generation's fitness for next time.
- **L398–408 — perfect-match stop:** if `best ≤ 1e-9` → freeze (`renderToImageFull(best)`) so `getFinalImage()` has the result, print a message, `finish()`, return.
- **L410–435 — end of stage:** if `generationInStage ≥ 20`:
  - **L412** `frozenBackground = currentStageRenderer.renderToImageFull(best)` — **freeze**: render the best individual in **full bristle detail** onto the stage's canvas and keep the image as the next background. (Runs on the FX thread because of `Canvas.snapshot`.)
  - **L416–419** `pyramidLevelChanged` — true if this stage's min-level differs from the previous stage's (stages 1 and 2).
  - **L421–432** print a stage summary, adding a warning when fitness isn't comparable.
  - **L434** `beginStage(stageIndex + 1)` — start the next stage.

**Order matters:** adaptation happens *before* the stage-end check, and `beginStage` creates a new `RandomMutation` with the *just-adapted* rates.

---

## 10. `adaptMutationRates` — the feedback controller

```java
// app/EvolutionRunner.java  (lines 438-501)
438 |     /**
439 |      * Escalates mutation rate, structural rate, and step-size sigma
440 |      * when the current generation barely improved on the one
441 |      * before it (stagnation) - reintroducing both more frequent and
442 |      * bigger mutations to escape a local optimum. When real
443 |      * progress resumes, rate and structural rate decay back toward
444 |      * their baseline, while sigma keeps shrinking below baseline
445 |      * for ever-finer creep, the way it would with no stagnation at
446 |      * all. Runs after every generation (not just at stage
447 |      * boundaries) so a stall is reacted to - and recovered from -
448 |      * within a stage, not only once it ends.
449 |      *
450 |      * previousGenerationFitness is reset to null at the start of
451 |      * every stage (see beginStage), so this never compares a
452 |      * stage's first generation - whose fitness jumps because a
453 |      * fresh batch of strokes was just added, not real regression -
454 |      * against the previous stage's different scale (stroke
455 |      * count/pyramid level can both change per stage).
456 |      */
457 |     private void adaptMutationRates(double currentFitness) {
458 | 
459 |         if (previousGenerationFitness == null) {
460 |             return;
461 |         }
462 | 
463 |         double relativeImprovement =
464 |                 previousGenerationFitness > 0
465 |                 ? (previousGenerationFitness - currentFitness) / previousGenerationFitness
466 |                 : 0;
467 | 
468 |         boolean stagnating =
469 |                 relativeImprovement < STAGNATION_RELATIVE_IMPROVEMENT_THRESHOLD;
470 | 
471 |         if (stagnating) {
472 | 
473 |             mutationRate = Math.min(
474 |                     MAX_MUTATION_RATE, mutationRate * MUTATION_RATE_GROWTH_FACTOR);
475 | 
476 |             structuralMutationRate = Math.min(
477 |                     MAX_STRUCTURAL_MUTATION_RATE,
478 |                     structuralMutationRate * MUTATION_RATE_GROWTH_FACTOR);
479 | 
480 |             mutationSigmaScale = Math.min(
481 |                     MAX_MUTATION_SIGMA_SCALE,
482 |                     mutationSigmaScale * MUTATION_RATE_GROWTH_FACTOR);
483 | 
484 |         } else {
485 | 
486 |             mutationRate = Math.max(
487 |                     BASE_MUTATION_RATE, mutationRate * MUTATION_RATE_DECAY_FACTOR);
488 | 
489 |             structuralMutationRate = Math.max(
490 |                     BASE_STRUCTURAL_MUTATION_RATE,
491 |                     structuralMutationRate * MUTATION_RATE_DECAY_FACTOR);
492 | 
493 |             mutationSigmaScale = Math.max(
494 |                     MIN_MUTATION_SIGMA_SCALE,
495 |                     mutationSigmaScale * MUTATION_RATE_DECAY_FACTOR);
496 |         }
497 | 
498 |         currentMutation.setMutationRate(mutationRate);
499 |         currentMutation.setStructuralMutationRate(structuralMutationRate);
500 |         currentMutation.setMutationSigmaScale(mutationSigmaScale);
501 |     }
```
- **L457–461** if `previousGenerationFitness == null` (first generation of a stage) → return: no baseline to compare with.
- **L463–466** `relativeImprovement = (previous − current)/previous` (guarding `previous > 0` against division by zero). Because of elitism this is ≥ 0 within a stage; it is the **fractional improvement** of the best individual this generation.
- **L468–469** `stagnating = relativeImprovement < 0.002`.
- **L471–482 stagnating branch:** multiply each of the three by **1.4**, **capped** with `Math.min(MAX, …)`:
  - `mutationRate`: 0.10 → 0.14 → 0.196 → 0.274 → **0.3** (cap).
  - `structuralMutationRate`: 0.15 → 0.21 → **0.25**.
  - `mutationSigmaScale`: 1.0 → **1.4**.
- **L484–496 improving branch:** multiply by **0.85**, **floored** with `Math.max`:
  - rate and structural rate decay back **to their baselines** (0.10, 0.15), never below.
  - σ-scale decays **below** its baseline of 1.0, down to **0.15** (≈ 12 improving generations to go from 1.0 to the floor) → ever-finer creep.
- **L498–500** push the three values into the live `RandomMutation` via its setters.

**Why asymmetric bounds?** Rates are floored at baseline (there should always be *some* variation); σ is allowed to fall far below baseline (fine polishing when progress is steady) — a deliberate choice, explained in the Javadoc (L440–446).

**Theory link:** this is **adaptive parameter control** (feedback from the search changes parameters), conceptually like Rechenberg's 1/5 rule for step size, but driven by *relative improvement* instead of a success rate.

---

## 11. Accessors for the UI

```java
// app/EvolutionRunner.java  (lines 503-531)
503 |     public boolean isDone() {
504 |         return phase == Phase.DONE;
505 |     }
506 | 
507 |     /**
508 |      * The current best individual's fitness (lower = better), for
509 |      * a live numeric readout alongside the preview image.
510 |      */
511 |     public double getBestFitness() {
512 |         return currentEngine.getBestIndividual().getFitness();
513 |     }
514 | 
515 |     /**
516 |      * The current best-so-far, rendered in full bristle detail.
517 |      */
518 |     public Image getPreviewImage() {
519 |         return currentStageRenderer.renderToImageFull(
520 |                 currentEngine.getBestIndividual());
521 |     }
522 | 
523 |     /**
524 |      * The finished result. Only meaningful once {@link #isDone()}
525 |      * is true, but is also the correct "final" image to show as
526 |      * soon as the most recent stage completes.
527 |      */
528 |     public Image getFinalImage() {
529 |         return frozenBackground;
530 |     }
531 | }
```
- **L503–505 `isDone()`**.
- **L511–513 `getBestFitness()`** — for the live number next to the preview.
- **L518–521 `getPreviewImage()`** — renders the **current best** in full bristle detail on top of the stage's background. This is what the user sees each step (an FX-thread render of up to 200 strokes × 1,600 segments).
- **L528–530 `getFinalImage()`** — returns `frozenBackground` (the last completed stage's flattened painting).

---

## 12. Mental model to carry into the presentation

```
runner.step() ─┐
               ├─ engine.evolveOneGeneration()   (GA step)
               ├─ log
               ├─ adaptMutationRates()           (feedback)
               ├─ if perfect  → freeze, DONE
               └─ if 20 gens  → freeze(best, full detail) → beginStage(next): new population, new fitness, background = frozen image
```

## Likely questions
- *Why stages instead of one big GA?* Constant small search space, cheaper evaluations, mimics human block-in/refine workflow, matches Hertzmann's coarse-to-fine layers. Downside: greedy.
- *Why does the fitness jump at a stage boundary?* Number of pyramid levels summed changes in stages 0→1→2, a fresh batch of random strokes is painted on top, and the proxy-vs-full render mismatch of the frozen background.
- *What carries over between stages?* The frozen image and the adaptive mutation parameters. Not the population.
- *Why does the runner not use `engine.evolve()`?* To return control to the UI every generation.
- *What stops the run?* Only a perfect match (practically unreachable) — otherwise user interruption (or the generation cap in `HeadlessRunner`).
- *Why a boxed `Double`?* So `null` can mean "unset".
- *Why share one `Random`?* Simplicity and reproducible intent — but see non-determinism under parallel streams.
- *Why 20 / 100 / 150 / 200 / 3?* They are tuned constants (comment history shows `GENERATIONS_PER_STAGE` was raised from 8 → 20 after observing regression). Don't claim they are optimal; say they were chosen empirically and are the first thing to tune with a parameter sweep.


---

# 17 — Walkthrough: entry points (`app/Main.java`, `app/HeadlessRunner.java`)

(`EvolutionRunner`, the third file in `app`, has its own walkthrough: file 16.)

**Role:** start the program, load the target image, build the UI or run without one, and drive `EvolutionRunner.step()`.

**Theory you need:** JavaFX application lifecycle, the JavaFX Application Thread, `Platform.runLater`, `CountDownLatch`, lambdas, method references.

---

# 1. `Main.java` (121 lines) — the GUI application

## 1.1 Class and `start`

```java
// app/Main.java  (lines 1-43)
 1 | package src.app;
 2 | 
 3 | import javafx.application.Application;
 4 | import javafx.application.Platform;
 5 | import javafx.scene.image.Image;
 6 | import javafx.stage.Stage;
 7 | 
 8 | import src.image.TargetImageSampler;
 9 | import src.model.InitMode;
10 | import src.ui.MainWindow;
11 | import src.util.FitnessLogger;
12 | 
13 | public class Main extends Application {
14 | 
15 |     private static final double CANVAS_WIDTH = 800;
16 |     private static final double CANVAS_HEIGHT = 600;
17 | 
18 |     @Override
19 |     public void start(Stage stage) {
20 | 
21 |         Image targetImage = new Image(
22 |                 "file:C:/Users/matlo/Downloads/imaget.jpg",
23 |                 CANVAS_WIDTH,
24 |                 CANVAS_HEIGHT,
25 |                 false,
26 |                 true
27 |         );
28 | 
29 |         TargetImageSampler targetSampler = new TargetImageSampler(
30 |                 targetImage,
31 |                 (int) CANVAS_WIDTH,
32 |                 (int) CANVAS_HEIGHT
33 |         );
34 | 
35 |         MainWindow window = new MainWindow(
36 |                 stage, targetImage, CANVAS_WIDTH, CANVAS_HEIGHT);
37 | 
38 |         window.getControlPanel()
39 |                 .getStartButton()
40 |                 .setOnAction(event -> runEvolution(window, targetSampler));
41 | 
42 |         window.show();
43 |     }
```
- **L3** `javafx.application.Application` — the base class of every JavaFX program. You *extend* it and override `start`.
- **L13** `public class Main extends Application`.
- **L15–16** Canvas size constants **800 × 600** (4:3).
- **L18–19** `start(Stage stage)` — JavaFX calls this **on the JavaFX Application Thread** after the toolkit starts. `Stage` is the top-level window.
- **L21–27** `new Image("file:C:/Users/matlo/Downloads/imaget.jpg", 800, 600, false, true)` — load the target photo:
  - the string is a **file URL** (`file:` prefix) — **hard-coded** path (a portability limitation);
  - requested size 800×600, `preserveRatio = false` (stretch to exactly 4:3), `smooth = true` (high-quality scaling).
- **L29–33** `TargetImageSampler` — analyses that image once (Sobel, mean colour).
- **L35–36** `MainWindow window = new MainWindow(stage, targetImage, 800, 600)` — builds the UI (file 18).
- **L38–40** `window.getControlPanel().getStartButton().setOnAction(event -> runEvolution(window, targetSampler))` — attach an **event handler** (a **lambda**) to the Start button: when clicked, call `runEvolution`. Nothing evolves until the user presses Start (so they can paint the ROI mask first).
- **L42** `window.show()` — display the window.

## 1.2 `runEvolution` — set up the experiment

```java
// app/Main.java  (lines 45-74)
45 |     private void runEvolution(
46 |             MainWindow window,
47 |             TargetImageSampler targetSampler
48 |     ) {
49 | 
50 |         window.getControlPanel().getStartButton().setDisable(true);
51 | 
52 |         window.getControlPanel().getStatusLabel().setText(
53 |                 "Evolving... comparing biased (target-informed) vs "
54 |                 + "random initialization live."
55 |         );
56 | 
57 |         double[][] roiWeight = window.extractRoiWeight();
58 | 
59 |         double painterlyWeight =
60 |                 window.getControlPanel().getStyleSlider().getValue();
61 | 
62 |         FitnessLogger logger =
63 |                 new FitnessLogger("fitness_log_init_comparison.csv");
64 | 
65 |         EvolutionRunner biasedRunner = new EvolutionRunner(
66 |                 targetSampler, CANVAS_WIDTH, CANVAS_HEIGHT, roiWeight,
67 |                 painterlyWeight, InitMode.TARGET_INFORMED, "biased", logger);
68 | 
69 |         EvolutionRunner randomRunner = new EvolutionRunner(
70 |                 targetSampler, CANVAS_WIDTH, CANVAS_HEIGHT, roiWeight,
71 |                 painterlyWeight, InitMode.RANDOM, "random", logger);
72 | 
73 |         stepEvolution(window, biasedRunner, randomRunner, logger);
74 |     }
```
- **L50** disable the Start button (prevents starting twice).
- **L52–55** status text: "Evolving… comparing biased (target-informed) vs random initialization live."
- **L57** `roiWeight = window.extractRoiWeight()` — read the user's painted mask as a weight array (`[600][800]`, values 1…5).
- **L59–60** `painterlyWeight = styleSlider.getValue()` — 0…1 from the "Faithful ↔ Painterly" slider.
- **L62–63** `new FitnessLogger("fitness_log_init_comparison.csv")` — **one shared CSV** for both runs.
- **L65–67** `biasedRunner = new EvolutionRunner(…, InitMode.TARGET_INFORMED, "biased", logger)`.
- **L69–71** `randomRunner = new EvolutionRunner(…, InitMode.RANDOM, "random", logger)`.
- **L73** start the stepping loop.

**What this sets up — the project's central experiment:** two otherwise-identical runners (same target, ROI, slider, **same seed 42**, hence the *same brush*), differing only in `InitMode`. That is an **A/B test** with a controlled variable.

## 1.3 `stepEvolution` — the cooperative loop

```java
// app/Main.java  (lines 76-120)
 76 |     /**
 77 |      * Advances both runs by one step each, renders each one's
 78 |      * current best onto its own live painting pane, then
 79 |      * reschedules itself via Platform.runLater. Stepping both
 80 |      * runners once per call keeps them at the same generation
 81 |      * count throughout, so the two live panes are always showing a
 82 |      * fair, same-effort comparison rather than one run racing
 83 |      * ahead of the other. Each call does a small, bounded amount
 84 |      * of work and returns, so the FX Application Thread stays free
 85 |      * to process input and repaint between steps.
 86 |      */
 87 |     private void stepEvolution(
 88 |             MainWindow window,
 89 |             EvolutionRunner biasedRunner,
 90 |             EvolutionRunner randomRunner,
 91 |             FitnessLogger logger
 92 |     ) {
 93 | 
 94 |         boolean biasedMore = biasedRunner.step();
 95 |         boolean randomMore = randomRunner.step();
 96 | 
 97 |         window.updateBiasedPainting(
 98 |                 biasedRunner.getPreviewImage(), biasedRunner.getBestFitness());
 99 | 
100 |         window.updateRandomPainting(
101 |                 randomRunner.getPreviewImage(), randomRunner.getBestFitness());
102 | 
103 |         if (biasedMore || randomMore) {
104 |             Platform.runLater(() ->
105 |                     stepEvolution(window, biasedRunner, randomRunner, logger));
106 |             return;
107 |         }
108 | 
109 |         logger.close();
110 | 
111 |         window.getControlPanel().getStartButton().setDisable(false);
112 | 
113 |         window.getControlPanel().getStatusLabel().setText(
114 |                 "Done. Fitness log written to "
115 |                 + "fitness_log_init_comparison.csv");
116 |     }
117 | 
118 |     public static void main(String[] args) {
119 |         launch(args);
120 |     }
```
- **L76–86 Javadoc:** "Advances both runs by one step each, renders each one's current best onto its own live painting pane, then reschedules itself via `Platform.runLater`. Stepping both runners once per call keeps them at the same generation count throughout, so the two live panes are always showing a fair, same-effort comparison … Each call does a small, bounded amount of work and returns, so the FX Application Thread stays free to process input and repaint between steps."
- **L94–95** `biasedMore = biasedRunner.step(); randomMore = randomRunner.step();` — one generation each.
- **L97–101** push each run's `getPreviewImage()` (full-detail render) and `getBestFitness()` to the matching pane.
- **L103–107** if either has more work: `Platform.runLater(() -> stepEvolution(...))` — **enqueue** the next step on the FX event queue and `return`. This is **not recursion that grows the stack**: the call returns immediately; the *event loop* later invokes the lambda. Between steps JavaFX can repaint the images and handle mouse/keyboard input.
- **L109** otherwise close the logger, **L111** re-enable Start, **L113–115** status message "Done. Fitness log written to…".
- **L118–120** `public static void main(String[] args) { launch(args); }` — the Java entry point; `launch` starts the JavaFX runtime which then calls `start`.

**Why not a `while` loop?** A loop on the FX thread would freeze the window (no repaint, no input) until it finished — and it effectively never finishes. **Why not a background thread?** The *full-detail* renders and `Canvas.snapshot` must run on the FX thread, and the UI updates must too; a worker thread would need constant hand-offs. Stepping on the FX thread is simplest; the parallelism is *inside* each generation (the parallel streams). The trade-off: the UI is only responsive *between* generations, and a generation can take noticeable time.

---

# 2. `HeadlessRunner.java` (162 lines) — no window, batch runs

## 2.1 Purpose and arguments

```java
// app/HeadlessRunner.java  (lines 1-50)
 1 | package src.app;
 2 | 
 3 | import java.awt.image.BufferedImage;
 4 | import java.io.File;
 5 | import java.io.IOException;
 6 | import java.util.concurrent.CountDownLatch;
 7 | 
 8 | import javax.imageio.ImageIO;
 9 | 
10 | import javafx.application.Platform;
11 | import javafx.scene.image.Image;
12 | import javafx.scene.image.PixelReader;
13 | 
14 | import src.image.TargetImageSampler;
15 | import src.model.InitMode;
16 | import src.util.FitnessLogger;
17 | 
18 | /**
19 |  * Window-free driver for EvolutionRunner: runs a fixed number of
20 |  * generations against a target image and saves the current best
21 |  * painting to a PNG. Exists for batch/scripted runs where the
22 |  * GUI's Start-button-driven Main isn't practical (e.g. a bounded
23 |  * test run, or a long unattended run kicked off from a script).
24 |  *
25 |  * Args: [generations] [targetImagePath] [outputPngPath] [initMode]
26 |  * All optional; defaults match Main's hardcoded target/canvas
27 |  * size. initMode is "biased" (default, target-informed) or
28 |  * "random" (see InitMode) - lets a batch run reproduce either side
29 |  * of Main's live biased-vs-random comparison without the GUI.
30 |  */
31 | public class HeadlessRunner {
32 | 
33 |     private static final double CANVAS_WIDTH = 800;
34 |     private static final double CANVAS_HEIGHT = 600;
35 | 
36 |     private static final String DEFAULT_TARGET =
37 |             "file:C:/Users/matlo/Downloads/imaget.jpg";
38 | 
39 |     public static void main(String[] args) throws Exception {
40 | 
41 |         int generations = args.length > 0
42 |                 ? Integer.parseInt(args[0]) : 500_000;
43 | 
44 |         String targetPath = args.length > 1 ? args[1] : DEFAULT_TARGET;
45 | 
46 |         String outputPath = args.length > 2 ? args[2] : "output.png";
47 | 
48 |         InitMode initMode = args.length > 3 && args[3].equalsIgnoreCase("random")
49 |                 ? InitMode.RANDOM : InitMode.TARGET_INFORMED;
50 | 
```
- **L18–30 Javadoc:** a "window-free driver for EvolutionRunner: runs a fixed number of generations against a target image and saves the current best painting to a PNG" for "batch/scripted runs". Args: `[generations] [targetImagePath] [outputPngPath] [initMode]`, all optional; `initMode` is `"biased"` (default) or `"random"`.
- **L33–34** canvas size; **L36–37** default target (same hard-coded file as `Main`).
- **L39** `public static void main(String[] args) throws Exception` — its own entry point (run via `java src.app.HeadlessRunner`).
- **L41–42** `generations` = `args[0]` or **500,000** by default. (500,000 generations = 25,000 stages.)
- **L44** target path; **L46** output PNG (default `output.png`).
- **L48–49** `initMode = (args.length > 3 && args[3].equalsIgnoreCase("random")) ? RANDOM : TARGET_INFORMED` — the ternary operator; anything other than "random" gives informed.

## 2.2 Starting JavaFX without a window

```java
// app/HeadlessRunner.java  (lines 51-74)
51 |         CountDownLatch toolkitReady = new CountDownLatch(1);
52 |         Platform.startup(toolkitReady::countDown);
53 |         toolkitReady.await();
54 | 
55 |         CountDownLatch done = new CountDownLatch(1);
56 |         Exception[] failure = new Exception[1];
57 | 
58 |         Platform.runLater(() -> {
59 |             try {
60 |                 run(generations, targetPath, outputPath, initMode);
61 |             } catch (Exception e) {
62 |                 failure[0] = e;
63 |             } finally {
64 |                 done.countDown();
65 |             }
66 |         });
67 | 
68 |         done.await();
69 |         Platform.exit();
70 | 
71 |         if (failure[0] != null) {
72 |             throw failure[0];
73 |         }
74 |     }
```
- **L51–53** `CountDownLatch toolkitReady = new CountDownLatch(1); Platform.startup(toolkitReady::countDown); toolkitReady.await();`
  - `Platform.startup(Runnable)` starts the **JavaFX toolkit** (and creates the FX Application Thread) *without* an `Application` subclass or a window.
  - `toolkitReady::countDown` is a **method reference** used as the Runnable executed once the toolkit is up.
  - `CountDownLatch(1)` is a one-shot gate: `await()` blocks the main thread until `countDown()` has been called once → "wait until JavaFX is ready".
- **L55–56** `done` latch + `Exception[] failure = new Exception[1]` — a **one-element array used as a mutable box**: a lambda may only capture *effectively final* variables, so you can't assign to a plain local from inside it; but you can modify an array element.
- **L58–66** `Platform.runLater(() -> { try { run(...) } catch (Exception e) { failure[0] = e; } finally { done.countDown(); } })` — run the real work **on the FX thread** (needed because stage-boundary renders use `Canvas.snapshot`), record any exception, always release the latch.
- **L68** `done.await()` — main thread waits for completion. **L69** `Platform.exit()` — shut JavaFX down. **L71–73** rethrow any failure on the main thread.

## 2.3 The actual run

```java
// app/HeadlessRunner.java  (lines 76-134)
 76 |     /**
 77 |      * Runs on the FX Application Thread (started via Platform.runLater)
 78 |      * because EvolutionRunner's stage-boundary renders use a JavaFX
 79 |      * Canvas snapshot, which requires that thread.
 80 |      */
 81 |     private static void run(
 82 |             int generations,
 83 |             String targetPath,
 84 |             String outputPath,
 85 |             InitMode initMode
 86 |     ) throws IOException {
 87 | 
 88 |         Image targetImage = new Image(
 89 |                 targetPath, CANVAS_WIDTH, CANVAS_HEIGHT, false, true);
 90 | 
 91 |         TargetImageSampler targetSampler = new TargetImageSampler(
 92 |                 targetImage, (int) CANVAS_WIDTH, (int) CANVAS_HEIGHT);
 93 | 
 94 |         String runLabel = initMode == InitMode.RANDOM ? "random" : "biased";
 95 | 
 96 |         FitnessLogger logger =
 97 |                 new FitnessLogger("fitness_log_" + runLabel + ".csv");
 98 | 
 99 |         EvolutionRunner runner = new EvolutionRunner(
100 |                 targetSampler, CANVAS_WIDTH, CANVAS_HEIGHT, null, 0.0,
101 |                 initMode, runLabel, logger);
102 | 
103 |         long startMillis = System.currentTimeMillis();
104 | 
105 |         int generation = 0;
106 | 
107 |         for (; generation < generations; generation++) {
108 | 
109 |             if (!runner.step()) {
110 |                 System.out.println(
111 |                         "Perfect match reached at generation "
112 |                         + generation + "; stopping early.");
113 |                 break;
114 |             }
115 | 
116 |             if (generation % 50 == 0) {
117 | 
118 |                 long elapsedSec =
119 |                         (System.currentTimeMillis() - startMillis) / 1000;
120 | 
121 |                 System.out.println(
122 |                         "Generation " + generation
123 |                         + " (" + elapsedSec + "s elapsed)");
124 |             }
125 |         }
126 | 
127 |         saveImage(runner.getPreviewImage(), outputPath);
128 | 
129 |         logger.close();
130 | 
131 |         System.out.println(
132 |                 "Ran " + generation + " generation(s). Saved best-so-far"
133 |                 + " painting to " + outputPath);
134 |     }
```
- **L88–89** load the target at 800×600. **L91–92** build the sampler.
- **L94** `runLabel = "random"` or `"biased"`.
- **L96–97** `new FitnessLogger("fitness_log_" + runLabel + ".csv")` — separate CSV per mode.
- **L99–101** `new EvolutionRunner(sampler, 800, 600, null /*no ROI*/, 0.0 /*no painterly*/, initMode, runLabel, logger)` — so headless runs measure **pure accuracy** (slider 0, no ROI).
- **L103** start time. **L105–125** loop `generation = 0 … generations−1`:
  - **L109–114** `if (!runner.step())` → perfect match → print and `break`.
  - **L116–123** every **50** generations print progress with elapsed seconds.
- **L127** `saveImage(runner.getPreviewImage(), outputPath)` — render the current best in full detail and save as PNG.
- **L129** close the logger. **L131–133** final message.

## 2.4 Saving a PNG without `javafx-swing`

```java
// app/HeadlessRunner.java  (lines 136-162)
136 |     /**
137 |      * Manual JavaFX Image -> BufferedImage -> PNG path, since this
138 |      * project only depends on javafx-controls (no javafx-swing, so
139 |      * SwingFXUtils isn't available).
140 |      */
141 |     private static void saveImage(
142 |             Image image,
143 |             String outputPath
144 |     ) throws IOException {
145 | 
146 |         int width = (int) Math.round(image.getWidth());
147 |         int height = (int) Math.round(image.getHeight());
148 | 
149 |         BufferedImage buffered = new BufferedImage(
150 |                 width, height, BufferedImage.TYPE_INT_RGB);
151 | 
152 |         PixelReader reader = image.getPixelReader();
153 | 
154 |         for (int y = 0; y < height; y++) {
155 |             for (int x = 0; x < width; x++) {
156 |                 buffered.setRGB(x, y, reader.getArgb(x, y));
157 |             }
158 |         }
159 | 
160 |         ImageIO.write(buffered, "png", new File(outputPath));
161 |     }
162 | }
```
- **L136–140 Javadoc:** "Manual JavaFX Image → BufferedImage → PNG path, since this project only depends on javafx-controls (no javafx-swing, so SwingFXUtils isn't available)."
- **L146–147** width/height (`Math.round` → int).
- **L149–150** new `BufferedImage` (`TYPE_INT_RGB`).
- **L152–158** copy every pixel with `reader.getArgb(x, y)` → `buffered.setRGB(x, y, argb)`.
- **L160** `ImageIO.write(buffered, "png", new File(outputPath))` — standard Java image writer.

---

## Likely questions
- *What is `Platform.runLater`?* Schedules a Runnable to run later on the JavaFX Application Thread — the only thread allowed to touch the scene graph and (here) `Canvas.snapshot`.
- *Why does `Main` step both runs in lock-step?* Fair, same-effort visual and numerical comparison.
- *Why are the two runners comparable?* Same target, same seed (hence same brush and RNG stream start), same stage schedule, same mutation controller; only `InitMode` differs. (Remember the nuance: angle/colour *mutation* is target-anchored in both.)
- *Why does `HeadlessRunner` exist?* Long unattended runs and reproducible batch experiments without a GUI.
- *How would you make the image path configurable?* Command-line arg (already done in `HeadlessRunner`) or a `FileChooser` in the UI.


---

# 18 — Walkthrough: `ui` and `util` packages

**Files:** `ui/ControlPanel.java` (86 lines), `ui/MainWindow.java` (286 lines), `util/FitnessLogger.java` (41 lines).

These are the *least algorithmic* files — know them well enough to explain the layout, the ROI-mask idea, and the CSV log, but the examiners' main focus will be elsewhere.

**Theory you need:** JavaFX scene graph (Stage → Scene → Node tree), layout containers (`VBox`, `HBox`, `BorderPane`, `StackPane`, `Group`), `Canvas`, listeners/lambdas, `snapshot`.

---

# 1. `ControlPanel.java` — the sidebar

```java
// ui/ControlPanel.java  (lines 1-59)
 1 | package src.ui;
 2 | 
 3 | import javafx.geometry.Insets;
 4 | import javafx.scene.control.Button;
 5 | import javafx.scene.control.Label;
 6 | import javafx.scene.control.Slider;
 7 | import javafx.scene.layout.VBox;
 8 | 
 9 | /**
10 |  * Sidebar controls: ROI brush size, mask clearing, starting the
11 |  * evolution run, and a status readout.
12 |  */
13 | public class ControlPanel extends VBox {
14 | 
15 |     private final Slider brushSizeSlider;
16 |     private final Button clearMaskButton;
17 |     private final Slider styleSlider;
18 |     private final Button startButton;
19 |     private final Label statusLabel;
20 | 
21 |     public ControlPanel() {
22 | 
23 |         setSpacing(10);
24 |         setPadding(new Insets(10));
25 |         setPrefWidth(220);
26 | 
27 |         Label brushLabel = new Label("ROI brush size");
28 | 
29 |         brushSizeSlider = new Slider(5, 60, 25);
30 |         brushSizeSlider.setShowTickLabels(true);
31 | 
32 |         clearMaskButton = new Button("Clear Mask");
33 | 
34 |         Label styleLabel = new Label("Faithful ↔ Painterly");
35 | 
36 |         styleSlider = new Slider(0, 1, 0);
37 |         styleSlider.setShowTickLabels(false);
38 | 
39 |         startButton = new Button("Start Evolution");
40 | 
41 |         statusLabel = new Label(
42 |                 "Paint over the regions you want the GA to "
43 |                 + "focus on, then press Start. Unpainted areas "
44 |                 + "still get evolved, just with lower priority. "
45 |                 + "The style slider trades pixel accuracy for "
46 |                 + "fewer, bigger, more curved strokes."
47 |         );
48 |         statusLabel.setWrapText(true);
49 | 
50 |         getChildren().addAll(
51 |                 brushLabel,
52 |                 brushSizeSlider,
53 |                 clearMaskButton,
54 |                 styleLabel,
55 |                 styleSlider,
56 |                 startButton,
57 |                 statusLabel
58 |         );
59 |     }
```
- **L13** `public class ControlPanel extends VBox` — it **is** a vertical box; children are stacked top to bottom.
- **L15–19** the widgets as `final` fields so they can be exposed through getters: `brushSizeSlider`, `clearMaskButton`, `styleSlider`, `startButton`, `statusLabel`.
- **L23–25** `setSpacing(10)` (gap between children), `setPadding(new Insets(10))`, `setPrefWidth(220)` (the width `MainWindow` later subtracts when sizing the panes).
- **L27** `Label("ROI brush size")`. **L29–30** `Slider(5, 60, 25)` — min 5, max 60, initial 25 (the brush radius in pixels), tick labels shown.
- **L32** `Button("Clear Mask")`.
- **L34** `Label("Faithful ↔ Painterly")`. **L36–37** `Slider(0, 1, 0)` — **default 0 = pure accuracy**. This value becomes `painterlyWeight`.
- **L39** `Button("Start Evolution")`.
- **L41–48** `statusLabel` with explanatory text; **L48** `setWrapText(true)` so long text wraps inside 220 px.
- **L50–58** `getChildren().addAll(...)` — add all widgets in the order shown.

```java
// ui/ControlPanel.java  (lines 61-86)
61 |     public Slider getBrushSizeSlider() {
62 |         return brushSizeSlider;
63 |     }
64 | 
65 |     /**
66 |      * 0 = pure pixel-accuracy fitness (the original behaviour), 1
67 |      * = fully weighted toward "painterly" traits (fewer, longer,
68 |      * more curved strokes) alongside accuracy. See
69 |      * PyramidFitness's painterlyWeight.
70 |      */
71 |     public Slider getStyleSlider() {
72 |         return styleSlider;
73 |     }
74 | 
75 |     public Button getClearMaskButton() {
76 |         return clearMaskButton;
77 |     }
78 | 
79 |     public Button getStartButton() {
80 |         return startButton;
81 |     }
82 | 
83 |     public Label getStatusLabel() {
84 |         return statusLabel;
85 |     }
86 | }
```
- **L61–63, L71–73, L75–77, L79–81, L83–85** getters. The Javadoc at L65–70 documents the slider semantic: 0 = pure pixel accuracy, 1 = fully weighted toward painterly traits.

---

# 2. `MainWindow.java` — layout, ROI mask, live panes

## 2.1 Fields

```java
// ui/MainWindow.java  (lines 32-48)
32 | public class MainWindow {
33 | 
34 |     private final double canvasWidth;
35 |     private final double canvasHeight;
36 | 
37 |     private final Canvas maskCanvas;
38 |     private final ImageView targetView;
39 |     private final StackPane targetStack;
40 |     private final ImageView liveViewBiased;
41 |     private final ImageView liveViewRandom;
42 |     private final Label fitnessLabelBiased;
43 |     private final Label fitnessLabelRandom;
44 |     private final ControlPanel controlPanel;
45 | 
46 |     private final Stage stage;
47 | 
48 |     private double brushRadius = 25;
```
- **L34–35** canvas size (800×600).
- **L37** `maskCanvas` — a transparent `Canvas` placed **on top of** the target image; the user paints on it.
- **L38–39** `targetView` (`ImageView` showing the target) and `targetStack` (a `StackPane` that overlays the mask on the image).
- **L40–41** `liveViewBiased`, `liveViewRandom` — `ImageView`s for the two evolving paintings.
- **L42–43** labels that display each run's fitness.
- **L44** `controlPanel`. **L46** `stage`. **L48** `brushRadius = 25` (updated by the slider).

## 2.2 Constructor: building the scene

```java
// ui/MainWindow.java  (lines 50-83)
50 |     public MainWindow(
51 |             Stage stage,
52 |             Image targetImage,
53 |             double canvasWidth,
54 |             double canvasHeight
55 |     ) {
56 | 
57 |         this.stage = stage;
58 |         this.canvasWidth = canvasWidth;
59 |         this.canvasHeight = canvasHeight;
60 | 
61 |         this.controlPanel = new ControlPanel();
62 | 
63 |         this.targetView = new ImageView(targetImage);
64 |         targetView.setFitWidth(canvasWidth);
65 |         targetView.setFitHeight(canvasHeight);
66 |         targetView.setPreserveRatio(false);
67 | 
68 |         this.maskCanvas = new Canvas(canvasWidth, canvasHeight);
69 |         clearMask();
70 | 
71 |         maskCanvas.setOnMouseDragged(this::paintAt);
72 |         maskCanvas.setOnMousePressed(this::paintAt);
73 | 
74 |         controlPanel.getBrushSizeSlider()
75 |                 .valueProperty()
76 |                 .addListener((obs, oldVal, newVal) ->
77 |                         brushRadius = newVal.doubleValue());
78 | 
79 |         controlPanel.getClearMaskButton()
80 |                 .setOnAction(event -> clearMask());
81 | 
82 |         this.targetStack =
83 |                 new StackPane(targetView, maskCanvas);
```
- **L57–59** store stage and size. **L61** create the control panel.
- **L63–66** target `ImageView` forced to the canvas size (`setPreserveRatio(false)`).
- **L68–69** the mask `Canvas` and `clearMask()` to make it empty.
- **L71–72** mouse handlers: **dragged** and **pressed** both call `paintAt` → painting works while dragging and on a single click. `this::paintAt` is a method reference.
- **L74–77** a **listener** on the brush-size slider's `valueProperty()`: `(observable, old, new) -> brushRadius = new.doubleValue()` — JavaFX **properties** notify listeners when a value changes.
- **L79–80** "Clear Mask" button → `clearMask()`.
- **L82–83** `targetStack = new StackPane(targetView, maskCanvas)` — children are layered; the later child (the mask) is drawn **on top**.

```java
// ui/MainWindow.java  (lines 85-147)
 85 |         /*
 86 |          * Canvas has no fitWidth/fitHeight like ImageView, so it's
 87 |          * scaled to fit via a transform instead. Wrapped in a
 88 |          * Group (rather than scaling targetStack directly inside
 89 |          * leftPane) because a Group's own layout bounds are
 90 |          * computed from its children's *transformed* bounds, so
 91 |          * the surrounding VBox/HBox lay out around the scaled-down
 92 |          * size instead of the original 1:1 canvas size.
 93 |          */
 94 |         Group targetGroup = new Group(targetStack);
 95 | 
 96 |         this.liveViewBiased = new ImageView();
 97 |         liveViewBiased.setPreserveRatio(false);
 98 | 
 99 |         this.liveViewRandom = new ImageView();
100 |         liveViewRandom.setPreserveRatio(false);
101 | 
102 |         this.fitnessLabelBiased = new Label("fitness: -");
103 |         this.fitnessLabelRandom = new Label("fitness: -");
104 | 
105 |         StackPane liveStackBiased = new StackPane(liveViewBiased);
106 |         liveStackBiased.setStyle("-fx-background-color: #1e1e1e;");
107 | 
108 |         StackPane liveStackRandom = new StackPane(liveViewRandom);
109 |         liveStackRandom.setStyle("-fx-background-color: #1e1e1e;");
110 | 
111 |         VBox leftPane = new VBox(8, new Label("Target"), targetGroup);
112 |         leftPane.setAlignment(Pos.CENTER);
113 | 
114 |         VBox middlePane = new VBox(8,
115 |                 new Label("Biased Init (target-informed)"),
116 |                 liveStackBiased,
117 |                 fitnessLabelBiased);
118 |         middlePane.setAlignment(Pos.CENTER);
119 | 
120 |         VBox rightPane = new VBox(8,
121 |                 new Label("Random Init"),
122 |                 liveStackRandom,
123 |                 fitnessLabelRandom);
124 |         rightPane.setAlignment(Pos.CENTER);
125 | 
126 |         HBox imagesRow = new HBox(30, leftPane, middlePane, rightPane);
127 |         imagesRow.setAlignment(Pos.CENTER);
128 |         imagesRow.setPadding(new Insets(20));
129 | 
130 |         BorderPane root = new BorderPane();
131 |         root.setCenter(imagesRow);
132 |         root.setRight(controlPanel);
133 | 
134 |         Scene scene = new Scene(root);
135 | 
136 |         scene.widthProperty().addListener((obs, oldVal, newVal) ->
137 |                 applyResponsiveSizing(newVal.doubleValue(), scene.getHeight()));
138 | 
139 |         scene.heightProperty().addListener((obs, oldVal, newVal) ->
140 |                 applyResponsiveSizing(scene.getWidth(), newVal.doubleValue()));
141 | 
142 |         stage.setTitle("Evolutionary Art");
143 |         stage.setScene(scene);
144 |         stage.setMaximized(true);
145 | 
146 |         applyResponsiveSizing(scene.getWidth(), scene.getHeight());
147 |     }
```
- **L85–94 comment:** `Canvas` has no `fitWidth/fitHeight` (unlike `ImageView`), so the target stack is scaled via a **transform**. It's wrapped in a `Group` because "a Group's own layout bounds are computed from its children's *transformed* bounds, so the surrounding VBox/HBox lay out around the scaled-down size instead of the original 1:1 canvas size."
- **L96–100** the two live `ImageView`s (no image yet).
- **L102–103** fitness labels start as `"fitness: -"`.
- **L105–109** each live view in a `StackPane` with a dark background `#1e1e1e` (CSS via `setStyle`).
- **L111–124** three columns as `VBox`es (8 px spacing, centred): **Target**, **Biased Init (target-informed)**, **Random Init**, each with a title label (and fitness label for the two live ones).
- **L126–128** `HBox imagesRow(30, left, middle, right)` — the three columns side by side with 30 px gaps, centred, 20 px padding.
- **L130–132** `BorderPane root` — `setCenter(imagesRow)`, `setRight(controlPanel)`.
- **L134** `Scene scene = new Scene(root)`.
- **L136–140** listeners on **scene width and height**: whenever the window is resized, call `applyResponsiveSizing`.
- **L142–144** title "Evolutionary Art", set the scene, **maximise**.
- **L146** initial sizing call.

## 2.3 Responsive sizing

```java
// ui/MainWindow.java  (lines 149-202)
149 |     /**
150 |      * Sizes the target pane and both live-painting panes so all
151 |      * three, plus the control panel, fit side by side within the
152 |      * current window instead of the fixed 800x600-per-pane layout
153 |      * overflowing it. Keeps each pane at the canvas's 4:3 aspect
154 |      * ratio and never scales up past the canvas's native
155 |      * resolution (only down), so a maximized window doesn't
156 |      * upscale the painting into blurriness.
157 |      */
158 |     private void applyResponsiveSizing(double sceneWidth, double sceneHeight) {
159 | 
160 |         if (sceneWidth <= 0 || sceneHeight <= 0) {
161 |             return;
162 |         }
163 | 
164 |         double paneCount = 3;
165 |         double paneSpacing = 30;
166 |         double rowHorizontalPadding = 40;
167 | 
168 |         double availableWidth =
169 |                 sceneWidth
170 |                 - controlPanel.getPrefWidth()
171 |                 - rowHorizontalPadding
172 |                 - paneSpacing * (paneCount - 1);
173 | 
174 |         // Title label + fitness label + VBox spacing above/below
175 |         // each pane's image.
176 |         double perPaneChromeHeight = 70;
177 |         double rowVerticalPadding = 40;
178 | 
179 |         double availableHeight =
180 |                 sceneHeight - rowVerticalPadding - perPaneChromeHeight;
181 | 
182 |         double aspect = canvasHeight / canvasWidth;
183 | 
184 |         double paneWidth = Math.min(
185 |                 availableWidth / paneCount,
186 |                 availableHeight / aspect);
187 | 
188 |         // Never smaller than a usable minimum, never upscaled
189 |         // past the canvas's native resolution.
190 |         paneWidth = Math.max(120, Math.min(paneWidth, canvasWidth));
191 | 
192 |         double paneHeight = paneWidth * aspect;
193 | 
194 |         targetStack.setScaleX(paneWidth / canvasWidth);
195 |         targetStack.setScaleY(paneHeight / canvasHeight);
196 | 
197 |         liveViewBiased.setFitWidth(paneWidth);
198 |         liveViewBiased.setFitHeight(paneHeight);
199 | 
200 |         liveViewRandom.setFitWidth(paneWidth);
201 |         liveViewRandom.setFitHeight(paneHeight);
202 |     }
```
- **L149–157 Javadoc:** make the three panes + control panel fit side by side; keep 4:3; **never upscale beyond native 800 px** (only down) so a maximised window doesn't blur.
- **L160–162** guard: ignore a zero/negative scene size (happens before layout).
- **L164–166** `paneCount = 3`, `paneSpacing = 30`, `rowHorizontalPadding = 40`.
- **L168–172** `availableWidth = sceneWidth − controlPanelWidth − padding − spacing × 2`.
- **L176–180** `availableHeight = sceneHeight − verticalPadding − 70` (70 px reserved for title + fitness labels).
- **L182** `aspect = height/width = 0.75`.
- **L184–186** `paneWidth = min(availableWidth/3, availableHeight/aspect)` — the largest pane that fits both horizontally and vertically.
- **L190** clamp: at least 120 px, at most 800 px.
- **L192** `paneHeight = paneWidth × aspect`.
- **L194–195** scale the target stack by `paneWidth/800` (X) and `paneHeight/600` (Y).
- **L197–201** set `fitWidth/fitHeight` on the two live views.

## 2.4 The ROI mask: painting and reading it

```java
// ui/MainWindow.java  (lines 204-259)
204 |     private void paintAt(MouseEvent event) {
205 | 
206 |         GraphicsContext gc = maskCanvas.getGraphicsContext2D();
207 | 
208 |         gc.setFill(Color.color(1.0, 0.2, 0.2, 0.15));
209 | 
210 |         gc.fillOval(
211 |                 event.getX() - brushRadius,
212 |                 event.getY() - brushRadius,
213 |                 brushRadius * 2,
214 |                 brushRadius * 2
215 |         );
216 |     }
217 | 
218 |     private void clearMask() {
219 | 
220 |         GraphicsContext gc = maskCanvas.getGraphicsContext2D();
221 | 
222 |         gc.clearRect(0, 0, canvasWidth, canvasHeight);
223 |     }
224 | 
225 |     /**
226 |      * Reads the painted overlay's accumulated alpha as a
227 |      * per-pixel fitness weight: 1.0 where untouched, higher
228 |      * where the user painted more (repeated brushing stacks the
229 |      * translucent fill, so weight there increases gradually up
230 |      * to a cap).
231 |      */
232 |     public double[][] extractRoiWeight() {
233 | 
234 |         WritableImage snapshot = new WritableImage(
235 |                 (int) canvasWidth,
236 |                 (int) canvasHeight
237 |         );
238 | 
239 |         SnapshotParameters params = new SnapshotParameters();
240 |         params.setFill(Color.TRANSPARENT);
241 | 
242 |         maskCanvas.snapshot(params, snapshot);
243 | 
244 |         PixelReader reader = snapshot.getPixelReader();
245 | 
246 |         double[][] weight =
247 |                 new double[(int) canvasHeight][(int) canvasWidth];
248 | 
249 |         for (int y = 0; y < canvasHeight; y++) {
250 |             for (int x = 0; x < canvasWidth; x++) {
251 | 
252 |                 double alpha = reader.getColor(x, y).getOpacity();
253 | 
254 |                 weight[y][x] = 1.0 + alpha * 4.0;
255 |             }
256 |         }
257 | 
258 |         return weight;
259 |     }
```
- **L204–216 `paintAt(MouseEvent)`**
  - **L208** `setFill(Color.color(1.0, 0.2, 0.2, 0.15))` — **translucent red** (alpha 0.15).
  - **L210–215** `fillOval(x − r, y − r, 2r, 2r)` — a filled circle (an oval inside the bounding box) centred on the mouse. Because alpha is only 0.15, **painting repeatedly over the same spot builds up opacity** gradually.
- **L218–223 `clearMask`** — `clearRect` over the full canvas.
- **L225–231 Javadoc:** the accumulated alpha is read as a per-pixel fitness weight — "1.0 where untouched, higher where the user painted more … up to a cap".
- **L232–259 `extractRoiWeight`:**
  - **L234–237** make a `WritableImage` the size of the canvas.
  - **L239–240** `SnapshotParameters` with a **transparent** fill (so unpainted areas have alpha 0, not white).
  - **L242** `maskCanvas.snapshot(params, snapshot)` — rasterise the mask.
  - **L246–247** `weight[600][800]` (row-major `[y][x]`).
  - **L249–256** for each pixel: `alpha = reader.getColor(x,y).getOpacity()`; **`weight = 1.0 + alpha × 4.0`** → range **1.0 (untouched) … 5.0 (fully opaque)**.
  - Weights after *n* dabs: alpha = 1 − 0.85ⁿ → 1 dab: weight 1.6; 3 dabs: ≈ 2.5; 10 dabs: ≈ 4.2. Errors in painted regions count up to **5×** more in `PyramidFitness`.

**Why a painted mask?** An **interactive** way to tell the optimiser what matters ("this face region is important") with no change to the GA — it only changes the fitness weights.

## 2.5 Live-pane updates

```java
// ui/MainWindow.java  (lines 261-286)
261 |     public ControlPanel getControlPanel() {
262 |         return controlPanel;
263 |     }
264 | 
265 |     /**
266 |      * Pushes the current best-so-far (or the final result) of the
267 |      * target-informed ("biased" init) run into its live pane.
268 |      */
269 |     public void updateBiasedPainting(Image image, double fitness) {
270 |         liveViewBiased.setImage(image);
271 |         fitnessLabelBiased.setText(String.format("fitness: %.4f", fitness));
272 |     }
273 | 
274 |     /**
275 |      * Pushes the current best-so-far (or the final result) of the
276 |      * fully-random-init run into its live pane.
277 |      */
278 |     public void updateRandomPainting(Image image, double fitness) {
279 |         liveViewRandom.setImage(image);
280 |         fitnessLabelRandom.setText(String.format("fitness: %.4f", fitness));
281 |     }
282 | 
283 |     public void show() {
284 |         stage.show();
285 |     }
286 | }
```
- **L261–263** getter for the control panel (used by `Main` to find the Start button).
- **L269–272 `updateBiasedPainting(image, fitness)`** — `setImage(image)` and set the label with `String.format("fitness: %.4f", fitness)` (4 decimal places).
- **L278–281** same for the random pane.
- **L283–285 `show()`** → `stage.show()`.

---

# 3. `FitnessLogger.java` — the CSV log

```java
// util/FitnessLogger.java  (lines 1-41)
 1 | package src.util;
 2 | 
 3 | import java.io.FileWriter;
 4 | import java.io.IOException;
 5 | import java.io.PrintWriter;
 6 | 
 7 | /**
 8 |  * Appends fitness-per-generation rows to a CSV file so runs can
 9 |  * be turned into convergence plots for the report.
10 |  */
11 | public class FitnessLogger implements AutoCloseable {
12 | 
13 |     private final PrintWriter writer;
14 | 
15 |     public FitnessLogger(String filePath) {
16 | 
17 |         try {
18 |             writer = new PrintWriter(new FileWriter(filePath, false));
19 |             writer.println("mode,generation,fitness");
20 |             writer.flush();
21 | 
22 |         } catch (IOException e) {
23 |             throw new RuntimeException(
24 |                     "Could not open fitness log: " + filePath, e);
25 |         }
26 |     }
27 | 
28 |     public synchronized void log(
29 |             String mode,
30 |             int generation,
31 |             double fitness
32 |     ) {
33 |         writer.println(mode + "," + generation + "," + fitness);
34 |         writer.flush();
35 |     }
36 | 
37 |     @Override
38 |     public void close() {
39 |         writer.close();
40 |     }
41 | }
```
- **L7–10 Javadoc:** "Appends fitness-per-generation rows to a CSV file so runs can be turned into convergence plots for the report." (Note: the code actually **truncates** — see L18.)
- **L11** `implements AutoCloseable` — allows try-with-resources (`close()` is provided at L37).
- **L13** `final PrintWriter writer`.
- **L15–26 constructor:**
  - **L18** `new PrintWriter(new FileWriter(filePath, false))` — `false` = **do not append** → the file is **overwritten** each run.
  - **L19–20** write the header `mode,generation,fitness` and `flush()`.
  - **L22–25** `IOException` → rethrown as an unchecked `RuntimeException` with the file name (so the UI/CLI fails loudly if the file can't be opened).
- **L28–35 `log(mode, generation, fitness)`** — **`synchronized`** (only one thread at a time): both runners share one logger, and this keeps a row from being interleaved with another. Writes `mode,generation,fitness` and **flushes every row**, so the CSV is up to date even if the program is killed (important for long runs).
- **L37–40 `close()`**.

**Resulting file format** (e.g. `fitness_log_init_comparison.csv`):
```
mode,generation,fitness
biased-stage0,1,0.1477157504025608
random-stage0,1,0.1583266706...
```
Use it to plot **fitness vs generation**, one line per `biased`/`random` (strip the `-stageN` suffix).


---

# 19 — Build and run: `pom.xml`, folders, how to launch

## 1. `pom.xml` explained

```xml
<groupId>za.ac.uj.honours</groupId>           <!-- reverse-domain group id (University of Johannesburg, Honours) -->
<artifactId>evolving-art-algorithm</artifactId>
<version>1.0-SNAPSHOT</version>               <!-- SNAPSHOT = in development -->

<properties>
    <maven.compiler.release>21</maven.compiler.release>   <!-- compile for Java 21 -->
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <javafx.version>21.0.4</javafx.version>
</properties>

<dependencies>
    <dependency>                                           <!-- the ONLY external library -->
        <groupId>org.openjfx</groupId>
        <artifactId>javafx-controls</artifactId>          <!-- brings javafx-graphics + javafx-base transitively -->
        <version>${javafx.version}</version>
    </dependency>
</dependencies>

<build><plugins><plugin>
    <groupId>org.openjfx</groupId>
    <artifactId>javafx-maven-plugin</artifactId>
    <version>0.0.8</version>
    <configuration><mainClass>src.app.Main</mainClass></configuration>   <!-- `mvn javafx:run` launches Main -->
</plugin></plugins></build>
```

- **Maven** = build tool: downloads dependencies, compiles, packages.
- **Only `javafx-controls`** is required. That is why `FastCanvasRenderer` and `HeadlessRunner` hand-write the JavaFX↔`BufferedImage` pixel copy instead of using `SwingFXUtils` (which needs `javafx-swing`).
- **Package name `src`**: the code's packages start with `src.` (`src.app`, `src.model` …) because the source folder `src/main/java/src/…` was used as the package root. Unusual, but legal; the main class is therefore `src.app.Main`.

## 2. Folder map of the project directory

| Path | What it is |
|---|---|
| `src/main/java/src/**` | All source code (27 files) |
| `pom.xml` | Maven build |
| `target/`, `bin/` | Compiled classes (build outputs, safe to ignore) |
| `cp.txt` | A saved Java classpath (list of JavaFX jars in `~/.m2`) used for manual `java -cp` launches |
| `.vscode/launch.json`, `settings.json` | VS Code run configuration |
| `fitness_log.csv` | Older log from an earlier version of the pipeline (labels `GA-stageN`, ~255 stages, 5,086 generations) |
| `fitness_log_init_comparison.csv` | **Main experimental data**: biased vs random, 29,865 generations each |
| `hs_err_pid37204.log` | JVM crash report: *Out of Memory Error* — the crash that motivated buffer reuse |

## 3. How to run

**GUI (the live biased-vs-random comparison):**
```
mvn javafx:run
```
Paint the ROI if desired, set the style slider, press **Start Evolution**.

**From VS Code:** the *"Launch Main"* configuration in `.vscode/launch.json` runs `src.app.Main` with `--module-path` pointing at the JavaFX 21.0.4 jars in `~/.m2` and `--add-modules javafx.base,javafx.controls,javafx.graphics` (JavaFX is not bundled with the JDK, so it must be put on the module path explicitly). `settings.json` gives the Java language server `-Xmx4G`.

**Headless (batch run):**
```
java -cp <classpath from cp.txt>;target/classes src.app.HeadlessRunner 2000 file:C:/path/image.jpg out.png biased
```
(args: generations, image URL, output PNG, `biased`|`random`).

> Before presenting: confirm the hard-coded image path `C:/Users/matlo/Downloads/imaget.jpg` exists on the machine you'll demo on (`Main.java` line 22 and `HeadlessRunner.java` line 37).

## 4. Suggested live-demo script (3–4 minutes)

1. Show the window: target (left), biased (middle), random (right).
2. **Paint a few dabs** over a region of interest (e.g. a face) → "this raises fitness weight there up to 5×".
3. Leave the slider at 0 (faithful) and press **Start**.
4. Narrate while it runs: "each step is one GA generation; both runs advance in lock-step".
5. Point at the fitness labels: informed pulls ahead early and the gap persists.
6. After ~1–2 minutes, show a plot built from `fitness_log_init_comparison.csv` (biased ≈ 0.065 vs random ≈ 0.155 at the plateau).
7. Mention headless mode and parallel evaluation.


---

# 90 — Presentation Q&A Bank

**How to use:** cover the answer, say yours out loud, compare. Answers are written to be *speakable* in 20–40 seconds. Questions are grouped by theme; the ones marked ★ are the most likely.

---

## A. The big picture

**★ Q1. What does your project do?**
It uses a genetic algorithm to evolve a set of brush strokes that, painted in order on a canvas, approximate a target photograph. Each stroke has position, angle, length, curvature, colour, opacity and a texture seed. Fitness is a multi-resolution pixel error against the target; lower is better.

**★ Q2. Why is this an optimisation problem, and why a GA?**
Decision variables = the strokes, objective = pixel error to minimise. The mapping from strokes to pixels is non-differentiable (alpha compositing, overdraw order, anti-aliasing), the genome is variable-length and order-dependent, and the landscape is rugged — so gradient methods don't apply and a population-based metaheuristic does.

**Q3. What is novel/interesting about it?**
Three things: (1) target-informed stroke creation using a Sobel edge-flow field and local colour; (2) a coarse-to-fine layered schedule with frozen backgrounds; (3) adaptive mutation control — plus a controlled A/B experiment showing the informed initialisation roughly halves the final error.

**Q4. What is the genome? The phenotype?**
Genome = `Individual` = ordered list of `BrushStroke`s. Phenotype = the painted image produced by rendering them in list order.

**Q5. Is lower or higher fitness better?**
Lower. Fitness is an error. Selection therefore picks the *minimum* in the tournament (`candidate.getFitness() < best.getFitness()`).

---

## B. Representation

**★ Q6. Why is paint order part of the genome?**
Strokes overdraw each other (painter's algorithm), so order changes the picture. `swapStrokes` mutation makes it evolvable.

**Q7. Why a variable-length genome?**
So evolution can choose how many strokes to use (add/delete mutation) — a structural property value-mutation can't change. Cost: standard fixed-length crossover doesn't apply, hence the custom spatial crossover.

**Q8. Why does every stroke share one `Brush`?**
The brush is the *tool*, not the thing being optimised, and it's immutable after construction, so sharing is safe and saves memory. Only stroke parameters are genes.

**Q9. Why does `BrushStroke` have a seed gene?**
So the bristle texture is a deterministic function of the genome (the renderer's RNG is seeded by it), and so evolution can search over textures. It's mutated by a full re-roll because neighbouring integer seeds aren't "nearby" in any meaningful way.

**Q10. Why are opacities so low (0.05–0.25, capped at 0.4)?**
So strokes accumulate like glazes and mix colour smoothly. Each stroke makes a small change to the image, so the fitness landscape is smoother and no single stroke can wipe out everything beneath it.

---

## C. Fitness

**★ Q11. Write down your fitness function.**
For each pyramid level ℓ ≥ minLevel: E_ℓ = Σ w·(0.299ΔR²+0.587ΔG²+0.114ΔB²) / Σ w, using box-filter-downsampled target and candidate. Fitness = Σ_ℓ E_ℓ (+ painterlyWeight·0.05·penalty). Four levels: ÷1, ÷2, ÷4, ÷8.

**★ Q12. Why a pyramid instead of plain MSE?**
Plain full-resolution MSE gives a weak signal for large-scale composition: a feature shifted by a few pixels looks totally wrong pixel-by-pixel. Coarser levels still overlap, so error falls smoothly as the layout improves. Summing levels gives both a coarse "where things go" gradient and fine detail — it smooths the fitness landscape.

**Q13. Why divide each level by the total weight?**
So each level is a weighted *mean* in [0,1]. Otherwise the 800×600 level would outweigh the 100×75 level by 64× just by having more pixels, and ROI weights would change the overall scale.

**Q14. Why luma weights on the channels?**
Perceptual importance (ITU-R BT.601): green > red > blue. Errors in channels the eye is more sensitive to count more.

**★ Q15. Why does fitness jump up at the start of each stage — is something wrong?**
No. The number of summed pyramid levels changes (2 → 3 → 4 in stages 0–2), a fresh batch of random strokes is painted on top, and the frozen background was rendered in full bristle detail while fitness uses the proxy renderer. The runner explicitly prints that stage fitnesses aren't comparable across a pyramid-level change; and `previousGenerationFitness` is reset at stage start so the adaptation logic never compares across that jump.

**Q16. What does `minLevel` do?**
Skips finer pyramid levels. Early stages (huge strokes) only compare coarse levels: faster (the full-res level is the most expensive) and a better signal while strokes are big.

**Q17. How does the ROI work?**
The user paints a translucent mask; its alpha becomes weight = 1 + 4·alpha (1…5), downsampled per level and multiplied into the error. No change to the GA.

**Q18. What is the painterly penalty?**
A soft penalty (penalty method) = painterlyWeight × 0.05 × mean of three clamped terms: too many strokes (> 60), too short (< 110 avg), too straight (< 0.35 avg |curvature|). The slider lets the user trade accuracy for painterliness. In my logged experiments the slider was 0, so it was off.

**Q19. Why is `PixelFitness` still in the code?**
It's the first version (single-resolution, JavaFX-based, unnormalised). Kept as a baseline; `PyramidFitness` replaced it.

**Q20. Is MSE the right metric?**
It's cheap and standard, but not perceptually uniform. Lab colour distance or SSIM would be better. I'd mention this as future work.

---

## D. Operators

**★ Q21. Explain tournament selection and your choice of k.**
Pick k=3 individuals uniformly at random (with replacement), return the best. With N=20 the best individual wins a tournament ≈14 % of the time (1−(19/20)³), the worst ≈0.0125 %. It only needs comparisons, so it's immune to the stage-dependent fitness scale; cost O(k); one pressure parameter. k=3 is a conventional moderate value — not exhaustively tuned.

**★ Q22. Why spatial crossover rather than one-point?**
Stroke index has no spatial meaning, so one-point splices unrelated marks and mostly disrupts good partial solutions. But fitness is spatially decomposable — an area's error depends mainly on strokes in that area — so "all strokes in a region" is a real building block. Spatial crossover cuts the canvas with a random line and takes each parent's strokes from one side. (One-point is still in the repo as the baseline.)

**Q23. How do you make sure the dividing line actually cuts the canvas?**
The offset is drawn uniformly between the minimum and maximum projection of the four canvas corners on the line's normal.

**Q24. Can the child have a different number of strokes from the parents?**
Yes — it's however many land on each side. That's fine because the genome is variable-length.

**★ Q25. List your mutation operators.**
Seven parametric: position (σ 20 px), angle (re-anchor to target flow ± 15°), length (σ 15, clamp 5–200), colour (re-sample target ± 0.05), opacity (σ 0.05, clamp 0–0.4), seed (re-roll), curvature (σ 0.15, clamp ±0.9). Three structural: add stroke, delete stroke (if > 20), swap paint order. Parametric σ's are multiplied by `mutationSigmaScale`.

**Q26. Why Gaussian mutation?**
Real-valued genes; small steps likely, large steps possible — a good local/global balance, as in Evolution Strategies.

**Q27. Why do angle and colour mutation re-anchor to the target instead of drifting?**
It injects domain knowledge into the operator so strokes don't have to find the right orientation/colour by a blind random walk. Trade-off: more exploitative, less random.

**Q28. Why does mutation only touch ~10 % of the strokes?**
`mutationRate = 0.10` per stroke keeps each child close to its parents (small steps in the search space) and one random operator is applied per chosen stroke so changes stay attributable. The rate rises when search stagnates.

**Q29. What is elitism and why only one elite?**
The best individual is copied unchanged into the next generation so best fitness never worsens. One of 20 (5 %) is a light touch that keeps diversity. Evidence: in my log there are zero within-stage increases in best fitness across ≈ 30,000 generations.

---

## E. Strategy (stages & adaptation)

**★ Q30. Why coarse-to-fine stages?**
Constant, small search space (≤ 200 strokes) however many strokes are on the canvas; cheaper evaluation; mirrors how painters block in then detail; and matches Hertzmann's painterly-rendering layers of decreasing brush size.

**★ Q31. What is the drawback of freezing?**
It's greedy: earlier stages can never be revised. A final global polish stage or non-greedy re-optimisation would address it.

**Q32. What carries over between stages?**
The frozen background image and the adaptive mutation parameters. The population is regenerated; the strokes of the previous stage live on only as pixels.

**★ Q33. Explain your adaptive mutation.**
Every generation: relative improvement = (prev − cur)/prev. If < 0.2 % ("stagnating"), multiply mutation rate, structural rate and σ-scale by 1.4 (capped at 0.3 / 0.25 / 1.4). Otherwise multiply by 0.85, floored at the baselines for the rates, and at 0.15 for σ (so steps get finer while improving). It's adaptive parameter control based on search feedback, similar in spirit to Rechenberg's 1/5 rule.

**Q34. Why were the ceilings lowered?**
Regressing fitness was being read as stagnation, pinning rates at the old higher ceiling, which added random strokes faster than mutation could correct them — a self-reinforcing spiral.

**Q35. Why 20 generations per stage?**
Empirical: 8 wasn't enough for freshly born strokes to be corrected before being frozen, so fitness regressed stage over stage. Not claimed optimal.

**Q36. When does the run stop?**
Only on a perfect match (fitness ≤ 1e-9), which is practically unreachable for a photo with brush strokes — so it runs until interrupted (`HeadlessRunner` takes a generation cap).

---

## F. Initialisation & the experiment

**★ Q37. What is target-informed initialisation?**
A new stroke's angle = Sobel edge-flow direction at its position (+ N(0,10°)) and its colour = target colour at that position (+ N(0,0.05) per channel). Position is uniform. It injects domain knowledge so the search starts in a good region.

**★ Q38. Why +90° on the gradient angle?**
The gradient points across an edge; a stroke should run along the edge, perpendicular to the gradient.

**★ Q39. What did your experiment show?**
Two runs, identical except for `InitMode`, advanced in lock-step for ≈ 29,865 generations. By generation 1,000 informed ≈ 0.065 vs random ≈ 0.155; best ever 0.058 vs 0.147. Informed is ≈ 2.4× lower error and gets there faster. Early-curve values aren't comparable across stage boundaries, so I compare the same generation between runs.

**★ Q40. Is that result statistically valid?**
Honestly: it's one observed run per mode, and runs aren't bit-reproducible because parallel streams share one RNG. The gap is large and persistent, but proper validation would use many seeds and a test like Wilcoxon. That's the obvious next step.

**Q41. Is the "random" baseline truly uninformed?**
Not entirely: `mutateAngle` and `mutateColor` re-anchor to the target in both modes, so the random run receives target information through mutation. The experiment isolates the effect of *birth* (initial population and add-stroke), not "any target knowledge".

**Q42. Why is the informed run "stagnating" 90 % of the time?**
By my 0.2 % per-generation rule, once the informed run reaches its plateau (~gen 1,000) improvements per generation are tiny, so the controller sits near its high-variation ceilings — the intended "keep exploring when stuck" behaviour. The random run is still improving more (stagnating ≈ 42 %).

---

## G. Engineering

**★ Q43. How is the program parallelised and why is it safe?**
Two `parallel` streams: fitness evaluation of the 20 individuals and creation of the 19 children. Evaluation is safe because tasks read shared immutable data (target pyramid, background) and write only to their own individual and to `ThreadLocal` scratch buffers. Child creation reads the old population (unmodified during the stream) and writes only its own child; `java.util.Random` is thread-safe. Downside: shared RNG contention and non-determinism.

**★ Q44. Why two renderers?**
JavaFX `Canvas.snapshot` must run on the FX Application Thread, so it can't be parallelised. A Java2D `BufferedImage` can be drawn on any thread. So fitness uses a fast Java2D proxy renderer (1 curve per stroke), while display and freezing use the detailed JavaFX renderer (20 bristles × 80 segments per stroke).

**Q45. What is `ThreadLocal` doing?**
Gives each worker thread its own scratch image and candidate-pyramid buffers, reused for every evaluation. No locks, no per-evaluation allocation. Introduced after a long run crashed with a native out-of-memory error from GC churn (`hs_err_pid37204.log`).

**Q46. Why `Platform.runLater` instead of a loop?**
A loop on the FX thread would freeze the UI; `runLater` enqueues each generation as a short task so JavaFX can repaint and handle input between steps. Parallelism happens *inside* a generation.

**Q47. Complexity per generation?**
40 fitness evaluations (the population is evaluated at the start and end — one redundant). Each evaluation = proxy render O(S·stroke area) + up to 4 box-downsamples each reading all 480 k pixels (≈ 1.9 M reads) + ≈ 640 k error operations. Selection/crossover/mutation are cheap by comparison.

**Q48. What design patterns did you use?**
Strategy (fitness/selection/crossover/mutation interfaces), Factory (`StrokeFactory`), enums for modes, dependency injection of the RNG, a stepped controller.

**Q49. What would you optimise next?**
Skip re-evaluating the elite/already-evaluated individuals; cascade the pyramid (each level from the previous) with flat arrays; per-thread seeded RNGs for reproducibility; make proxy geometry identical to the detailed render.

---

## H. Hard questions (know the weak spots)

**Q50. The proxy render and the detailed render aren't the same shape — doesn't that invalidate the fitness?**
They are close but not identical: the proxy is a curve centred on (x,y) spanning ± length/2, whereas the detailed render starts at (x,y) and extends ≈ 0.68–1.13 × length forward. The proxy is used for *ranking*, where approximate fidelity suffices (as the comment states), but it's a real approximation and a known limitation: it could cause small systematic offsets when a stage is frozen. Fix: share one geometry definition.

**Q51. Isn't the add-stroke mutation inconsistent with the stage schedule?**
Yes: it uses a hard-coded length range 20–120 regardless of the stage, so in late stages new strokes are much larger than the stage's 4–10 px range. Fix: pass the stage's current min/max length.

**Q52. Does the pyramid really use Gaussian filtering?**
No — it's a box-filter (block average) pyramid. "Gaussian-pyramid-style" in the comment refers to the multi-resolution structure. A true Gaussian pyramid would blur before decimating.

**Q53. Why does your plot flatten at ≈ 0.065?**
Greedy freezing, a fixed stroke vocabulary (low-opacity strokes of limited size/curvature), the pyramid MSE's blind spots, and diminishing returns once strokes are tiny. Options: a global polish stage, restarts, non-greedy stage handling, richer primitives.

**Q54. What if two parents are the same individual?**
Possible — two independent tournaments may pick the same winner. Crossover then yields a copy of that individual's strokes (split by line from itself), and mutation diversifies it. It's normal in GAs with small populations.

**Q55. Could `SpatialCrossover` produce an empty or tiny child?**
In principle if both parents' strokes lie on the "wrong" sides — very unlikely with ≥ 100 strokes spread across the canvas. The minimum-20 rule only guards deletion mutation.

**Q56. Why is the seed fixed (42) if runs aren't reproducible?**
It fixes the initial population and brush; the stage-level non-determinism comes from racing threads drawing from the shared RNG. The comment in `EvolutionEngine` acknowledges the trade-off. Per-thread derived seeds would restore determinism.

**Q57. What is the weakest part of your fitness function?**
RGB MSE isn't perceptually uniform, doesn't capture structure/texture (SSIM does), and the ROI mask is a coarse tool. Also fitness values across stages aren't comparable.

**Q58. Why not just use hill climbing (like the well-known "evolving Mona Lisa")?**
A GA's population and crossover let different individuals specialise in different regions and swap them (spatial crossover), and give natural parallelism. Hill climbing is a legitimate baseline — comparing both would be a good extension.

**Q59. What does "converged" mean here?**
The best-so-far fitness stops improving materially — in my logs ≈ generation 1,000 for the informed run.

**Q60. Where did the ideas come from?**
Genetic algorithms (Holland, Goldberg), tournament selection (Goldberg & Deb), Evolution-Strategy step-size adaptation (Rechenberg), and painterly rendering with multiple brush sizes along edges (Hertzmann 1998). (Confirm exact citations before slides.)

---

## I. Rapid-fire facts (be able to answer in one line)

| Question | Answer |
|---|---|
| Canvas size | 800 × 600 |
| Population size | 20 |
| Elites | 1 |
| Children per generation | 19 |
| Tournament size | 3 |
| Generations per stage | 20 |
| Stroke counts per stage | 100, 150, 200, then 200 |
| Pyramid levels | 4 (÷1, ÷2, ÷4, ÷8) |
| Brush | 20 bristles, length 45, width 2, spacing 1 → 22 px footprint |
| Bristle segments | 80 per bristle |
| Base mutation rate / structural / σ-scale | 0.10 / 0.15 / 1.0 |
| Ceilings | 0.3 / 0.25 / 1.4 |
| Growth / decay | ×1.4 / ×0.85 |
| Stagnation threshold | 0.2 % relative improvement |
| Min strokes (deletion floor) | 20 |
| Opacity at birth / cap | 0.05–0.25 / 0.4 |
| Curvature at birth σ / cap | 0.08 / ±0.9 |
| Length clamp (mutation) | 5–200 |
| Luma weights | 0.299, 0.587, 0.114 |
| ROI weight | 1 + 4·alpha |
| Painterly penalty max | 0.05 × weight |
| Seed | 42 |
| Results | informed ≈ 0.065 vs random ≈ 0.155 plateau; best 0.058 vs 0.147 |


---

# 91 — Glossary, Formulas and Parameters (one-stop reference)

## 1. Glossary

| Term | Meaning (in this project) |
|---|---|
| **Genetic Algorithm (GA)** | Population-based search using selection, crossover and mutation |
| **Metaheuristic** | General-purpose, derivative-free search strategy (GA, SA, PSO …) |
| **Genome / chromosome** | The encoded solution: an `Individual`'s ordered list of `BrushStroke`s |
| **Gene** | One parameter of a stroke (x, y, angle, length, curvature, colour, opacity, seed) |
| **Phenotype** | The rendered painting |
| **Fitness** | Score of an individual; here an *error* (lower = better) |
| **Population** | The 20 individuals evolved together |
| **Generation** | One loop: evaluate → select → crossover → mutate → replace |
| **Selection pressure** | How strongly better individuals are favoured as parents |
| **Tournament selection** | Choose k random individuals; the best of them is the parent |
| **Crossover (recombination)** | Combine two parents into a child |
| **Spatial crossover** | Cut the canvas with a random line; take each parent's strokes from one side |
| **Mutation** | Random perturbation of a child |
| **Gaussian mutation** | Add a normally distributed random number to a gene |
| **Structural mutation** | Add/delete/reorder strokes (changes genome shape) |
| **Elitism** | Copy the best individual unchanged into the next generation |
| **Exploration / exploitation** | Trying new regions vs refining good ones |
| **Premature convergence / stagnation** | Population stops improving (often in a local optimum) |
| **Adaptive parameter control** | Parameters change during the run based on feedback |
| **Local optimum** | A solution better than its neighbours but not the global best |
| **Fitness landscape** | The surface fitness defines over the search space |
| **Building-block hypothesis** | Good solutions are assembled from small good parts that crossover can combine |
| **Informed (heuristic) initialisation** | Starting individuals using domain knowledge |
| **Penalty method** | Adding a cost term for undesirable traits instead of forbidding them |
| **Coarse-to-fine** | Solve large features first, then refine details |
| **Frozen background** | Flattened best painting of a finished stage, used as the next stage's canvas |
| **Image pyramid** | The same image at successively halved resolutions |
| **Box filter** | Downsampling by averaging a block of pixels |
| **MSE** | Mean squared error |
| **Luma** | Perceptual brightness: 0.299R + 0.587G + 0.114B |
| **Sobel operator** | 3×3 gradient filters for edges |
| **Gradient** | Direction/size of fastest brightness change |
| **ROI** | Region of interest (user-painted mask weighting the error) |
| **Alpha / opacity** | Transparency of a stroke (0 transparent, 1 solid) |
| **Painter's algorithm** | Draw in order; later items cover earlier ones |
| **Quadratic Bézier** | Curve defined by start, control point, end |
| **Proxy render** | Cheap one-curve-per-stroke render used for fitness |
| **FX Application Thread** | The single JavaFX UI thread |
| **`ThreadLocal`** | Per-thread private copy of a variable |
| **Parallel stream** | Java stream processed by several threads |
| **Strategy pattern** | Interchangeable algorithms behind an interface |
| **Factory** | A method that creates objects (`StrokeFactory`) |
| **Embarrassingly parallel** | Independent tasks with no communication |

## 2. Formulas

**Position of a stroke's endpoints (proxy)**
```
θ = angle in radians
start = (x − cosθ·L/2, y − sinθ·L/2)      end = (x + cosθ·L/2, y + sinθ·L/2)
perp = (−sinθ, cosθ)                       control = (x, y) + perp · (curvature·L)
B(t) = (1−t)²·start + 2t(1−t)·control + t²·end      midpoint deviation = curvature·L / 2
```

**Brush footprint (proxy line width):** `bristleWidth + bristleCount·bristleSpacing = 2 + 20·1 = 22 px`

**Bristle placement (detailed render):** `offsetX_i = (i − count/2)·spacing`, tips `offsetY ~ N(0, 2²)`, length factor `0.75…1.25`, width factor `0.7…1.3`, angle `~ N(0, 4°²)`.
Per segment (80): `progress p = i/80`, `jitter = 0.8·sin(3πp + offsetX)`, `bend = 2p(1−p)·curvature·L`, `alpha = opacity·(1 − 0.35p)`, `segment width = bristleWidth·(0.8…1.2)`.

**Luma:** `Y = 0.299R + 0.587G + 0.114B`

**Sobel:** `Gx = (c−a) + 2(f−d) + (i−g)`, `Gy = (g−a) + 2(h−b) + (i−c)`; `gradient angle = atan2(Gy, Gx)`; **flow angle = gradient angle + 90°**.

**Pyramid fitness**
```
E_ℓ = Σ W_ℓ(p) · [0.299ΔR² + 0.587ΔG² + 0.114ΔB²]  /  Σ W_ℓ(p)         (level ℓ, box-filtered by 2^ℓ)
fitness = Σ_{ℓ=minLevel}^{3} E_ℓ  +  painterlyWeight · 0.05 · P
P = ( clamp01(n/60 − 1) + clamp01(1 − avgLen/110) + clamp01(1 − avg|κ|/0.35) ) / 3
```
Range: Σ over (4 − minLevel) levels, each ≤ 1.

**ROI weight:** `w = 1 + 4·alpha`, with `alpha = 1 − 0.85ⁿ` after n translucent dabs of alpha 0.15.

**Tournament probabilities (N, k, with replacement):** `P(best wins) = 1 − ((N−1)/N)^k`, `P(worst wins) = (1/N)^k`. For N = 20, k = 3: 14.3 % and 0.0125 %.

**Spatial crossover:** line normal `n = (cos φ, sin φ)`, φ ~ U[0, 2π); offset `o ~ U[min, max]` of corner projections; parent 1 contributes strokes with `p·n < o`, parent 2 those with `p·n ≥ o`.

**Adaptive control**
```
rel = (prev − cur)/prev
stagnating = rel < 0.002
rate  ← min(0.30, rate·1.4)  | max(0.10, rate·0.85)
srate ← min(0.25, srate·1.4) | max(0.15, srate·0.85)
σscale← min(1.4, σscale·1.4) | max(0.15, σscale·0.85)
```

**Stage schedule**
```
strokes(s)  = {100,150,200}[min(s,2)]
minLen(s)   = {80,40,15}[s]  (s<3)  else max(4,  15/1.4^(s−2))
maxLen(s)   = {220,120,60}[s](s<3)  else max(10, 60/1.4^(s−2))
minLevel(s) = {2,1,0}[min(s,2)]
global generation = 20·stage + generationInStage
```

## 3. All parameters in one table

| Parameter | Value | File : line |
|---|---|---|
| Canvas | 800 × 600 | `Main` 15–16, `HeadlessRunner` 33–34 |
| SEED | 42 | `EvolutionRunner` 52 |
| POPULATION_SIZE | 20 | `EvolutionRunner` 54 |
| GENERATIONS_PER_STAGE | 20 | `EvolutionRunner` 68 |
| STAGE_STROKE_COUNTS | 100, 150, 200 | `EvolutionRunner` 76 |
| STAGE_MIN_LENGTH / MAX_LENGTH | 80,40,15 / 220,120,60 | 77–78 |
| STAGE_LENGTH_SHRINK_FACTOR | 1.4 | 80 |
| MIN / MAX_STROKE_LENGTH_FLOOR | 4 / 10 | 81–82 |
| STAGE_MIN_PYRAMID_LEVEL | 2, 1, 0 | 94 |
| BASE rate / structural / σ-scale | 0.10 / 0.15 / 1.0 | 108–110 |
| MAX rate / structural / σ-scale | 0.3 / 0.25 / 1.4 | 124–126 |
| MIN σ-scale | 0.15 | 127 |
| GROWTH / DECAY factor | 1.4 / 0.85 | 128–129 |
| STAGNATION threshold | 0.002 | 140 |
| PERFECT_FITNESS_EPSILON | 1e-9 | 149 |
| Brush | 20, 45, 2, 1 | 225 |
| Tournament size | 3 | 275 |
| LEVELS | 4 | `PyramidFitness` 32 |
| Luma | 0.299 / 0.587 / 0.114 | `PyramidFitness` 34–36 |
| Painterly refs | 60 strokes / 110 length / 0.35 curvature | 45–47 |
| PAINTERLY_MAX_PENALTY | 0.05 | 55 |
| MIN_STROKE_COUNT | 20 | `RandomMutation` 17 |
| MAX_ABS_CURVATURE | 0.9 | 18 |
| Position σ / Angle σ / Length σ | 20 / 15 / 15 | 217–279 |
| Colour σ / Opacity σ / Curvature σ | 0.05 / 0.05 / 0.15 | 312–363 |
| Length clamp / Opacity clamp | 5–200 / 0–0.4 | 281–288 / 349 |
| Add-stroke length range | 20–120 | 174–175 |
| Initial curvature σ | 0.08 | `StrokeFactory` 22 |
| Initial angle noise / colour noise | 10° / 0.05 | `StrokeFactory` 57, 68–72 |
| Initial opacity | 0.05–0.25 | `StrokeFactory` 101–102 |
| ROI weight | 1 + 4·alpha | `MainWindow` 254 |
| ROI dab | alpha 0.15, radius 5–60 (default 25) | `MainWindow` 208, `ControlPanel` 29 |
| Bristle segments | 80 | `BrushRenderer` 151 |

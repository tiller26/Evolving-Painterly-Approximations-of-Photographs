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

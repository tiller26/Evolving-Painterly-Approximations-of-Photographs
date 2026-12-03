# 14 — Walkthrough: GA operators (`evolution` package, part 1)

**Files covered:** `SelectionStrategy`, `CrossoverStrategy`, `MutationStrategy` (interfaces) → `TournamentSelection` → `OnePointCrossover` → `SpatialCrossover` → `RandomMutation`.
(`EvolutionEngine` is in the next file, `15`.)

These are the **genetic operators**. Learn them as three questions:
1. **Selection** — *who* gets to reproduce?
2. **Crossover** — *how* do two parents combine?
3. **Mutation** — *how* is a child perturbed?

---

# 1. The three interfaces (the Strategy pattern)

@@CODE evolution/SelectionStrategy.java 1-9

- **L6–8** `Individual select(Population population)` — pick one parent. (The stray `public` and tab indentation at L8 are cosmetic: interface methods are public anyway.)

@@CODE evolution/CrossoverStrategy.java 1-10

- **L7–9** `Individual crossover(Individual parent1, Individual parent2)` — returns a **new** child.

@@CODE evolution/MutationStrategy.java 1-9

- **L7–9** `void mutate(Individual individual)` — **modifies the individual in place** (returns `void`). This is why crossover must hand mutation *copies*, never shared strokes.

**Why interfaces?** `EvolutionEngine` depends only on these three types, so any operator can be swapped without touching the engine — essential for experimenting (e.g. one-point vs spatial crossover). It is the **Strategy design pattern**.

---

# 2. `TournamentSelection.java` (51 lines)

@@CODE evolution/TournamentSelection.java 1-51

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

@@CODE evolution/OnePointCrossover.java 1-44

- **L10–14** holds an RNG.
- **L19** `child = new Individual()` — empty.
- **L21–23** parent stroke counts.
- **L25–30** `crossoverSize = min(size1, size2)` — the smaller parent's size, so index `i` exists in both parents.
- **L32–44** If fewer than 2 strokes, copy parent 1's strokes into the child and return. **Note:** `child.addStroke(stroke)` here adds the *same stroke objects* (no `copy()`), so the child would share objects with parent 1 — a latent aliasing bug (harmless in practice because this path never happens with ≥ 20 strokes, and the class is unused).

@@CODE evolution/OnePointCrossover.java 46-73

- **L54** `crossoverPoint = 1 + random.nextInt(crossoverSize − 1)` — a cut position in `[1, crossoverSize−1]` (never 0 or the end, so both parents contribute).
- **L59–62** child takes strokes `0 … cut−1` from parent 1 (copied with `copy()`).
- **L67–70** child takes strokes `cut … crossoverSize−1` from parent 2.
- Strokes of the longer parent beyond `crossoverSize` are discarded.

**Why replaced:** *stroke index has no spatial meaning*, so splicing by index mixes unrelated marks. See next section.

---

# 4. `SpatialCrossover.java` (90 lines) — the crossover actually used

@@CODE evolution/SpatialCrossover.java 1-59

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

@@CODE evolution/SpatialCrossover.java 61-90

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

@@CODE evolution/RandomMutation.java 1-69

- **L17** `MIN_STROKE_COUNT = 20` — deletion never takes an individual below 20 strokes.
- **L18** `MAX_ABS_CURVATURE = 0.9` — curvature clamp.
- **L22** `mutationRate` — probability *per stroke* that it gets a parametric mutation.
- **L24–28** `structuralMutationRate` — probability *per individual* that one structural change happens.
- **L30–36** `mutationSigmaScale` — a multiplier on **every** Gaussian σ. The runner decays it for finer creep and boosts it on stagnation.
- **L38–39** canvas size (for clamping positions). **L41–43** `targetSampler`, `brush`, `initMode` (needed for the add-stroke operator and for angle/colour re-anchoring).
- **L45–69** constructor stores everything.

@@CODE evolution/RandomMutation.java 71-86

- **L76–86** Three setters. Javadoc: they let `EvolutionRunner`'s **per-generation adaptive control** push new rates into an *already-constructed* instance.

## 5.2 `mutate` — the dispatcher

@@CODE evolution/RandomMutation.java 88-145

- **L93–94** loop over every stroke of the individual.
- **L99–103** `if (random.nextDouble() > mutationRate) continue;` — with probability `1 − rate` skip this stroke; so each stroke mutates with probability **= rate** (baseline 0.10 → ≈ 10 % of the strokes per child, i.e. ≈ 10–20 strokes).
- **L109–110** `mutationType = random.nextInt(7)` — one of 7 operators, uniformly.
- **L112–141** `switch`: 0 position, 1 angle, 2 length, 3 colour, 4 opacity, 5 seed, 6 curvature. Each `case` ends with `break` (otherwise Java would "fall through" into the next case).
- **L144** after the stroke loop: `mutateStructure(individual)`. It is *after* the loop so the list isn't structurally modified while being iterated (that would throw `ConcurrentModificationException`).

**Why only one operator per selected stroke?** Keeps each mutation a small, attributable change (like a minimal step in a neighbourhood search) rather than rewriting everything.

## 5.3 Structural mutation

@@CODE evolution/RandomMutation.java 147-209

- **L147–154 Javadoc:** stroke count and paint order are evolvable — "the moves parametric mutation cannot make, since they change the shape of the genome rather than a value within it."
- **L157–159** with probability `1 − structuralRate`, do nothing and return.
- **L161** current stroke count; **L163** `operation = nextInt(3)`.
- **Case 0 — add (L167–186):** make a new stroke via the **shared** `StrokeFactory.createRandomStroke(...)` with length range **20–120** (hard-coded) and the run's `initMode` (so informed/random stays consistent), then `insertStroke` at a random index `0 … strokeCount` (inclusive of the end, so it can also go on top).
  - Braces `{ … }` after `case 0:` give a local scope for `newStroke`.
- **Case 1 — delete (L188–196):** only if `strokeCount > MIN_STROKE_COUNT`; remove a random stroke.
- **Case 2 — swap (L198–207):** needs ≥ 2 strokes; pick two random indices (could coincide, then it's a no-op) and swap — changes **paint order**.

> **Honest note:** the add-stroke length range (20–120) ignores the current stage; in late stages strokes are tiny (max ≈ 10 px) so a newly added stroke is much larger than the rest. Also adding strokes lets the count grow beyond the stage's nominal count.

## 5.4 The seven parametric mutations

@@CODE evolution/RandomMutation.java 211-246

**Position (L211–246)**
- **L215–217** `newX = x + N(0,1) × 20 × sigmaScale` — Gaussian step of σ = 20 px (× scale). **L219–221** same for y.
- **L226–242** clamp into `[0, canvasWidth]` / `[0, canvasHeight]` — keeps strokes on the canvas.
- **L244–245** write back.

@@CODE evolution/RandomMutation.java 248-291

**Angle (L248–271) — guided mutation**
- **L260–264** look up the target's **flow angle at the stroke's current position**.
- **L266–268** `newAngle = flowAngle + N(0,1) × 15 × scale` — **re-anchor** rather than perturb the old angle (Javadoc: otherwise strokes "have to find the right orientation via a slow, undirected Gaussian walk").
- **L270** set it.

**Length (L273–291)**
- **L277–279** `newLength = length + N × 15 × scale`.
- **L281–288** clamp to **[5, 200]**.

@@CODE evolution/RandomMutation.java 293-352

**Colour (L293–334) — guided mutation**
- **L303–306** sample the target colour at the stroke's position.
- **L309–325** each channel = target channel + `N × 0.05 × scale`, **clamped** to [0,1] with the 1-argument `clamp`.
- **L327–333** `Color.color(red, green, blue)`.
- Javadoc: "stays anchored to what the target actually looks like there instead of doing a blind random walk."

**Opacity (L336–352)**
- **L340–342** `+ N × 0.05 × scale`; **L348–349** `clamp(…, 0.0, 0.4)` — "Capped low so strokes keep mixing rather than any single stroke overwriting everything beneath it."

@@CODE evolution/RandomMutation.java 354-396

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

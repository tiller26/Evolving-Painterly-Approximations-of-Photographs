# 10 — Walkthrough: the `model` package

**Purpose of the package:** the *data* the GA manipulates, plus the factory that makes new genes.
**Study order inside the package:** `Bristle → Brush → BrushStroke → Individual → Population → InitMode → StrokeFactory`.

```
Population ⊃ Individual ⊃ BrushStroke ⊃ Brush ⊃ Bristle
```

Only `BrushStroke` fields are **genes** (they are what mutation changes). `Brush`/`Bristle` are the fixed **tool**.

---

# 1. `Bristle.java` (45 lines) — one hair of the brush

@@CODE model/Bristle.java 1-24

- **L1** `package src.model;` — the class lives in the `model` package (folder `src/model`).
- **L3** `public class Bristle` — a plain data class (a "value object"): it only stores numbers.
- **L4–5** `offsetX`, `offsetY` — where this bristle sits **relative to the brush centre**. `offsetX` is sideways (across the brush width), `offsetY` is a small forward/back jitter so the bristle tips are not in a perfectly straight line.
- **L7–8** `length`, `width` — how long this bristle paints and how thick its line is.
- **L10** `angle` — a small per-bristle direction error in **degrees** so bristles fan out slightly.
- **L12–24** The constructor takes the five numbers and assigns them with `this.x = x` (L19–23). The parameter names equal the field names, so `this.` is needed to tell them apart.
- There are **no setters** anywhere → once created, a bristle never changes. (Fields aren't declared `final`, but no code can modify them.) That makes sharing one `Brush`/`Bristle` set among all strokes **safe**, including across threads.

@@CODE model/Bristle.java 26-45

- **L26–44** Five getters, one per field, each just `return field;`. Getters (not public fields) are Java's encapsulation convention.

**Why this class exists:** to model a brush realistically — a real brush is many hairs. The full renderer draws each bristle; the fast renderer ignores bristles and uses the whole footprint.

---

# 2. `Brush.java` (85 lines) — the brush head: a collection of bristles

@@CODE model/Brush.java 1-34

- **L3–5** Imports: `ArrayList`/`List` for the bristle collection, `Random` for random variation.
- **L9** `List<Bristle> bristles` — declared as the **interface** type `List` (good practice: code against the interface, not `ArrayList`).
- **L11–13** The brush's nominal parameters: `bristleLength`, `bristleWidth`, `bristleSpacing`. They are kept (not just used in construction) because the **fast renderer** needs `bristleWidth` and `bristleSpacing` to compute the footprint width.
- **L15** `Random random` — passed in (**dependency injection**) so the caller controls the seed. `EvolutionRunner` passes its seeded RNG → the brush is identical on every run.
- **L17–34** Constructor: copies parameters (L25–27), creates an empty `ArrayList` (L29), stores the RNG (L31), then calls `createBristles(bristleCount)` (L33).

@@CODE model/Brush.java 36-68

- **L36** `private` helper — only the constructor uses it.
- **L38** loop `i = 0 … bristleCount−1`: one iteration per bristle.
- **L40–42** `offsetX = (i − bristleCount/2.0) × bristleSpacing`. With 20 bristles and spacing 1: values run −10, −9, …, +9. **`bristleCount / 2.0`** uses `2.0` (a double) to avoid integer division. This **centres** the brush on 0 and lays bristles evenly side by side — the "comb" of the brush.
- **L44–45** `offsetY = nextGaussian() × 2.0`. `nextGaussian()` returns a normal(0,1) number; ×2.0 gives σ = 2 px. Bristle tips are staggered a little forward/back.
- **L47–49** `length = bristleLength × (0.75 + nextDouble() × 0.5)`. `nextDouble()` ∈ [0,1) so the multiplier is in [0.75, 1.25): each bristle is 75 %–125 % of nominal length (for nominal 45: 33.75–56.25).
- **L51–53** `width = bristleWidth × (0.7 + nextDouble()×0.6)` → 70 %–130 % of nominal width.
- **L55–56** `angle = nextGaussian() × 4.0` → bristle direction error with σ = 4°.
- **L58–64** Build the `Bristle` object; **L66** add to the list.

**Why random variation?** Perfectly uniform bristles look like a mechanical comb. Variation gives a natural, textured stroke. **Why Gaussian for offsets/angles and uniform for length/width?** Gaussian = most hairs near the ideal with a few outliers (natural scatter); uniform = a bounded range (so no negative/zero length or width can happen).

@@CODE model/Brush.java 70-85

- **L70–84** Getters. `getBristles()` returns the *internal* list (not a copy) — fine here because nobody mutates it.

**Where it is used:** `EvolutionRunner` line 225: `new Brush(20, 45, 2, 1, random)` = 20 bristles, nominal length 45, width 2, spacing 1. Footprint for the proxy renderer = 2 + 20×1 = **22 px**.

---

# 3. `BrushStroke.java` (147 lines) — one stroke = the GENE GROUP

@@CODE model/BrushStroke.java 1-37

- **L1–3, L7–9** Empty auto-generated Javadoc stubs (harmless).
- **L5** Imports `javafx.scene.paint.Color` (JavaFX colour: red/green/blue/opacity doubles in 0…1; **immutable**).
- **L11** `Brush brush` — a **reference** to the shared brush (not evolved).
- **L13–14** `x`, `y` — stroke **centre** position on the 800×600 canvas.
- **L16** `angle` — direction in **degrees**.
- **L17** `length` — stroke length in pixels.
- **L19–26** `curvature` — bow as a **fraction of length** (0 = straight, sign = which side). Lets strokes follow curved contours.
- **L28** `Color color`, **L29** `opacity` (0…~0.4).
- **L31–37** `int seed` — seeds the renderer's bristle-jitter RNG, so the **same genome always paints the same picture** (determinism of the genotype→phenotype map), and since it is a gene, evolution can search over bristle textures.

@@CODE model/BrushStroke.java 39-59

- **L39–59** Constructor taking all 9 values and storing them. Nine arguments is long, but it is the only constructor so every stroke is fully specified.

@@CODE model/BrushStroke.java 61-147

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

@@CODE model/Individual.java 1-17

- **L3–6** Imports for list, `Collections.swap`, and `Random` (a parameter type of the seeding constructor).
- **L8** `TargetImageSampler` imported for the seeding constructor.
- **L12** `strokes` — the genome: ordered `List<BrushStroke>`. **Order = paint order.**
- **L13** `fitness` — cached score so that selection can compare individuals without re-rendering. Default `0.0` until evaluated (so never read before `evaluatePopulation`).
- **L15–17** **No-argument constructor** → an empty individual. Used by crossover (to build children) and `copyIndividual`.

@@CODE model/Individual.java 19-54

- **L25–35** Second constructor: builds an individual with **random strokes**. Parameters: the shared `brush`, how many strokes, canvas size, the target sampler, the stage's `[minLength, maxLength]`, the RNG, and the `InitMode`.
- **L37** new empty list.
- **L39–53** Loop `strokeCount` times, each time asking `StrokeFactory.createRandomStroke(...)` for a stroke and adding it. Delegating to the factory keeps the construction logic in one place (also used by the add-stroke mutation).

@@CODE model/Individual.java 56-92

- **L56–58 `addStroke`** — append (used by crossover/copy).
- **L60–62 `insertStroke(index, stroke)`** — `List.add(index, …)` shifts later elements right; used by the add-stroke mutation to insert at a random position in the paint order.
- **L64–66 `removeStroke(index)`** — `List.remove(int)`; the delete mutation.
- **L68–75 `swapStrokes`** — `Collections.swap` exchanges two positions. The Javadoc explains the reason: *paint order is a real, evolvable part of the genome*.
- **L77–83** `getStrokes()`, `getStrokeCount()`.
- **L85–91** `getFitness()` / `setFitness()`.

**Data-structure choice:** `ArrayList` — random access O(1) for crossover/mutation index operations; insert/remove O(n) but n ≤ ~250 and rare.

---

# 5. `Population.java` (63 lines) — the set of candidates

@@CODE model/Population.java 1-51

- **L11** `List<Individual> individuals`.
- **L13–15** Empty constructor: the engine builds the *next* generation into an empty `Population`.
- **L20–51** Constructor that creates `populationSize` random individuals. For each (L35–50) it calls the `Individual` seeding constructor with the same parameters and adds the result.
- All individuals share **one `Brush`**, **one `TargetImageSampler`** and **one `Random`**.

@@CODE model/Population.java 53-64

- **L53–55** `addIndividual`; **L57–59** `getIndividuals` (returns the live list — the engine's `parallelStream()` runs over it); **L61–63** `getSize()`.

**Why a separate `Population` class** rather than a bare `List<Individual>`? It gives the GA concept a name and a place to add population-level behaviour (e.g. size), and matches the interface `SelectionStrategy.select(Population)`.

---

# 6. `InitMode.java` (26 lines) — the experiment switch

@@CODE model/InitMode.java 1-26

- **L10** `public enum InitMode` — a type with exactly two legal values.
- **L18** `TARGET_INFORMED` — angle and colour are biased toward the target (the default; "informed/seeded initialisation").
- **L25** `RANDOM` — angle uniformly random, colour uniformly random: the **baseline** for the comparison.
- **L1–9 Javadoc:** the mode is used both for the initial population *and* for the add-stroke mutation, "so an entire run stays consistent about which strategy it's testing" — i.e. a fair experiment.

**Why an enum instead of a boolean?** Readable at call sites (`InitMode.RANDOM`), extendable to more modes, and type-safe.

---

# 7. `StrokeFactory.java` (120 lines) — where new genes are born

@@CODE model/StrokeFactory.java 1-36

- **L15** `public class StrokeFactory` — a **utility class**: only static methods.
- **L22** `INITIAL_CURVATURE_SIGMA = 0.08` — `static final` constant. Comment (L17–21): strokes start nearly straight "so mutation has to earn any curve rather than starting chaotic."
- **L24–25** `private StrokeFactory() {}` — a **private constructor** prevents anyone from instantiating the utility class.
- **L27–36** `createRandomStroke(...)`: all inputs it needs; returns a `BrushStroke`.

@@CODE model/StrokeFactory.java 38-45

- **L38–42** Position is **uniform over the whole canvas**: `nextDouble()` ∈ [0,1) × width/height.
- **L44–45** Declare `angle` and `color`; they are assigned in either branch below.

@@CODE model/StrokeFactory.java 47-73

- **L47** Branch: `TARGET_INFORMED`?
- **L55–57** `angle = sampleFlowAngleDegrees(x, y) + nextGaussian() × 10.0` — the target's edge direction at that point, plus Gaussian noise with σ = 10° "so mutation still has somewhere to explore from" (L51–53). Without noise every stroke at a given spot would be identical and diversity would collapse.
- **L63–64** `targetColor = sampleColor(x, y)` — the target's pixel colour at (x, y).
- **L66–73** New colour = target colour + N(0, 0.05²) on each channel, **clamped** into [0,1] by `clamp` (valid colour range; `Color.color` throws on out-of-range).

@@CODE model/StrokeFactory.java 75-120

- **L75–88** `else` (RANDOM mode): angle uniform in [0°,360°); colour = three independent uniform random channels. Uses **no target information**.
- **L90–92** `length = min + U × (max − min)` → uniform over the stage's allowed range.
- **L94–95** `curvature = N(0, 0.08²)` — close to straight.
- **L101–102** `opacity = 0.05 + U × 0.20` → [0.05, 0.25) — low alpha so overlapping strokes blend ("mix colour smoothly instead of one stroke overwriting everything beneath", L97–100).
- **L104–114** Return a new `BrushStroke`; `random.nextInt()` (L113) supplies a random texture seed.
- **L117–119** `clamp(value)` = `max(0, min(1, value))`.

**Key design decision:** the **same factory** creates strokes for the initial population *and* the add-stroke mutation, so "informed vs random" is applied consistently. The `if/else` on the mode is the single point where the experiment's two arms differ.

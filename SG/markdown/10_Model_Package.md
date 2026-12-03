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

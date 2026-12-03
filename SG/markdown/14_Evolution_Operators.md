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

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

# 15 — Walkthrough: `evolution/EvolutionEngine.java` (270 lines)

**Role:** the **GA loop for one population**. It knows *how* to run a generation but not *which* operators or fitness it is using (those are injected through interfaces). One `EvolutionEngine` instance = one **stage's** GA (the runner builds a new one per stage).

**Key ideas:** elitism, generational replacement, parallel evaluation, parallel child creation.

---

## 1. Fields and constructors

@@CODE evolution/EvolutionEngine.java 1-46

- **L3–5** imports: `List`, `Collectors` (to gather stream results into a list), `IntStream` (a stream of `int`s).
- **L14** `Population population` — **not final**: replaced each generation.
- **L16** `FitnessFunction fitnessFunction`.
- **L18–20** the three operator strategies (interfaces!).
- **L22** `populationSize` — remembered so every generation has the same size.
- **L24–26** `logger` (nullable), `stageLabel`, `generationOffset` — logging metadata.
- **L28–45** Convenience constructor: no logger, label `"GA"`, offset 0 → calls the full constructor.

@@CODE evolution/EvolutionEngine.java 47-88

- **L47–56 Javadoc:** `stageLabel` identifies a run in the CSV (e.g. "GA-stage0"); `generationOffset` "is added to the generation number reported/logged, so a multi-stage run produces one continuous convergence curve instead of each stage restarting at generation 1."
- **L57–88** Full constructor: stores each argument; `populationSize = population.getSize()` (L82).

---

## 2. `evaluatePopulation` — parallel fitness evaluation

@@CODE evolution/EvolutionEngine.java 90-108

- **L90–96 Javadoc:** safe because "each individual is independent and PyramidFitness's Java2D rendering path has no JavaFX Application Thread dependency and no shared mutable state across evaluations."
- **L99** `population.getIndividuals()` → the `ArrayList`.
- **L100** `.parallelStream()` — a stream whose elements are processed by **multiple threads** (the common ForkJoin pool: roughly `cores − 1` workers plus the calling thread).
- **L101–107** `.forEach(individual -> { fitness = fitnessFunction.calculateFitness(individual); individual.setFitness(fitness); })`. Each task computes a score and stores it on its own individual → **no shared write**, hence no lock needed.
- When `forEach` returns, all tasks are complete (a happens-before guarantee), so the fitness values are visible to the calling thread.

**Why parallel here?** Evaluating 20 independent individuals is *embarrassingly parallel*, and fitness is by far the most expensive part of a generation. Near-linear speed-up in cores.

---

## 3. `evolveOneGeneration` — one generation (the most important method)

@@CODE evolution/EvolutionEngine.java 110-177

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

@@CODE evolution/EvolutionEngine.java 179-213

- **L182–184** `evolve(int generations)`.
- **L186–190** loop calling `evolveOneGeneration()`.
- **L192–193** `best`.
- **L195–196** `globalGeneration = generationOffset + generation + 1` — continuous numbering across stages.
- **L198–203** print "Generation N | Best fitness: F".
- **L205–211** if a logger exists, write a CSV row `(stageLabel, globalGeneration, bestFitness)`.

> Note: `EvolutionRunner` does **not** call `evolve(n)`; it calls `evolveOneGeneration()` directly (one step at a time, so the UI can refresh) and does its own printing and logging. `evolve` is the simple "run to completion" API.

---

## 5. Best individual, accessors, copy

@@CODE evolution/EvolutionEngine.java 215-270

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

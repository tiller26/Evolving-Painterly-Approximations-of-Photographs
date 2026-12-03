package src.evolution;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import src.fitness.FitnessFunction;
import src.model.Individual;
import src.model.Population;
import src.util.FitnessLogger;

public class EvolutionEngine {

    private Population population;

    private FitnessFunction fitnessFunction;

    private SelectionStrategy selectionStrategy;
    private CrossoverStrategy crossoverStrategy;
    private MutationStrategy mutationStrategy;

    private int populationSize;

    private FitnessLogger logger;
    private String stageLabel;
    private int generationOffset;

    public EvolutionEngine(
            Population population,
            FitnessFunction fitnessFunction,
            SelectionStrategy selectionStrategy,
            CrossoverStrategy crossoverStrategy,
            MutationStrategy mutationStrategy
    ) {
        this(
                population,
                fitnessFunction,
                selectionStrategy,
                crossoverStrategy,
                mutationStrategy,
                null,
                "GA",
                0
        );
    }

    /**
     * @param logger nullable CSV fitness logger.
     * @param stageLabel identifies this run in the CSV (e.g.
     *        "GA-stage0") when running as one stage of a
     *        layered coarse-to-fine pipeline.
     * @param generationOffset added to the generation number
     *        reported/logged, so a multi-stage run produces one
     *        continuous convergence curve instead of each stage
     *        restarting at generation 1.
     */
    public EvolutionEngine(
            Population population,
            FitnessFunction fitnessFunction,
            SelectionStrategy selectionStrategy,
            CrossoverStrategy crossoverStrategy,
            MutationStrategy mutationStrategy,
            FitnessLogger logger,
            String stageLabel,
            int generationOffset
    ) {

        this.population = population;

        this.fitnessFunction =
                fitnessFunction;

        this.selectionStrategy =
                selectionStrategy;

        this.crossoverStrategy =
                crossoverStrategy;

        this.mutationStrategy =
                mutationStrategy;

        this.populationSize =
                population.getSize();

        this.logger = logger;
        this.stageLabel = stageLabel;
        this.generationOffset = generationOffset;
    }

    /**
     * Evaluate every individual in the population, in parallel
     * across CPU cores. Safe because each individual is
     * independent and PyramidFitness's Java2D rendering path has
     * no JavaFX Application Thread dependency and no shared
     * mutable state across evaluations.
     */
    public void evaluatePopulation() {

        population.getIndividuals().parallelStream().forEach(individual -> {

                    double fitness = fitnessFunction.calculateFitness(individual);

                    individual.setFitness(fitness);
                });
    }

    /**
     * Run one generation of evolution.
     */
    public void evolveOneGeneration() {

        // Evaluate current population
        evaluatePopulation();

        // Keep the best individual
        Individual best = getBestIndividual();

        Individual bestCopy = copyIndividual(best);

        Population newPopulation = new Population();

        // Elitism:
        // Preserve the best individual unchanged in the next generation.
        newPopulation.addIndividual(bestCopy);

        // Create the rest of the population in parallel across CPU cores
        List<Individual> children = IntStream.range(0, populationSize - 1).parallel().mapToObj(i -> {

                            Individual parent1 = selectionStrategy.select(population);

                            Individual parent2 = selectionStrategy.select(population);

                            Individual child = crossoverStrategy.crossover(parent1, parent2);

                            mutationStrategy.mutate(child);

                            return child;
                        })
                        .collect(Collectors.toList());

        for (Individual child : children) {
            newPopulation.addIndividual(child);
        }

        // Replace old population
        population = newPopulation;

        // Evaluate the new population
        evaluatePopulation();
    }

    /**
     * Run multiple generations.
     */
    public void evolve(int generations) {

        for (int generation = 0; generation < generations; generation++) {

            evolveOneGeneration();

            Individual best = getBestIndividual();

            int globalGeneration = generationOffset + generation + 1;

            System.out.println("Generation " + globalGeneration + " | Best fitness: " + best.getFitness());

            if (logger != null) {
                logger.log(stageLabel, globalGeneration, best.getFitness());
            }
        }
    }

    /**
     * Return the best individual.
     *
     * Lower fitness is better because
     * PixelFitness currently returns error.
     */
    public Individual getBestIndividual() {

        Individual best = null;

        for (Individual individual : population.getIndividuals()) {

            if (best == null || individual.getFitness() < best.getFitness()) {

                best = individual;
            }
        }

        return best;
    }

    /**
     * Get the current population.
     */
    public Population getPopulation() {

        return population;
    }

    /**
     * Make a copy of an individual.
     */
    private Individual copyIndividual(Individual original) {

        Individual copy = new Individual();

        for (var stroke : original.getStrokes()) {

            copy.addStroke(stroke.copy());
        }

        copy.setFitness(original.getFitness());

        return copy;
    }
}
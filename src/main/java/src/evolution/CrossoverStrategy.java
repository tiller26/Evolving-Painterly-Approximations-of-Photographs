package src.evolution;

import src.model.Individual;

public interface CrossoverStrategy {

    Individual crossover(
            Individual parent1,
            Individual parent2
    );
}
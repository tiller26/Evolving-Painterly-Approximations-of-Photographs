package src.evolution;

import src.model.Individual;

public interface MutationStrategy {

    void mutate(Individual individual);
}
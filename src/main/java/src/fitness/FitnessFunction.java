package src.fitness;

import src.model.Individual;

public interface FitnessFunction {

    double calculateFitness(
            Individual individual
    );
}
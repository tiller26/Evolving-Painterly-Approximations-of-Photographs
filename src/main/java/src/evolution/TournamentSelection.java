package src.evolution;

import java.util.Random;

import src.model.Individual;
import src.model.Population;
import src.evolution.SelectionStrategy;

public class TournamentSelection implements SelectionStrategy {

    private Random random;

    private int tournamentSize;

    public TournamentSelection(int tournamentSize, Random random) {
        this.tournamentSize = tournamentSize;
        this.random = random;
    }

    @Override
    public Individual select(Population population) {

        Individual best = null;

        for (int i = 0; i < tournamentSize; i++) {

            int index = random.nextInt(population.getSize());

            Individual candidate = population.getIndividuals().get(index);

            if (best == null || candidate.getFitness() < best.getFitness()) {

                best = candidate;
            }
        }

        return best;
    }
}
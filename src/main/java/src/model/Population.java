package src.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import src.image.TargetImageSampler;

public class Population {

    private List<Individual> individuals;

    public Population() {
        individuals = new ArrayList<>();
    }

    /**
     * Creates a random initial population.
     */
    public Population(int populationSize, Brush brush, int strokesPerIndividual, double canvasWidth, double canvasHeight, TargetImageSampler targetSampler, double minStrokeLength, double maxStrokeLength, Random random, InitMode initMode) {

        individuals = new ArrayList<>();

        for (int i = 0; i < populationSize; i++) {

            Individual individual = new Individual(brush, strokesPerIndividual, canvasWidth, canvasHeight, targetSampler, minStrokeLength, maxStrokeLength, random, initMode);

            individuals.add(individual);
        }
    }

    public void addIndividual(Individual individual) {
        individuals.add(individual);
    }

    public List<Individual> getIndividuals() {
        return individuals;
    }

    public int getSize() {
        return individuals.size();
    }
}
package src.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import src.image.TargetImageSampler;

public class Individual {

    private List<BrushStroke> strokes;
    private double fitness;

    public Individual() {
        strokes = new ArrayList<>();
    }

    /**
     * Creates an individual with random, target-informed brush
     * strokes whose length falls between minLength and
     * maxLength (coarse-to-fine staging uses this to start with
     * large strokes and shrink them in later stages).
     */
    public Individual(Brush brush, int strokeCount, double canvasWidth, double canvasHeight, TargetImageSampler targetSampler, double minLength, double maxLength, Random random, InitMode initMode) {

        strokes = new ArrayList<>();

        for (int i = 0; i < strokeCount; i++) {

            strokes.add(StrokeFactory.createRandomStroke(brush, canvasWidth, canvasHeight, targetSampler, minLength, maxLength, random, initMode));
        }
    }

    public void addStroke(BrushStroke stroke) {
        strokes.add(stroke);
    }

    public void insertStroke(int index, BrushStroke stroke) {
        strokes.add(index, stroke);
    }

    public void removeStroke(int index) {
        strokes.remove(index);
    }

    /**
     * Swaps the paint order of two strokes. Strokes overdraw
     * each other, so paint order is a real, evolvable part of
     * the genome rather than something frozen at initialization.
     */
    public void swapStrokes(int indexA, int indexB) {
        Collections.swap(strokes, indexA, indexB);
    }

    public List<BrushStroke> getStrokes() {
        return strokes;
    }

    public int getStrokeCount() {
        return strokes.size();
    }

    public double getFitness() {
        return fitness;
    }

    public void setFitness(double fitness) {
        this.fitness = fitness;
    }
}

package src.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Brush {

    private List<Bristle> bristles;

    private double bristleLength;
    private double bristleWidth;
    private double bristleSpacing;

    private Random random;

    public Brush(int bristleCount, double bristleLength, double bristleWidth, double bristleSpacing, Random random) {

        this.bristleLength = bristleLength;
        this.bristleWidth = bristleWidth;
        this.bristleSpacing = bristleSpacing;

        this.bristles = new ArrayList<>();

        this.random = random;

        createBristles(bristleCount);
    }

    private void createBristles(int bristleCount) {

        for (int i = 0; i < bristleCount; i++) {

            double offsetX = (i - bristleCount / 2.0) * bristleSpacing;

            double offsetY = random.nextGaussian() * 2.0;

            double length = bristleLength * (0.75 + random.nextDouble() * 0.5);

            double width = bristleWidth * (0.7 + random.nextDouble() * 0.6);

            double angle = random.nextGaussian() * 4.0;

            Bristle bristle = new Bristle(offsetX, offsetY, length, width, angle);

            bristles.add(bristle);
        }
    }

    public List<Bristle> getBristles() {
        return bristles;
    }

    public double getBristleLength() {
        return bristleLength;
    }

    public double getBristleWidth() {
        return bristleWidth;
    }

    public double getBristleSpacing() {
        return bristleSpacing;
    }
}
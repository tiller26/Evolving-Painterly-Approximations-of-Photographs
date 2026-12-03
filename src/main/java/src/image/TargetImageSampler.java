package src.image;

import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.paint.Color;

/**
 * Analyses a target image once at startup so the rest of the
 * pipeline can look up colour and edge-flow direction at any
 * canvas coordinate instead of guessing them via random search.
 */
public class TargetImageSampler {

    private final Image image;
    private final PixelReader reader;

    private final int width;
    private final int height;

    private final double[][] flowAngleDegrees;
    private final Color meanColor;

    public TargetImageSampler(Image sourceImage, int width, int height) {

        this.width = width;
        this.height = height;

        this.image = new Image(sourceImage.getUrl(), width, height, false, true);

        this.reader = image.getPixelReader();

        double[][] luma = computeLuma();

        this.flowAngleDegrees = computeFlowAngles(luma);
        this.meanColor = computeMeanColor();
    }

    /**
     * Colour of the target image at the given canvas position.
     */
    public Color sampleColor(double x, double y) {

        int px = clampX((int) Math.round(x));
        int py = clampY((int) Math.round(y));

        return reader.getColor(px, py);
    }

    /**
     * Direction (degrees) that a stroke should travel to run
     * along the local edge/flow of the target image, i.e.
     * perpendicular to the brightness gradient at this point.
     */
    public double sampleFlowAngleDegrees(double x, double y) {

        int px = clampX((int) Math.round(x));
        int py = clampY((int) Math.round(y));

        return flowAngleDegrees[py][px];
    }

    public Color getMeanColor() {
        return meanColor;
    }

    public PixelReader getPixelReader() {
        return reader;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    private int clampX(int x) {
        return Math.max(0, Math.min(width - 1, x));
    }

    private int clampY(int y) {
        return Math.max(0, Math.min(height - 1, y));
    }

    private double[][] computeLuma() {

        double[][] luma = new double[height][width];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                Color c = reader.getColor(x, y);

                luma[y][x] = 0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue();
            }
        }

        return luma;
    }

    /**
     * Sobel gradient direction at every pixel, rotated 90
     * degrees so it points along the edge rather than across it.
     */
    private double[][] computeFlowAngles(double[][] luma) {

        double[][] angles = new double[height][width];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                double gx = sobelX(luma, x, y);
                double gy = sobelY(luma, x, y);

                if (Math.abs(gx) < 1e-6 && Math.abs(gy) < 1e-6) {

                    angles[y][x] = 0.0;
                    continue;
                }

                double gradientAngle = Math.toDegrees(Math.atan2(gy, gx));

                angles[y][x] = gradientAngle + 90.0;
            }
        }

        return angles;
    }

    private double sobelX(double[][] luma, int x, int y) {

        return sample(luma, x + 1, y - 1) - sample(luma, x - 1, y - 1) + 2 * sample(luma, x + 1, y) - 2 * sample(luma, x - 1, y) + sample(luma, x + 1, y + 1) - sample(luma, x - 1, y + 1);
    }

    private double sobelY(double[][] luma, int x, int y) {

        return sample(luma, x - 1, y + 1) - sample(luma, x - 1, y - 1) + 2 * sample(luma, x, y + 1) - 2 * sample(luma, x, y - 1) + sample(luma, x + 1, y + 1) - sample(luma, x + 1, y - 1);
    }

    private double sample(double[][] luma, int x, int y) {

        return luma[clampY(y)][clampX(x)];
    }

    private Color computeMeanColor() {

        double r = 0;
        double g = 0;
        double b = 0;

        int count = width * height;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                Color c = reader.getColor(x, y);

                r += c.getRed();
                g += c.getGreen();
                b += c.getBlue();
            }
        }

        return Color.color(
                r / count,
                g / count,
                b / count
        );
    }

}

package src.rendering;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

import src.model.BrushStroke;
import src.model.Individual;

public class CanvasRenderer {

    private double width;
    private double height;

    private Color backgroundColor;

    /**
     * Nullable. When set (by a completed coarse-to-fine stage),
     * this is drawn as the background instead of a flat fill,
     * so the next stage's strokes build on top of it.
     */
    private Image backgroundImage;

    private BrushRenderer brushRenderer;

    public CanvasRenderer(
            double width,
            double height
    ) {
        this(width, height, Color.WHITE);
    }

    /**
     * @param backgroundColor Canvas colour before any strokes
     *        are painted. Initializing this to the target
     *        image's mean colour (rather than white) means
     *        transparent strokes start building on a base tone
     *        that's already approximately right.
     */
    public CanvasRenderer(double width, double height, Color backgroundColor) {
        this.width = width;
        this.height = height;
        this.backgroundColor = backgroundColor;

        this.brushRenderer = new BrushRenderer();
    }

    public void setBackgroundImage(Image backgroundImage) {
        this.backgroundImage = backgroundImage;
    }

    /**
     * Fast render used during fitness evaluation (proxy strokes).
     */
    public Image renderToImage(Individual individual) {
        return render(individual, false);
    }

    /**
     * Full bristle-detail render, used for display and for
     * flattening a completed stage into the next stage's
     * background.
     */
    public Image renderToImageFull(Individual individual) {
        return render(individual, true);
    }

    private Image render(Individual individual, boolean fullDetail) {

        // Create an off-screen canvas
        Canvas canvas = new Canvas(width, height);

        GraphicsContext gc = canvas.getGraphicsContext2D();

        if (backgroundImage != null) {
            gc.drawImage(backgroundImage, 0, 0, width, height);
        } else {
            gc.setFill(backgroundColor);
            gc.fillRect(0, 0, width, height);
        }

        for (BrushStroke stroke : individual.getStrokes()) {

            if (fullDetail) {
                brushRenderer.render(gc, stroke);
            } else {
                brushRenderer.renderProxy(gc, stroke);
            }
        }

        /*
         * Convert the canvas into an image.
         */
        WritableImage image = new WritableImage((int) width, (int) height);

        canvas.snapshot(null, image);

        return image;
    }

    public double getWidth() {
        return width;
    }

    public double getHeight() {
        return height;
    }
}

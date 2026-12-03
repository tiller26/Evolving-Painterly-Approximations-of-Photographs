package src.rendering;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.QuadCurve2D;
import java.awt.image.BufferedImage;

import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;

import src.model.Brush;
import src.model.BrushStroke;
import src.model.Individual;

/**
 * Java2D counterpart to CanvasRenderer's fast/proxy path, used
 * exclusively during fitness evaluation. Rendering onto a
 * BufferedImage instead of a JavaFX Canvas has no dependency on
 * the JavaFX Application Thread, so a whole population's fitness
 * can be evaluated in parallel across CPU cores (see
 * EvolutionEngine.evaluatePopulation) instead of being serialized
 * on the FX thread. Display rendering (full bristle detail, shown
 * to the user) still goes through CanvasRenderer/BrushRenderer,
 * unaffected by this class.
 */
public class FastCanvasRenderer {

    private final int width;
    private final int height;

    private final Color backgroundColor;

    /**
     * Nullable. When set (by a completed coarse-to-fine stage),
     * this is drawn as the background instead of a flat fill, so
     * the next stage's strokes build on top of it. Copied once per
     * stage, not per evaluation.
     */
    private BufferedImage backgroundImage;

    /**
     * One scratch image per worker thread, reused across every
     * evaluation that thread performs instead of allocating a
     * fresh image each time. A long run evaluates a huge number of
     * individuals (population size x generations x however many
     * stages it takes to converge), and with a parallel population
     * evaluation each thread redraws its own buffer independently,
     * so per-thread reuse is both safe and where the allocation
     * savings actually add up: unbounded per-call allocation here
     * is what drove a multi-hour run into a native
     * out-of-memory crash (extreme GC churn, not a logic bug).
     */
    private final ThreadLocal<BufferedImage> scratchImage;

    public FastCanvasRenderer(int width, int height, javafx.scene.paint.Color backgroundColor) {
        this.width = width;
        this.height = height;
        this.backgroundColor = toAwtColor(backgroundColor);

        this.scratchImage = ThreadLocal.withInitial(() -> new BufferedImage(this.width, this.height, BufferedImage.TYPE_INT_RGB));
    }

    public void setBackgroundImage(Image fxImage) {
        this.backgroundImage = toBufferedImage(fxImage);
    }

    /**
     * Renders a stroke as a single thick line approximating the
     * whole brush's footprint (matching BrushRenderer.renderProxy),
     * onto this thread's reused scratch BufferedImage. Safe to
     * call concurrently from multiple threads: each thread only
     * ever touches its own scratch image, and all threads only
     * read (never write) the shared backgroundImage. The returned
     * image is only valid until this thread's next renderProxy()
     * call - callers must finish reading it (as
     * PyramidFitness.calculateFitness does, synchronously, before
     * returning) rather than retaining it.
     */
    public BufferedImage renderProxy(Individual individual) {

        BufferedImage image = scratchImage.get();

        Graphics2D g2 = image.createGraphics();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (backgroundImage != null) {
            g2.drawImage(backgroundImage, 0, 0, width, height, null);
        } else {
            g2.setColor(backgroundColor);
            g2.fillRect(0, 0, width, height);
        }

        for (BrushStroke stroke : individual.getStrokes()) {
            drawProxyStroke(g2, stroke);
        }

        g2.dispose();

        return image;
    }

    private void drawProxyStroke(Graphics2D g2, BrushStroke stroke) {

        double mainAngle = Math.toRadians(stroke.getAngle());
        double halfLength = stroke.getLength() / 2.0;

        double startX = stroke.getX() - Math.cos(mainAngle) * halfLength;
        double startY = stroke.getY() - Math.sin(mainAngle) * halfLength;

        double endX = stroke.getX() + Math.cos(mainAngle) * halfLength;
        double endY = stroke.getY() + Math.sin(mainAngle) * halfLength;

        double perpendicularX = -Math.sin(mainAngle);
        double perpendicularY = Math.cos(mainAngle);

        double bend = stroke.getCurvature() * stroke.getLength();

        double controlX = stroke.getX() + perpendicularX * bend;
        double controlY = stroke.getY() + perpendicularY * bend;

        Brush brush = stroke.getBrush();

        float footprintWidth = (float) (brush.getBristleWidth()+ brush.getBristles().size() * brush.getBristleSpacing());

        javafx.scene.paint.Color fxColor = stroke.getColor();

        int alpha = (int) Math.round(clamp01(stroke.getOpacity()) * 255);

        g2.setColor(new Color((float) fxColor.getRed(), (float) fxColor.getGreen(), (float) fxColor.getBlue(), alpha / 255f));

        g2.setStroke(new BasicStroke(Math.max(footprintWidth, 0.1f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        g2.draw(new QuadCurve2D.Double( startX, startY, controlX, controlY, endX, endY));
    }

    /**
     * Copies a JavaFX Image into a BufferedImage pixel-for-pixel.
     * Both represent pixels as packed ARGB ints, so this is a
     * direct copy with no colour-space work, and avoids pulling in
     * the javafx.swing module just for this one conversion.
     */
    private static BufferedImage toBufferedImage(Image fxImage) {

        int w = (int) Math.round(fxImage.getWidth());
        int h = (int) Math.round(fxImage.getHeight());

        BufferedImage buffered = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);

        PixelReader reader = fxImage.getPixelReader();

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                buffered.setRGB(x, y, reader.getArgb(x, y));
            }
        }

        return buffered;
    }

    private static Color toAwtColor(javafx.scene.paint.Color c) {
        return new Color((float) c.getRed(), (float) c.getGreen(), (float) c.getBlue());
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }
}

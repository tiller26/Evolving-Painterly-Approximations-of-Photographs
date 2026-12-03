/**
 * 
 */
package src.model;
import javafx.scene.paint.Color;

/**
 * 
 */
public class BrushStroke {
	private Brush brush;

    private double x;
    private double y;

    private double angle;
    private double length;

    /**
     * How much the stroke bows away from a straight line, as a
     * fraction of its length (0 = straight; the sign picks which
     * side it bows toward). Lets strokes follow curved/flow
     * structure in the target rather than only ever being
     * straight segments.
     */
    private double curvature;

    private Color color;
    private double opacity;

    /**
     * Seeds the renderer's bristle-jitter RNG so the same
     * genome always paints identically (see BrushRenderer).
     * Mutable so evolution can search over bristle textures too
     * (see RandomMutation's seed mutation).
     */
    private int seed;

    public BrushStroke(Brush brush, double x, double y, double angle, double length, double curvature, Color color, double opacity, int seed) {
        this.brush = brush;
        this.x = x;
        this.y = y;
        this.angle = angle;
        this.length = length;
        this.curvature = curvature;
        this.color = color;
        this.opacity = opacity;
        this.seed = seed;
    }

    public Brush getBrush() {
        return brush;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getAngle() {
        return angle;
    }

    public double getLength() {
        return length;
    }

    public double getCurvature() {
        return curvature;
    }

    public void setCurvature(double curvature) {
        this.curvature = curvature;
    }

    public Color getColor() {
        return color;
    }

    public double getOpacity() {
        return opacity;
    }

    public int getSeed() {
        return seed;
    }

    public void setSeed(int seed) {
        this.seed = seed;
    }

    // Setters
    
    public void setX(double x) {
        this.x = x;
    }

    public void setY(double y) {
        this.y = y;
    }

    public void setAngle(double angle) {
        this.angle = angle;
    }

    public void setLength(double length) {
        this.length = length;
    }

    public void setColor(Color color) {
        this.color = color;
    }

    public void setOpacity(double opacity) {
        this.opacity = opacity;
    }
    
    public BrushStroke copy() {

        return new BrushStroke(brush, x, y, angle, length, curvature, color, opacity, seed);
    }
    
    
}

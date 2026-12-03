package src.model;

public class Bristle {
	private double offsetX;
    private double offsetY;

    private double length;
    private double width;

    private double angle;

    public Bristle(double offsetX, double offsetY, double length, double width, double angle) {
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.length = length;
        this.width = width;
        this.angle = angle;
    }

    public double getOffsetX() {
        return offsetX;
    }

    public double getOffsetY() {
        return offsetY;
    }

    public double getLength() {
        return length;
    }

    public double getWidth() {
        return width;
    }

    public double getAngle() {
        return angle;
    }
}

import java.awt.Point;

public class PotLocation {
    private int spaceIndex;
    private double relX; // 0.0 to 1.0 across drawn pot image width
    private double relY; // 0.0 to 1.0 across drawn pot image height
    private boolean hasRuby;
    private int victoryPoints;

    public PotLocation(int spaceIndex, double relX, double relY, boolean hasRuby, int victoryPoints) {
        this.spaceIndex = spaceIndex;
        this.relX = relX;
        this.relY = relY;
        this.hasRuby = hasRuby;
        this.victoryPoints = victoryPoints;
    }

    public int getSpaceIndex() {
        return spaceIndex;
    }

    public double getRelX() {
        return relX;
    }

    public double getRelY() {
        return relY;
    }

    public boolean hasRuby() {
        return hasRuby;
    }

    public int getVictoryPoints() {
        return victoryPoints;
    }

    public Point toScreenPoint(int potX, int potY, int potW, int potH) {
        int px = potX + (int) Math.round(potW * relX);
        int py = potY + (int) Math.round(potH * relY);
        return new Point(px, py);
    }
}
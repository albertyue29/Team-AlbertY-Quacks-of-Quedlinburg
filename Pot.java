

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

public class Pot {
    public static final int EXPLOSION_LIMIT = 7;

    private final String playerColor;
    private final ArrayList<IngredientChip> chipsInPot;
    private final ArrayList<PotLocation> locations;
    private final Map<String, BufferedImage> statusImages;

    private IngredientChip lastDrawnChip;
    private int ratStoneLoc;
    private int dropletLoc;
    private boolean hasFlask;
    private int rubyCount;
    private int coinsCount;
    private boolean exploded;
    private boolean finished;
    private boolean activeTurn;

    public Pot(String playerColor) {
        this.playerColor =
                (playerColor == null || playerColor.trim().isEmpty())
                ? "blue"
                : playerColor.trim().toLowerCase();

        this.chipsInPot = new ArrayList<>();
        this.locations = new ArrayList<>();
        this.statusImages = new HashMap<>();

        this.lastDrawnChip = null;
        this.ratStoneLoc = 0;
        this.dropletLoc = 0;
        this.hasFlask = true;
        this.rubyCount = 1;
        this.coinsCount = 0;
        this.exploded = false;
        this.finished = false;
        this.activeTurn = false;

        initializeLocations();
        loadPotImages();
    }

    public Pot() {
        this("blue");
    }

    private void initializeLocations() {
        locations.clear();
        // (spaceIndex, x, y, hasRuby, victoryPoints)
        locations.add(new PotLocation(0,  0.493, 0.380, false, 0));
        locations.add(new PotLocation(1,  0.572, 0.410, false, 0));
        locations.add(new PotLocation(2,  0.626, 0.352, false, 0));
        locations.add(new PotLocation(3,  0.595, 0.285, false, 0));
        locations.add(new PotLocation(4,  0.515, 0.265, false,  0));
        locations.add(new PotLocation(5,  0.430, 0.300, true, 0));
        locations.add(new PotLocation(6,  0.377, 0.370, false, 1));
        locations.add(new PotLocation(7,  0.405, 0.455, false, 1));
        locations.add(new PotLocation(8,  0.475, 0.505, false, 1));
        locations.add(new PotLocation(9,  0.558, 0.512, true, 1));
        locations.add(new PotLocation(10, 0.628, 0.499, false, 2));
        locations.add(new PotLocation(11, 0.692, 0.435, false, 2));
        locations.add(new PotLocation(12, 0.715, 0.345, false, 2));
        locations.add(new PotLocation(13, 0.682, 0.255, true, 2));
        locations.add(new PotLocation(14, 0.610, 0.195, false,  3));

        locations.add(new PotLocation(15, 0.518, 0.175, false, 3));
        locations.add(new PotLocation(15, 0.425, 0.198, true, 3));

        locations.add(new PotLocation(16, 0.352, 0.258, false, 3));
        locations.add(new PotLocation(16, 0.318, 0.348, false, 4));

        locations.add(new PotLocation(17, 0.328, 0.442, false,  4));
        locations.add(new PotLocation(17, 0.378, 0.522, true, 4));

        locations.add(new PotLocation(18, 0.460, 0.568, false,  4));
        locations.add(new PotLocation(18, 0.555, 0.578, false, 5));

        locations.add(new PotLocation(19, 0.652, 0.545, false,  5));
        locations.add(new PotLocation(19, 0.735, 0.475, true, 5));

        locations.add(new PotLocation(20, 0.780, 0.380, false, 5));
        locations.add(new PotLocation(20, 0.784, 0.282, false,  6));

        locations.add(new PotLocation(21, 0.742, 0.196, false, 6));
        locations.add(new PotLocation(21, 0.662, 0.136, true,  6));

        locations.add(new PotLocation(22, 0.562, 0.112, false, 7));
        locations.add(new PotLocation(22, 0.458, 0.118, true,  7));

        locations.add(new PotLocation(23, 0.362, 0.162, false, 7));
        locations.add(new PotLocation(23, 0.292, 0.238, false, 8));

        locations.add(new PotLocation(24, 0.262, 0.332, false,  8));
        locations.add(new PotLocation(24, 0.535, 0.083, true,  8));

        locations.add(new PotLocation(25, 0.425, 0.118, false, 9));
        locations.add(new PotLocation(25, 0.325, 0.185, true, 9));

        locations.add(new PotLocation(26, 0.268, 0.275, false, 9));
        locations.add(new PotLocation(26, 0.242, 0.335, false,  10));

        locations.add(new PotLocation(27, 0.242, 0.362, false, 10));
        locations.add(new PotLocation(27, 0.254, 0.390, true,  10));

        locations.add(new PotLocation(28, 0.282, 0.485, false, 11));
        locations.add(new PotLocation(28, 0.328, 0.578, true, 11));

        locations.add(new PotLocation(29, 0.392, 0.658, false, 11));
        locations.add(new PotLocation(29, 0.452, 0.702, true,  12));

        locations.add(new PotLocation(30, 0.482, 0.720, false, 12));
        locations.add(new PotLocation(30, 0.514, 0.737, true, 12));

        locations.add(new PotLocation(31, 0.618, 0.715, false, 12));
        locations.add(new PotLocation(31, 0.705, 0.655, false, 13));

        locations.add(new PotLocation(32, 0.768, 0.568, false, 13));
        locations.add(new PotLocation(32, 0.802, 0.465, true, 13));

        locations.add(new PotLocation(33, 0.812, 0.442, false, 14));
        locations.add(new PotLocation(33, 0.815, 0.418, true, 14));

        locations.add(new PotLocation(35, 0.832, 0.325, false, 15));
    }

    private void loadPotImages() {
        String[] statuses = {
            "active", "inactive", "finished", "exploded"
        };
        String[] extensions = {".png", ".jpg", ".jpeg"};

        for (String status : statuses) {
            String baseName = playerColor + "_" + status;

            for (String ext : extensions) {
                BufferedImage img =
                        loadSingleImage("/images/" + baseName + ext);

                if (img != null) {
                    statusImages.put(status, img);
                    break;
                }
            }
        }
    }

    private BufferedImage loadSingleImage(String path) {
        try (InputStream is = Pot.class.getResourceAsStream(path)) {
            if (is != null) {
                return ImageIO.read(is);
            }
        } catch (Exception ignored) {
        }

        try {
            File localFile = new File("src" + path);
            if (localFile.exists()) {
                return ImageIO.read(localFile);
            }
        } catch (Exception ignored) {
        }

        return null;
    }

    private int clampSpaceIndex(int index) {
        if (locations.isEmpty()) {
            return Math.max(0, index);
        }

        return Math.max(0, Math.min(index, locations.size() - 1));
    }

    public String getStatusKey() {
        if (exploded) return "exploded";
        if (finished) return "finished";
        if (activeTurn) return "active";
        return "inactive";
    }

    public BufferedImage getCurrentStatusImage() {
        return statusImages.get(getStatusKey());
    }

    public String getImageName() {
        return playerColor + "_" + getStatusKey();
    }

    public void setActiveTurn(boolean activeTurn) {
        this.activeTurn = activeTurn;
    }

    public boolean isActiveTurn() {
        return activeTurn;
    }

    public void setFinished(boolean finished) {
        this.finished = finished;
    }

    public boolean isFinished() {
        return finished;
    }

    public boolean hasChips() {
        return !chipsInPot.isEmpty();
    }

    public int getTotalChipValue() {
        int sum = 0;

        for (IngredientChip chip : chipsInPot) {
            if (chip != null) {
                sum += chip.getVal();
            }
        }

        return sum;
    }

    public int getWhiteChipTotal() {
        int total = 0;

        for (IngredientChip chip : chipsInPot) {
            if (chip != null
                    && "white".equalsIgnoreCase(chip.getColor())) {
                total += chip.getVal();
            }
        }

        return total;
    }

    // 1. Update where the last placed chip sits
    public int getLastChipLocationIndex() {
        if (chipsInPot.isEmpty()) {
            return clampSpaceIndex(dropletLoc + ratStoneLoc);
        }
        return clampSpaceIndex(dropletLoc + ratStoneLoc + getTotalChipValue());
    }

    // 2. Update the scoring/coin space immediately AFTER the last chip
    public int getFinalChipLocationIndex() {
        if (chipsInPot.isEmpty()) {
            return clampSpaceIndex(dropletLoc + ratStoneLoc);
        }
        return clampSpaceIndex(dropletLoc + ratStoneLoc + getTotalChipValue() + 1);
    }

    public int getCurrentPotPosition() {
        return getFinalChipLocationIndex();
    }

    public void addChip(IngredientChip chip) {
        if (chip == null) {
            return;
        }

        chipsInPot.add(chip);
        lastDrawnChip = chip;

        if (getWhiteChipTotal() > EXPLOSION_LIMIT) {
            exploded = true;
        }
    }

    public IngredientChip useFlaskOnLastChip() {
        if (!hasFlask || lastDrawnChip == null
                || chipsInPot.isEmpty()) {
            return null;
        }

        IngredientChip removed =
                chipsInPot.remove(chipsInPot.size() - 1);

        hasFlask = false;
        exploded = getWhiteChipTotal() > EXPLOSION_LIMIT;

        lastDrawnChip = chipsInPot.isEmpty()
                ? null
                : chipsInPot.get(chipsInPot.size() - 1);

        return removed;
    }

 
    public void resetRoundPot() {
        chipsInPot.clear();
        lastDrawnChip = null;
        exploded = false;
        finished = false;

        coinsCount = 0;
    }

    public void resetPots() {
        resetRoundPot();
    }

    public boolean potExploded() {
        return exploded;
    }

    public IngredientChip getLastDrawnChip() {
        return lastDrawnChip;
    }

    public boolean isFlaskFull() {
        return hasFlask;
    }

    public void setFlaskFull(boolean flaskFull) {
        this.hasFlask = flaskFull;
    }

    public boolean buyFlask() {
        if (hasFlask || rubyCount < 2) {
            return false;
        }

        rubyCount -= 2;
        hasFlask = true;
        return true;
    }

    public boolean canAdvanceDroplet() {
        return dropletLoc < locations.size() - 1;
    }

    /** Atomically charges and advances; never charges if the droplet is at its cap. */
    public boolean buyDropletAdvance() {
        if (rubyCount < 2 || !canAdvanceDroplet()) {
            return false;
        }

        rubyCount -= 2;
        moveDropletForward();
        return true;
    }

    public void moveDropletForward() {
        moveDropletForward(1);
    }

    public void moveDropletForward(int steps) {
        if (steps > 0) {
            dropletLoc = clampSpaceIndex(dropletLoc + steps);
        }
    }

    public int getDropletLoc() {
        return dropletLoc;
    }

    public void setDropletLoc(int dropletLoc) {
        this.dropletLoc = clampSpaceIndex(dropletLoc);
    }

    public boolean increaseDroplet() {
        return buyDropletAdvance();
    }

    public void setRatStoneLoc(int ratStoneLoc) {
        this.ratStoneLoc = Math.max(0, ratStoneLoc);
    }

    public int getRatStoneLoc() {
        return ratStoneLoc;
    }

    public int getRubyCount() {
        return rubyCount;
    }

    public void setRubyCount(int amount) {
        this.rubyCount = Math.max(0, amount);
    }

    public void addRubies(int amount) {
        if (amount > 0) {
            this.rubyCount += amount;
        }
    }

    public void removeRubies(int amount) {
        if (amount > 0) {
            this.rubyCount = Math.max(0, this.rubyCount - amount);
        }
    }

    public int getCoinsCount() {
        return coinsCount;
    }

    public void setCoinsCount(int coinsCount) {
        this.coinsCount = Math.max(0, coinsCount);
    }

    public ArrayList<IngredientChip> getChipsInPot() {
        return chipsInPot;
    }

    public ArrayList<PotLocation> getLocations() {
        return locations;
    }

    public PotLocation getLocationAt(int index) {
        if (locations.isEmpty()) {
            return null;
        }

        return locations.get(clampSpaceIndex(index));
    }

    public int getVictoryPointsAt(int index) {
        PotLocation loc = getLocationAt(index);
        return loc != null ? loc.getVictoryPoints() : 0;
    }

    public boolean hasRubyAt(int index) {
        PotLocation loc = getLocationAt(index);
        return loc != null && loc.hasRuby();
    }

    public Rectangle getCardSlotBounds(int playerNum) {
        int col = (playerNum - 1) % 2;
        int row = (playerNum - 1) / 2;

        return new Rectangle(
                35 + col * 745,
                25 + row * 525,
                710,
                495);
    }

    public Rectangle getRenderedImageRect(int playerNum) {
        Rectangle slot = getCardSlotBounds(playerNum);
        BufferedImage img = getCurrentStatusImage();

        if (img == null || img.getWidth() <= 0
                || img.getHeight() <= 0) {
            return slot;
        }

        double imgAspect =
                (double) img.getWidth() / img.getHeight();
        double boxAspect =
                (double) slot.width / slot.height;

        int drawX = slot.x;
        int drawY = slot.y;
        int drawW = slot.width;
        int drawH = slot.height;

        if (imgAspect < boxAspect) {
            drawH = slot.height;
            drawW = (int) Math.round(slot.height * imgAspect);
            drawX = slot.x + (slot.width - drawW) / 2;
        } else {
            drawW = slot.width;
            drawH = (int) Math.round(slot.width / imgAspect);
            drawY = slot.y + (slot.height - drawH) / 2;
        }

        return new Rectangle(drawX, drawY, drawW, drawH);
    }

    public void drawPot(Graphics g, int playerNum) {
        if (g == null) {
            return;
        }

        Rectangle imgRect = getRenderedImageRect(playerNum);
        String status = getStatusKey();
        BufferedImage img = getCurrentStatusImage();

        if (img != null) {
            g.drawImage(
                    img,
                    imgRect.x,
                    imgRect.y,
                    imgRect.width,
                    imgRect.height,
                    null);
        } else {
            drawFallbackCauldron(
                    g,
                    imgRect.x,
                    imgRect.y,
                    imgRect.width,
                    imgRect.height,
                    status);
        }

        Graphics2D g2 = (Graphics2D) g;

        if ("exploded".equals(status)) {
            g2.setColor(new Color(220, 45, 45));
            g2.setStroke(new BasicStroke(5));
            g2.drawRoundRect(
                    imgRect.x, imgRect.y,
                    imgRect.width, imgRect.height,
                    24, 24);
        } else if ("active".equals(status)) {
            g2.setColor(new Color(250, 205, 50));
            g2.setStroke(new BasicStroke(5));
            g2.drawRoundRect(
                    imgRect.x, imgRect.y,
                    imgRect.width, imgRect.height,
                    24, 24);
        }

        int runningPos = dropletLoc + ratStoneLoc;

        // Optional: Draw visual indicators for Droplet (blue) and Rat Stone (gray)
        PotLocation dropLocObj = getLocationAt(dropletLoc);
        if (dropLocObj != null) {
            Point dp = dropLocObj.toScreenPoint(imgRect.x, imgRect.y, imgRect.width, imgRect.height);
            g.setColor(new Color(40, 140, 230));
            g.fillOval(dp.x - 14, dp.y - 14, 28, 28);
        }

        if (ratStoneLoc > 0) {
            PotLocation ratLocObj = getLocationAt(dropletLoc + ratStoneLoc);
            if (ratLocObj != null) {
                Point rp = ratLocObj.toScreenPoint(imgRect.x, imgRect.y, imgRect.width, imgRect.height);
                g.setColor(new Color(110, 105, 100));
                g.fillOval(rp.x - 14, rp.y - 14, 28, 28);
            }
        }

        for (IngredientChip chip : chipsInPot) {
            runningPos += chip.getVal();

            PotLocation loc = getLocationAt(runningPos);
            if (loc != null) {
                Point center = loc.toScreenPoint(
                        imgRect.x,
                        imgRect.y,
                        imgRect.width,
                        imgRect.height);

                chip.drawChip(g, center.x - 23, center.y - 23);
            }
        }
    }

    private void drawFallbackCauldron(
            Graphics g, int x, int y, int w, int h, String status) {
        g.setColor(new Color(226, 204, 162));
        g.fillRoundRect(x, y, w, h, 24, 24);

        int potDiameter = Math.min(w - 180, h - 120);
        int potX = x + (w - potDiameter) / 2;
        int potY = y + 48;

        g.setColor(new Color(155, 85, 45));
        g.fillOval(
                potX - 10,
                potY - 10,
                potDiameter + 20,
                potDiameter + 20);

        if ("exploded".equals(status)) {
            g.setColor(new Color(95, 35, 35));
        } else if ("finished".equals(status)) {
            g.setColor(new Color(45, 95, 85));
        } else if ("active".equals(status)) {
            g.setColor(new Color(65, 165, 145));
        } else {
            g.setColor(new Color(55, 125, 115));
        }

        g.fillOval(potX, potY, potDiameter, potDiameter);
    }





}

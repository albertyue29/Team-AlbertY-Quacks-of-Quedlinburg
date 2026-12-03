import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.GeneralPath;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BoardRenderer {
    private static final int[][] SEAL_CENTERS = {
            {235, 695},
            {415, 695},
            {235, 855},
            {415, 855}
    };

    private static final int[][] ROUND_LANTERN_CENTERS = buildRoundLanternCoords();

    private static final int[][] POT_SLOT_BOUNDS = {
            {40, 30, 710, 485},
            {780, 30, 710, 485},
            {40, 545, 710, 485},
            {780, 545, 710, 485}
    };

    private static final int[][] TRACK_COORDS = buildEstimatedTrackCoords();

    private final ResourceTracker tracker;

    public BoardRenderer(ResourceTracker tracker) {
        this.tracker = tracker;
    }

    private static int[][] buildRoundLanternCoords() {
        int[][] lanterns = new int[9][2];
        lanterns[0][0] = 406;
        lanterns[0][1] = 271;
        lanterns[1][0] = 519;
        lanterns[1][1] = 452;
        lanterns[2][0] = 620;
        lanterns[2][1] = 268;
        lanterns[7][0] = 1131;
        lanterns[7][1] = 449;

        for (int i = 3; i < 7; i++) {
            double t = (i - 2) / 5.0;
            lanterns[i][0] = (int) Math.round(lanterns[2][0] + t * (lanterns[7][0] - lanterns[2][0]));
            int baseY = (int) Math.round(lanterns[2][1] + t * (lanterns[7][1] - lanterns[2][1]));
            lanterns[i][1] = baseY + ((i % 2 == 0) ? -14 : 24);
        }

        lanterns[8][0] = lanterns[7][0] + 104;
        lanterns[8][1] = lanterns[7][1] - 65;
        return lanterns;
    }

    private static int[][] buildEstimatedTrackCoords() {
        int[][] coords = new int[51][2];

        int blX = 92;
        int blY = 985;
        int tlX = 71;
        int tlY = 67;
        int trX = 1435;
        int trY = 68;
        int brX = 1443;
        int brY = 966;

        coords[0][0] = blX;
        coords[0][1] = blY + 25;

        int outerLeftX = 91;
        int innerLeftX = 148;
        coords[1][0] = 100;
        coords[1][1] = 975;
        coords[2][0] = 93;
        coords[2][1] = 921;
        coords[3][0] = outerLeftX;
        coords[3][1] = 836;
        coords[4][0] = innerLeftX;
        coords[4][1] = 745;

        for (int s = 5; s <= 12; s++) {
            double t = (s - 4) / 8.0;
            int y = (int) Math.round(coords[4][1] + t * (tlY - coords[4][1]));
            int x = (s % 2 == 0) ? innerLeftX : outerLeftX;
            if (s == 12) {
                x = tlX;
                y = tlY;
            }
            coords[s][0] = x;
            coords[s][1] = y;
        }

        coords[26][0] = trX;
        coords[26][1] = trY;
        for (int s = 13; s < 26; s++) {
            double t = (s - 12) / 14.0;
            coords[s][0] = (int) Math.round(tlX + t * (trX - tlX));
            coords[s][1] = (int) Math.round(tlY + t * (trY - tlY));
        }

        coords[37][0] = brX;
        coords[37][1] = brY;
        int outerRightX = 1443;
        int innerRightX = 1384;
        for (int s = 27; s < 37; s++) {
            double t = (s - 26) / 11.0;
            int y = (int) Math.round(trY + t * (brY - trY));
            int x = (s % 2 == 1) ? innerRightX : outerRightX;
            coords[s][0] = x;
            coords[s][1] = y;
        }

        for (int s = 38; s <= 50; s++) {
            double t = (s - 37) / 13.0;
            coords[s][0] = (int) Math.round(brX + t * (blX - brX));
            coords[s][1] = (int) Math.round(brY + t * (blY - brY));
        }

        return coords;
    }

    public Color getPlayerAccentColor(int playerIndex) {
        switch (playerIndex) {
            case 0:
                return new Color(35, 90, 205);
            case 1:
                return new Color(40, 155, 65);
            case 2:
                return new Color(225, 180, 25);
            case 3:
                return new Color(195, 42, 42);
            default:
                return Color.GRAY;
        }
    }

    public String getPlayerLabelName(int playerIndex) {
        switch (playerIndex) {
            case 0:
                return "P1 (Blue)";
            case 1:
                return "P2 (Green)";
            case 2:
                return "P3 (Yellow)";
            case 3:
                return "P4 (Red)";
            default:
                return "P" + (playerIndex + 1);
        }
    }

    private Point getCenteredDropletPoint(Pot pot, int playerNum, int[] slotBounds, int dropletLoc) {
        int clampedLoc = Math.max(0, dropletLoc);
        if (pot != null) {
            PotLocation loc = pot.getLocationAt(clampedLoc);
            if (loc != null) {
                Rectangle imgRect = pot.getRenderedImageRect(playerNum);
                return loc.toScreenPoint(imgRect.x, imgRect.y, imgRect.width, imgRect.height);
            }
        }
        return tracker.getChipSpotInPot(pot, slotBounds, clampedLoc);
    }

    public void drawDropletShapeMarker(Graphics2D g2, int cx, int cy, Color circleColor, double scale) {
        Graphics2D d2 = (Graphics2D) g2.create();
        d2.translate(cx, cy);
        d2.scale(scale, scale);

        d2.setColor(circleColor);
        d2.fillOval(-16, -16, 32, 32);

        d2.setColor(Color.WHITE);
        d2.setStroke(new BasicStroke(2.2f));
        d2.drawOval(-16, -16, 32, 32);

        GeneralPath drop = new GeneralPath();
        drop.moveTo(0, -10);
        drop.curveTo(6, -2, 6, 4, 0, 9);
        drop.curveTo(-6, 4, -6, -2, 0, -10);
        drop.closePath();

        d2.setColor(Color.WHITE);
        d2.fill(drop);

        d2.dispose();
    }

    public void drawRatStoneMarker(Graphics2D g2, int cx, int cy, Color circleColor, double scale) {
        Graphics2D r2 = (Graphics2D) g2.create();
        r2.translate(cx, cy);
        r2.scale(scale, scale);

        r2.setColor(new Color(85, 80, 75));
        r2.fillOval(-16, -16, 32, 32);

        r2.setColor(circleColor);
        r2.setStroke(new BasicStroke(2.6f));
        r2.drawOval(-16, -16, 32, 32);

        r2.setColor(Color.WHITE);
        r2.setFont(new Font("SansSerif", Font.BOLD, 16));
        r2.drawString("R", -6, 6);

        r2.dispose();
    }


    public void drawPillButton(Graphics g, int x, int y, int w, int h, String label) {
        g.setColor(new Color(235, 185, 55));
        g.fillRoundRect(x, y, w, h, 35, 35);
        g.setColor(new Color(45, 30, 15));
        g.drawRoundRect(x, y, w, h, 35, 35);
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.drawString(label, x + 22, y + (h / 2) + 8);
    }

    public void drawPlayerPotCards(
            Graphics g,
            Player[] players,
            String gameState,
            int activePlayer,
            boolean[] playerFinishedRound,
            String statusMessage) {
        Graphics2D g2 = (Graphics2D) g.create();
        for (int i = 0; i < players.length; i++) {
            int[] b = POT_SLOT_BOUNDS[i];
            Color accent = getPlayerAccentColor(i);
            boolean isCurrent = "ROUND".equals(gameState) && (activePlayer - 1 == i);

            Color tint = new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), isCurrent ? 48 : 22);
            g2.setColor(tint);
            g2.fillRoundRect(b[0], b[1], b[2], b[3], 24, 24);

            g2.setColor(isCurrent ? new Color(245, 200, 65) : accent);
            g2.setStroke(new BasicStroke(isCurrent ? 5f : 3f));
            g2.drawRoundRect(b[0], b[1], b[2], b[3], 24, 24);

            Pot pot = players[i].getPot();
            pot.drawPot(g, i + 1);
            players[i].drawPlayer(g);

            int droplets = Math.max(0, tracker.getDroplets(players, i + 1));
            Point spot = getCenteredDropletPoint(pot, i + 1, b, droplets);
            double markerScale = 1.0 + Math.min(droplets, 8) * 0.03;
            drawDropletShapeMarker(g2, spot.x, spot.y, accent, markerScale);

            int ratTails = Math.max(0, pot.getRatStoneLoc());
            if (ratTails > 0) {
                Point ratSpot = getCenteredDropletPoint(pot, i + 1, b, droplets + ratTails);
                drawRatStoneMarker(g2, ratSpot.x, ratSpot.y, accent, markerScale);
            }

            String statusText = formatPlayerStatusSummary(players, gameState, activePlayer, playerFinishedRound, i + 1);
            g2.setColor(new Color(24, 20, 18, 225));
            g2.fillRoundRect(b[0] + 12, b[1] + b[3] - 46, b[2] - 24, 36, 14, 14);

            g2.setColor(accent);
            g2.fillOval(b[0] + 20, b[1] + b[3] - 38, 20, 20);

            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 17));
            g2.drawString(getPlayerLabelName(i) + " " + statusText, b[0] + 48, b[1] + b[3] - 22);
        }
        g2.dispose();
    }

    public String formatPlayerStatusSummary(
            Player[] players,
            String gameState,
            int activePlayer,
            boolean[] playerFinishedRound,
            int playerNum) {
        Player p = players[playerNum - 1];
        Pot pot = p.getPot();
        String stateTag;
        if (pot.potExploded()) {
            stateTag = "EXPLODED";
        } else if (playerFinishedRound[playerNum - 1]) {
            stateTag = "FINISHED";
        } else if ("ROUND".equals(gameState) && activePlayer == playerNum) {
            stateTag = "ACTIVE TURN";
        } else {
            stateTag = "WAITING";
        }
        int droplets = tracker.getDroplets(players, playerNum);
        int ratTails = pot.getRatStoneLoc();
        int finalPos = tracker.getFinalChipPotPosition(pot);
        int displayPos = (finalPos > 0) ? finalPos : (droplets + ratTails);
        int bombs = tracker.getCherryBombTotal(pot);
        int rubies = tracker.getRubies(players, playerNum);
        return "[" + stateTag + "] Pos:" + displayPos
                + " | Bombs:" + bombs
                + " | Droplet:" + droplets
                + " | Rats:" + ratTails
                + " | Rubies:" + rubies;
    }

    public void drawScoreboardScreen(
            Graphics g,
            BufferedImage scoreboardImage,
            Player[] players,
            Scoreboard scoreboard,
            int currentRound,
            Rectangle continueBox,
            int panelW,
            int panelH,
            int curW,
            int curH) {
        if (g == null) {
            return;
        }

        double sx = curW / (double) panelW;
        double sy = curH / (double) panelH;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.scale(sx, sy);

        if (scoreboardImage != null) {
            g2.drawImage(scoreboardImage, 0, 0, 1525, panelH, null);
        } else {
            g2.setColor(new Color(40, 32, 28));
            g2.fillRect(0, 0, 1525, panelH);
        }

        g2.setColor(new Color(228, 205, 162));
        g2.fillRect(1525, 0, panelW - 1525, panelH);

        g2.setColor(Color.BLACK);
        g2.setFont(new Font("SansSerif", Font.BOLD, 54));
        g2.drawString("?", 1850, 70);

        drawFlameOnCurrentRoundLantern(g2, currentRound);

        Map<Integer, List<Integer>> groupsByScore = new LinkedHashMap<>();
        for (int i = 0; i < players.length; i++) {
            int pts = Math.max(0, tracker.getPlayerPointsDisplay(players[i], scoreboard, i + 1));
            groupsByScore.computeIfAbsent(pts, k -> new ArrayList<>()).add(i);
        }

        for (Map.Entry<Integer, List<Integer>> entry : groupsByScore.entrySet()) {
            int pts = entry.getKey();
            List<Integer> group = entry.getValue();
            for (int idx = 0; idx < group.size(); idx++) {
                int pIdx = group.get(idx);
                Point base = getBaseMarkerPosition(pIdx, pts);
                Point spread = getSpreadOffset(idx, group.size());
                int px = base.x + spread.x;
                int py = base.y + spread.y;

                Color accent = getPlayerAccentColor(pIdx);
                g2.setColor(accent);
                g2.fillOval(px - 22, py - 22, 44, 44);

                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(3.5f));
                g2.drawOval(px - 22, py - 22, 44, 44);

                g2.setFont(new Font("SansSerif", Font.BOLD, 20));
                g2.drawString(String.valueOf(pIdx + 1), px - 6, py + 7);
            }
        }

        drawPillButton(g2, continueBox.x, continueBox.y, continueBox.width, continueBox.height, "Continue");
        g2.dispose();
    }

    public void drawRubyChoiceScreen(
            Graphics g,
            Player[] players,
            int pNum,
            Rectangle dropletBox,
            Rectangle flaskBox,
            Rectangle skipBox,
            int panelW,
            int panelH,
            int curW,
            int curH) {
        if (g == null) {
            return;
        }
        int rubies = tracker.getRubies(players, pNum);
        int droplets = tracker.getDroplets(players, pNum);
        Color accent = getPlayerAccentColor(pNum - 1);

        double sx = curW / (double) panelW;
        double sy = curH / (double) panelH;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.scale(sx, sy);

        g2.setColor(new Color(32, 22, 34));
        g2.fillRect(0, 0, panelW, panelH);

        g2.setColor(new Color(235, 220, 175));
        g2.fillRoundRect(300, 180, 1320, 620, 40, 40);

        g2.setColor(new Color(175, 35, 75));
        g2.setStroke(new BasicStroke(6f));
        g2.drawRoundRect(300, 180, 1320, 620, 40, 40);

        g2.setColor(new Color(30, 22, 14));
        g2.setFont(new Font("Serif", Font.BOLD, 44));
        g2.drawString("Player " + pNum + " Post-Buying Ruby Choice (2 Rubies)", 470, 270);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 28));
        g2.drawString("Rubies available: " + rubies + " | Starting Droplet Loc: " + droplets, 540, 345);

        g2.setColor(new Color(225, 240, 255));
        g2.fillRoundRect(dropletBox.x, dropletBox.y, dropletBox.width, dropletBox.height, 30, 30);
        g2.setColor(new Color(35, 110, 195));
        g2.drawRoundRect(dropletBox.x, dropletBox.y, dropletBox.width, dropletBox.height, 30, 30);
        drawDropletShapeMarker(g2, dropletBox.x + 38, dropletBox.y + 72, accent, 0.85);
        g2.setColor(new Color(25, 30, 40));
        g2.setFont(new Font("SansSerif", Font.BOLD, 25));
        g2.drawString("Advance Droplet (+1)", dropletBox.x + 70, dropletBox.y + 80);

        g2.setColor(new Color(230, 250, 235));
        g2.fillRoundRect(flaskBox.x, flaskBox.y, flaskBox.width, flaskBox.height, 30, 30);
        g2.setColor(new Color(45, 140, 75));
        g2.drawRoundRect(flaskBox.x, flaskBox.y, flaskBox.width, flaskBox.height, 30, 30);
        g2.setColor(new Color(25, 35, 28));
        g2.setFont(new Font("SansSerif", Font.BOLD, 26));
        g2.drawString("Refill Flask", flaskBox.x + 102, flaskBox.y + 82);

        g2.setColor(new Color(245, 235, 205));
        g2.fillRoundRect(skipBox.x, skipBox.y, skipBox.width, skipBox.height, 30, 30);
        g2.setColor(new Color(110, 90, 65));
        g2.drawRoundRect(skipBox.x, skipBox.y, skipBox.width, skipBox.height, 30, 30);
        g2.setColor(new Color(30, 22, 14));
        g2.setFont(new Font("SansSerif", Font.BOLD, 26));
        g2.drawString("Keep Rubies", skipBox.x + 88, skipBox.y + 82);

        g2.dispose();
    }

    public void drawExplodedChoiceScreen(
            Graphics g,
            Player[] players,
            int pNum,
            Rectangle vpBox,
            Rectangle shopBox,
            int panelW,
            int panelH,
            int curW,
            int curH) {
        if (g == null) {
            return;
        }
        Pot pot = players[pNum - 1].getPot();
        int finalPos = tracker.getFinalChipPotPosition(pot);
        int vpReward = (finalPos > 0) ? pot.getVictoryPointsAt(finalPos) : 0;

        double sx = curW / (double) panelW;
        double sy = curH / (double) panelH;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.scale(sx, sy);

        g2.setColor(new Color(45, 22, 22));
        g2.fillRect(0, 0, panelW, panelH);

        g2.setColor(new Color(235, 220, 175));
        g2.fillRoundRect(340, 180, 1240, 620, 40, 40);

        g2.setColor(new Color(185, 45, 45));
        g2.setStroke(new BasicStroke(6f));
        g2.drawRoundRect(340, 180, 1240, 620, 40, 40);

        g2.setColor(new Color(30, 22, 14));
        g2.setFont(new Font("Serif", Font.BOLD, 44));
        g2.drawString("Player " + pNum + " Pot Exploded — Choose One", 520, 270);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 28));
        g2.drawString("You cannot do both: gain " + vpReward + " VP (no shopping) OR shop (no pot VP).", 440, 345);

        g2.setColor(new Color(245, 235, 205));
        g2.fillRoundRect(vpBox.x, vpBox.y, vpBox.width, vpBox.height, 30, 30);
        g2.setColor(new Color(185, 45, 45));
        g2.drawRoundRect(vpBox.x, vpBox.y, vpBox.width, vpBox.height, 30, 30);
        g2.setColor(new Color(30, 22, 14));
        g2.setFont(new Font("SansSerif", Font.BOLD, 28));
        g2.drawString("Gain +" + vpReward + " VP (No Shop)", vpBox.x + 65, vpBox.y + 80);

        g2.setColor(new Color(245, 235, 205));
        g2.fillRoundRect(shopBox.x, shopBox.y, shopBox.width, shopBox.height, 30, 30);
        g2.setColor(new Color(45, 120, 65));
        g2.drawRoundRect(shopBox.x, shopBox.y, shopBox.width, shopBox.height, 30, 30);
        g2.setColor(new Color(30, 22, 14));
        g2.setFont(new Font("SansSerif", Font.BOLD, 28));
        g2.drawString("Shop Instead (No VP)", shopBox.x + 80, shopBox.y + 80);

        g2.dispose();
    }

    private Point getBaseMarkerPosition(int playerIndex, int score) {
        if (score <= 0) {
            return new Point(SEAL_CENTERS[playerIndex][0], SEAL_CENTERS[playerIndex][1]);
        }
        int clamped = Math.max(1, Math.min(50, score));
        return new Point(TRACK_COORDS[clamped][0], TRACK_COORDS[clamped][1]);
    }

    private Point getSpreadOffset(int indexInGroup, int groupSize) {
        if (groupSize <= 1) {
            return new Point(0, 0);
        }
        double radius = 26.0;
        double angle = -Math.PI / 2.0 + (2.0 * Math.PI * indexInGroup) / groupSize;
        int dx = (int) Math.round(Math.cos(angle) * radius);
        int dy = (int) Math.round(Math.sin(angle) * radius);
        return new Point(dx, dy);
    }

    private void drawFlameOnCurrentRoundLantern(Graphics2D g2, int currentRound) {
        int roundIdx = Math.max(0, Math.min(8, currentRound - 1));
        int cx = ROUND_LANTERN_CENTERS[roundIdx][0];
        int cy = ROUND_LANTERN_CENTERS[roundIdx][1];

        int[] fx = {cx, cx + 22, cx + 16, cx, cx - 16, cx - 22};
        int[] fy = {cy - 34, cy - 8, cy + 18, cy + 28, cy + 18, cy - 8};

        g2.setColor(new Color(255, 225, 65));
        g2.fillPolygon(fx, fy, 6);

        g2.setColor(new Color(235, 110, 20));
        g2.setStroke(new BasicStroke(3f));
        g2.drawPolygon(fx, fy, 6);

        g2.setColor(new Color(255, 250, 190));
        g2.fillOval(cx - 8, cy - 2, 16, 20);
    }
}
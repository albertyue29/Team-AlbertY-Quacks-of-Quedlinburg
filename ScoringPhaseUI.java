import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.imageio.ImageIO;

public class ScoringPhaseUI {
    public static final Rectangle ROLL_DICE_BOX = new Rectangle(745, 550, 430, 115);
    public static final Rectangle CONTINUE_TO_BUYING_BOX = new Rectangle(745, 695, 430, 105);

    private static class RecordedDieRoll {
        final int playerNum;
        final int rollVal;
        final String iconKey;
        final String label;

        RecordedDieRoll(int playerNum, int rollVal, String iconKey, String label) {
            this.playerNum = playerNum;
            this.rollVal = rollVal;
            this.iconKey = iconKey;
            this.label = label;
        }
    }

    private final Random rng = new Random();
    private final List<Integer> leaderQueue = new ArrayList<Integer>();
    private final List<RecordedDieRoll> rollHistory = new ArrayList<RecordedDieRoll>();
    private int currentLeaderIdx = 0;
    private int topPotSpace = 0;
    private String lastRollSummary = "None yet";

    private BufferedImage roundBackground;
    private Map<String, BufferedImage> diceImages;

    public ScoringPhaseUI() {
        loadAssets();
    }

    private void loadAssets() {
        roundBackground = loadImageWithFallback("/images/Round_Bkgd.png", "/images/round_bkgd.png");
        diceImages = new HashMap<String, BufferedImage>();
        diceImages.put("dice_1", loadImageWithFallback("/images/Dice_1.png", "/images/dice_1.png"));
        diceImages.put("dice_2", loadImageWithFallback("/images/Dice_2.png", "/images/dice_2.png"));
        diceImages.put("dice_droplet", loadImageWithFallback("/images/Dice_Droplet.png", "/images/Dice_Droplet"));
        diceImages.put("dice_pumpkin", loadImageWithFallback("/images/Dice_Pumpkin.png", "/images/Dice_Pumpkin"));
        diceImages.put("dice_ruby", loadImageWithFallback("/images/Dice_Ruby.png", "/images/Dice_Ruby"));
    }

    private BufferedImage loadImageWithFallback(String primaryPath, String secondaryPath) {
        BufferedImage img = loadImage(primaryPath);
        if (img == null && secondaryPath != null) {
            img = loadImage(secondaryPath);
        }
        return img;
    }

    private BufferedImage loadImage(String path) {
        try (InputStream is = ScoringPhaseUI.class.getResourceAsStream(path)) {
            if (is != null) {
                return ImageIO.read(is);
            }
        } catch (Exception ignored) {
        }
        try {
            File file = new File("src" + path);
            if (file.exists()) {
                return ImageIO.read(file);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public void startScoring(Player[] players, Scoreboard scoreboard) {
        leaderQueue.clear();
        rollHistory.clear();
        currentLeaderIdx = 0;
        lastRollSummary = "None yet";
        topPotSpace = 0;

        if (players == null) {
            return;
        }

        for (int i = 0; i < players.length; i++) {
            Player p = players[i];
            if (p != null && p.getPot() != null && !p.getPot().potExploded()) {
                int space = p.getPot().getFinalChipLocationIndex();
                if (space > topPotSpace) {
                    topPotSpace = space;
                }
            }
        }

        for (int i = 0; i < players.length; i++) {
            Player p = players[i];
            if (p != null && p.getPot() != null && !p.getPot().potExploded()) {
                if (p.getPot().getFinalChipLocationIndex() == topPotSpace) {
                    leaderQueue.add(i + 1);
                }
            }
        }
    }

    public boolean hasRemainingLeadersToRoll() {
        return currentLeaderIdx < leaderQueue.size();
    }

    public int getCurrentLeaderPlayerNum() {
        if (!hasRemainingLeadersToRoll()) {
            return -1;
        }
        return leaderQueue.get(currentLeaderIdx);
    }

    public boolean rollDiceForCurrentLeader(Player[] players, Scoreboard scoreboard, String[] outMsg) {
        if (!hasRemainingLeadersToRoll()) {
            if (outMsg != null && outMsg.length > 0) {
                outMsg[0] = "All leaders have rolled.";
            }
            return true;
        }

        int pNum = leaderQueue.get(currentLeaderIdx);
        currentLeaderIdx++;

        int roll = rng.nextInt(6) + 1;
        String iconKey;
        String effectText;

        Player p = (players != null && pNum >= 1 && pNum <= players.length) ? players[pNum - 1] : null;
        Pot pot = (p != null) ? p.getPot() : null;
        Bag bag = (p != null) ? p.getBag() : null;

        if (roll == 1) {
            iconKey = "dice_1";
            effectText = "+1 VP";
            if (p != null) p.addPoints(1);
            if (scoreboard != null) scoreboard.addPoints(pNum, 1);
        } else if (roll == 2) {
            iconKey = "dice_2";
            effectText = "+2 VP";
            if (p != null) p.addPoints(2);
            if (scoreboard != null) scoreboard.addPoints(pNum, 2);
        } else if (roll == 3) {
            iconKey = "dice_droplet";
            effectText = "+1 Droplet";
            if (pot != null) pot.moveDropletForward(1);
        } else if (roll == 4) {
            iconKey = "dice_pumpkin";
            effectText = "+1 Pumpkin";
            if (bag != null) bag.addChip(new IngredientChip("orange", 1));
        } else if (roll == 5) {
            iconKey = "dice_ruby";
            effectText = "+1 Ruby";
            if (pot != null) pot.addRubies(1);
        } else {
            iconKey = "dice_1";
            effectText = "+1 VP";
            if (p != null) p.addPoints(1);
            if (scoreboard != null) scoreboard.addPoints(pNum, 1);
        }

        String summary = "Player " + pNum + " rolled " + roll + " (" + effectText + ")";
        lastRollSummary = summary;
        rollHistory.add(new RecordedDieRoll(pNum, roll, iconKey, effectText));

        String nextStr = hasRemainingLeadersToRoll()
                ? "Next to roll: Player " + leaderQueue.get(currentLeaderIdx) + "."
                : "All leaders done.";
        if (outMsg != null && outMsg.length > 0) {
            outMsg[0] = summary + " -> " + nextStr;
        }

        return !hasRemainingLeadersToRoll();
    }

    public void draw(Graphics g, int panelW, int panelH, int curW, int curH,
                     Player[] players, String statusMessage) {
        if (g == null) {
            return;
        }

        if (roundBackground != null) {
            g.drawImage(roundBackground, 0, 0, panelW, panelH, null);
        } else {
            g.setColor(new Color(24, 20, 32));
            g.fillRect(0, 0, panelW, panelH);
        }

        int cardX = 360;
        int cardY = 175;
        int cardW = 1200;
        int cardH = 720;

        g.setColor(new Color(238, 211, 150));
        g.fillRoundRect(cardX, cardY, cardW, cardH, 36, 36);
        g.setColor(new Color(214, 168, 56));
        g.drawRoundRect(cardX, cardY, cardW, cardH, 36, 36);

        g.setColor(new Color(28, 22, 16));
        g.setFont(new Font("Serif", Font.BOLD, 44));
        g.drawString("Leader Bonus Roll", 755, 245);

        StringBuilder leadersText = new StringBuilder();
        for (int i = 0; i < leaderQueue.size(); i++) {
            if (i > 0) leadersText.append(", ");
            leadersText.append("P").append(leaderQueue.get(i));
        }
        String leaderDisplay = leadersText.length() > 0 ? leadersText.toString() : "None";

        g.setFont(new Font("SansSerif", Font.BOLD, 28));
        g.drawString("Highest Non-Exploded Leader(s): " + leaderDisplay + " (Top: " + topPotSpace + ")", 440, 315);

        String currentRollerStr = hasRemainingLeadersToRoll()
                ? "Player " + leaderQueue.get(currentLeaderIdx)
                : "None (Complete)";
        g.drawString("Current Roller: " + currentRollerStr, 440, 362);
        g.drawString("Last Roll: " + lastRollSummary, 440, 410);

        int stripStartX = 440;
        int stripY = 432;
        for (int i = 0; i < rollHistory.size(); i++) {
            RecordedDieRoll r = rollHistory.get(i);
            int bx = stripStartX + i * 245;
            BufferedImage img = (diceImages != null) ? diceImages.get(r.iconKey) : null;
            if (img != null) {
                g.drawImage(img, bx, stripY, 64, 64, null);
            } else {
                g.setColor(new Color(90, 65, 35));
                g.fillRoundRect(bx, stripY, 64, 64, 12, 12);
                g.setColor(Color.WHITE);
                g.setFont(new Font("SansSerif", Font.BOLD, 22));
                g.drawString(String.valueOf(r.rollVal), bx + 24, stripY + 40);
            }
            g.setColor(new Color(35, 25, 15));
            g.setFont(new Font("SansSerif", Font.BOLD, 18));
            g.drawString("P" + r.playerNum + ": " + r.label, bx + 72, stripY + 38);
        }

        if (hasRemainingLeadersToRoll()) {
            g.setColor(new Color(235, 185, 55));
            g.fillRoundRect(ROLL_DICE_BOX.x, ROLL_DICE_BOX.y,
                    ROLL_DICE_BOX.width, ROLL_DICE_BOX.height, 24, 24);
            g.setColor(new Color(28, 22, 16));
            g.setFont(new Font("SansSerif", Font.BOLD, 34));
            g.drawString("Roll Die", ROLL_DICE_BOX.x + 145, ROLL_DICE_BOX.y + 68);
        } else {
            g.setColor(new Color(75, 165, 115));
            g.fillRoundRect(CONTINUE_TO_BUYING_BOX.x, CONTINUE_TO_BUYING_BOX.y,
                    CONTINUE_TO_BUYING_BOX.width, CONTINUE_TO_BUYING_BOX.height, 24, 24);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 30));
            g.drawString("Evaluate & Score", CONTINUE_TO_BUYING_BOX.x + 88, CONTINUE_TO_BUYING_BOX.y + 63);
        }

        if (statusMessage != null && !statusMessage.isEmpty()) {
            g.setColor(new Color(28, 22, 16));
            g.setFont(new Font("SansSerif", Font.BOLD, 22));
            g.drawString(statusMessage, 440, 845);
        }
    }
}
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

public class ScoringPhaseUI {
    public static final Rectangle ROLL_DICE_BOX = new Rectangle(740, 520, 440, 120);
    public static final Rectangle CONTINUE_TO_BUYING_BOX = new Rectangle(740, 680, 440, 100);

    private final Random rng = new Random();
    private final ArrayList<Integer> leaderPlayerNums = new ArrayList<>();
    private final ArrayList<Boolean> leaderRolled = new ArrayList<>();
    private int currentLeaderQueueIndex = 0;
    private int lastDieRoll = 0;
    private int lastRollingPlayerNum = 0;
    private int detectedMaxValue = 0;

    public void startScoring(Player[] players) {
        startScoring(players, null);
    }

    public void startScoring(Player[] players, Scoreboard scoreboard) {
        leaderPlayerNums.clear();
        leaderRolled.clear();
        currentLeaderQueueIndex = 0;
        lastDieRoll = 0;
        lastRollingPlayerNum = 0;
        detectedMaxValue = 0;

        if (players == null || players.length == 0) {
            return;
        }

        int[] values = new int[players.length];
        boolean[] exploded = new boolean[players.length];
        int maxVal = Integer.MIN_VALUE;

        for (int i = 0; i < players.length; i++) {
            exploded[i] = isPlayerExplodedSafe(players[i]);
            int potPos = getPotPositionSafe(players[i]);
            int pScore = getPlayerScoreSafe(players[i]);
            int sbScore = getScoreboardScoreSafe(scoreboard, i + 1);

            int val = (potPos > 0) ? potPos : Math.max(pScore, sbScore);
            values[i] = val;

            if (!exploded[i] && val > maxVal) {
                maxVal = val;
            }
        }

        if (maxVal == Integer.MIN_VALUE) {
            detectedMaxValue = 0;
            System.out.println("[SCORING_LEADERS] all players exploded; no bonus roll.");
            return;
        }

        detectedMaxValue = maxVal;

        for (int i = 0; i < players.length; i++) {
            if (!exploded[i] && values[i] == maxVal) {
                leaderPlayerNums.add(i + 1);
                leaderRolled.add(false);
            }
        }

        System.out.println("[SCORING_LEADERS] values=" + Arrays.toString(values)
                + " exploded=" + Arrays.toString(exploded)
                + " max=" + maxVal
                + " leaders=" + leaderPlayerNums);
    }

    public int getCurrentLeaderPlayerNum() {
        for (int i = 0; i < leaderPlayerNums.size(); i++) {
            if (!leaderRolled.get(i)) {
                return leaderPlayerNums.get(i);
            }
        }
        return leaderPlayerNums.isEmpty() ? 1 : leaderPlayerNums.get(0);
    }

    public boolean hasRemainingLeadersToRoll() {
        for (int i = 0; i < leaderRolled.size(); i++) {
            if (!leaderRolled.get(i)) {
                return true;
            }
        }
        return false;
    }

    public boolean rollDiceForCurrentLeader(Player[] players, Scoreboard scoreboard, String[] outMessage) {
        if (!hasRemainingLeadersToRoll()) {
            if (outMessage != null && outMessage.length > 0) {
                outMessage[0] = "No eligible non-exploded leaders remaining.";
            }
            return true;
        }

        int idxToRoll = -1;
        for (int i = 0; i < leaderRolled.size(); i++) {
            if (!leaderRolled.get(i)) {
                idxToRoll = i;
                break;
            }
        }

        if (idxToRoll == -1) {
            return true;
        }

        int playerNum = leaderPlayerNums.get(idxToRoll);
        leaderRolled.set(idxToRoll, true);
        currentLeaderQueueIndex = idxToRoll + 1;

        int roll = rng.nextInt(6) + 1;
        lastDieRoll = roll;
        lastRollingPlayerNum = playerNum;

        Player leader = (players != null && playerNum >= 1 && playerNum <= players.length)
                ? players[playerNum - 1]
                : null;

        String bonusText = applyDieRollBonus(leader, scoreboard, playerNum, roll);
        boolean allDone = !hasRemainingLeadersToRoll();

        if (outMessage != null && outMessage.length > 0) {
            String roleLabel = (leaderPlayerNums.size() > 1) ? "Tied Leader" : "Leader";
            String nextHint = allDone
                    ? " -> Proceeding to evaluation."
                    : " -> Next to roll: Player " + getCurrentLeaderPlayerNum() + ".";
            outMessage[0] = "Player " + playerNum + " (" + roleLabel + ") rolled " + roll
                    + ": " + bonusText + nextHint;
        }

        return allDone;
    }

    private String applyDieRollBonus(Player player, Scoreboard scoreboard, int playerNum, int roll) {
        if (player == null) {
            return "No bonus";
        }
        if (roll == 1 || roll == 2) {
            addPointsSafe(player, scoreboard, playerNum, 1);
            return "+1 VP";
        } else if (roll == 3 || roll == 4) {
            advanceDropletSafe(player, 1);
            return "+1 Droplet";
        } else if (roll == 5) {
            addRubySafe(player, 1);
            return "+1 Ruby";
        } else {
            addChipSafe(player, new IngredientChip("orange", 1));
            return "+1 Orange (1) chip to bag";
        }
    }

    public void draw(Graphics g, int panelW, int panelH, int curW, int curH,
                     Player[] players, String statusMessage) {
        if (g == null) {
            return;
        }
        double sx = curW / (double) panelW;
        double sy = curH / (double) panelH;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.scale(sx, sy);

        g2.setColor(new Color(32, 26, 38));
        g2.fillRect(0, 0, panelW, panelH);

        g2.setColor(new Color(235, 220, 175));
        g2.fillRoundRect(340, 140, 1240, 720, 40, 40);

        g2.setColor(new Color(215, 170, 55));
        g2.setStroke(new BasicStroke(6f));
        g2.drawRoundRect(340, 140, 1240, 720, 40, 40);

        g2.setColor(new Color(30, 22, 14));
        g2.setFont(new Font("Serif", Font.BOLD, 46));
        g2.drawString("Leader Bonus Roll", 760, 220);

        String leadersText = leaderPlayerNums.isEmpty()
                ? "None (all pots exploded)"
                : formatLeaderList() + " (Top: " + detectedMaxValue + ")";
        g2.setFont(new Font("SansSerif", Font.BOLD, 28));
        g2.drawString("Highest Non-Exploded Leader(s): " + leadersText, 490, 290);

        if (hasRemainingLeadersToRoll()) {
            g2.drawString("Current Roller: Player " + getCurrentLeaderPlayerNum(), 490, 340);
        } else {
            g2.drawString("No remaining leader rolls.", 490, 340);
        }

        if (lastRollingPlayerNum > 0 && lastDieRoll > 0) {
            g2.drawString("Last Roll: Player " + lastRollingPlayerNum + " rolled " + lastDieRoll, 490, 395);
        }

        if (hasRemainingLeadersToRoll()) {
            g2.setColor(new Color(235, 185, 55));
            g2.fillRoundRect(ROLL_DICE_BOX.x, ROLL_DICE_BOX.y,
                    ROLL_DICE_BOX.width, ROLL_DICE_BOX.height, 32, 32);
            g2.setColor(new Color(40, 25, 10));
            g2.setFont(new Font("SansSerif", Font.BOLD, 34));
            g2.drawString("Roll Die", ROLL_DICE_BOX.x + 145, ROLL_DICE_BOX.y + 72);
        }

        g2.setColor(new Color(195, 175, 130));
        g2.fillRoundRect(CONTINUE_TO_BUYING_BOX.x, CONTINUE_TO_BUYING_BOX.y,
                CONTINUE_TO_BUYING_BOX.width, CONTINUE_TO_BUYING_BOX.height, 28, 28);
        g2.setColor(new Color(40, 25, 10));
        g2.setFont(new Font("SansSerif", Font.BOLD, 26));
        String btnText = hasRemainingLeadersToRoll() ? "Skip / Evaluate Now" : "Evaluate Now";
        g2.drawString(btnText, CONTINUE_TO_BUYING_BOX.x + 105, CONTINUE_TO_BUYING_BOX.y + 59);

        if (statusMessage != null && !statusMessage.isEmpty()) {
            g2.setColor(new Color(35, 22, 12));
            g2.setFont(new Font("SansSerif", Font.BOLD, 22));
            g2.drawString(statusMessage, 380, 825);
        }

        g2.dispose();
    }

    private String formatLeaderList() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < leaderPlayerNums.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append("P").append(leaderPlayerNums.get(i));
        }
        return sb.toString();
    }

    private boolean isPlayerExplodedSafe(Player player) {
        if (player == null || player.getPot() == null) {
            return false;
        }
        Pot pot = player.getPot();
        String[] methods = {"potExploded", "isExploded", "hasExploded"};
        for (String name : methods) {
            try {
                Method m = pot.getClass().getMethod(name);
                Object val = m.invoke(pot);
                if (val instanceof Boolean) {
                    return (Boolean) val;
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    private int getPotPositionSafe(Player player) {
        if (player == null || player.getPot() == null) {
            return 0;
        }
        Pot pot = player.getPot();
        String[] methods = {"getCurrentPotPosition", "getPotPosition", "getPosition"};
        for (String name : methods) {
            try {
                Method m = pot.getClass().getMethod(name);
                Object val = m.invoke(pot);
                if (val instanceof Integer) {
                    return (Integer) val;
                }
            } catch (Exception ignored) {
            }
        }
        String[] fields = {"currentPotPosition", "potPosition", "position", "potLoc"};
        for (String fieldName : fields) {
            try {
                Field f = pot.getClass().getDeclaredField(fieldName);
                f.setAccessible(true);
                Object val = f.get(pot);
                if (val instanceof Integer) {
                    return (Integer) val;
                }
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    private int getPlayerScoreSafe(Player player) {
        if (player == null) {
            return 0;
        }
        String[] methods = {"getPlayerScore", "getScore", "getPoints"};
        for (String name : methods) {
            try {
                Method m = player.getClass().getMethod(name);
                Object val = m.invoke(player);
                if (val instanceof Integer) {
                    return (Integer) val;
                }
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    private int getScoreboardScoreSafe(Scoreboard scoreboard, int playerNum) {
        if (scoreboard == null) {
            return 0;
        }
        String[] methods = {"getScore", "getPoints", "getPlayerScore"};
        for (String name : methods) {
            try {
                Method m = scoreboard.getClass().getMethod(name, int.class);
                Object val = m.invoke(scoreboard, playerNum);
                if (val instanceof Integer) {
                    return (Integer) val;
                }
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    private void addPointsSafe(Player player, Scoreboard scoreboard, int playerNum, int pts) {
        if (player != null) {
            try {
                Method m = player.getClass().getMethod("addPoints", int.class);
                m.invoke(player, pts);
            } catch (Exception ignored) {
            }
        }
        if (scoreboard != null) {
            try {
                Method m = scoreboard.getClass().getMethod("addPoints", int.class, int.class);
                m.invoke(scoreboard, playerNum, pts);
            } catch (Exception ignored) {
            }
        }
    }

    private void addRubySafe(Player player, int amount) {
        if (player == null || player.getPot() == null) {
            return;
        }
        Pot pot = player.getPot();
        try {
            Method m = pot.getClass().getMethod("addRubies", int.class);
            m.invoke(pot, amount);
            return;
        } catch (Exception ignored) {
        }
        try {
            Field f = pot.getClass().getDeclaredField("rubyCount");
            f.setAccessible(true);
            f.setInt(pot, f.getInt(pot) + amount);
        } catch (Exception ignored) {
        }
    }

    private void advanceDropletSafe(Player player, int steps) {
        if (player == null) {
            return;
        }
        for (int s = 0; s < steps; s++) {
            try {
                Method m = player.getClass().getMethod("increaseDroplet");
                m.invoke(player);
                continue;
            } catch (Exception ignored) {
            }
            Pot pot = player.getPot();
            if (pot != null) {
                try {
                    Method m = pot.getClass().getMethod("increaseDroplet");
                    m.invoke(pot);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private void addChipSafe(Player player, IngredientChip chip) {
        if (player != null && player.getBag() != null && chip != null) {
            player.getBag().addChip(chip);
        }
    }
}
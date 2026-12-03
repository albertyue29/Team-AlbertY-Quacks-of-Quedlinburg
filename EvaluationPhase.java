import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class EvaluationPhase {
    public static final Rectangle CONTINUE_EVAL_BOX = new Rectangle(740, 740, 440, 110);
    public static final Rectangle OPTION_LEFT_BOX = new Rectangle(420, 470, 480, 170);
    public static final Rectangle OPTION_RIGHT_BOX = new Rectangle(1020, 470, 480, 170);

    private static class PendingChoice {
        final int playerNum;
        final String actionType;
        final String prompt;
        final String leftLabel;
        final String rightLabel;

        PendingChoice(int playerNum, String actionType, String prompt, String leftLabel, String rightLabel) {
            this.playerNum = playerNum;
            this.actionType = actionType;
            this.prompt = prompt;
            this.leftLabel = leftLabel;
            this.rightLabel = rightLabel;
        }
    }

    private final List<String> summaryLines = new ArrayList<>();
    private final List<PendingChoice> pendingChoices = new ArrayList<>();
    private int currentChoiceIndex = 0;

    public void evaluateAll(Player[] players, Scoreboard scoreboard, int roundNum) {
        summaryLines.clear();
        pendingChoices.clear();
        currentChoiceIndex = 0;

        if (players == null) {
            return;
        }

        for (int i = 0; i < players.length; i++) {
            Player player = players[i];
            if (player == null) {
                continue;
            }
            int playerNum = i + 1;
            Pot pot = player.getPot();
            int purpleCountInPot = countPurpleChipsInPot(pot);

            if (purpleCountInPot > 0 && pot != null && !pot.potExploded()) {
                int tier = Math.min(3, purpleCountInPot);
                pendingChoices.add(new PendingChoice(
                        playerNum,
                        "PURPLE_EXCHANGE",
                        "Player " + playerNum + ": Exchange " + purpleCountInPot + " purple chip(s) in pot (Tier " + tier + ")?",
                        "Exchange Purple Chips",
                        "Keep Purple Chips"
                ));
                summaryLines.add("P" + playerNum + ": Purple choice ready (" + purpleCountInPot + " in pot)");
            }
        }
    }

    public boolean hasPendingChoices() {
        return currentChoiceIndex < pendingChoices.size();
    }

    public int getCurrentChoicePlayerNum() {
        if (!hasPendingChoices()) {
            return 1;
        }
        return pendingChoices.get(currentChoiceIndex).playerNum;
    }

    public String applyChoice(boolean choseLeft, Player[] players, Scoreboard scoreboard) {
        if (!hasPendingChoices()) {
            return "";
        }

        PendingChoice choice = pendingChoices.get(currentChoiceIndex);
        currentChoiceIndex++;

        if (players == null || choice.playerNum < 1 || choice.playerNum > players.length) {
            return "";
        }

        Player player = players[choice.playerNum - 1];
        if (player == null) {
            return "";
        }

        if ("PURPLE_EXCHANGE".equals(choice.actionType)) {
            if (choseLeft) {
                return exchangePurpleChipsForPlayer(player, scoreboard, choice.playerNum);
            } else {
                return "Player " + choice.playerNum + " kept their purple chips in pot.";
            }
        }

        return "";
    }

    private String exchangePurpleChipsForPlayer(Player player, Scoreboard scoreboard, int playerNum) {
        Bag bag = player.getBag();
        Pot pot = player.getPot();

        int removedCount = removeAllPurpleChipsFromPot(pot);
        if (removedCount <= 0) {
            return "Player " + playerNum + " had no purple chips in pot to exchange.";
        }

        int tier = Math.min(3, removedCount);
        String rewardSummary;

        if (tier == 1) {
            if (bag != null) {
                bag.addChip(new IngredientChip("black", 1));
            }
            addVictoryPoints(player, scoreboard, playerNum, 1);
            if (pot != null) {
                pot.addRubies(1);
            }
            rewardSummary = "+Black(1) to bag, +1 VP, +1 Ruby";
        } else if (tier == 2) {
            if (bag != null) {
                bag.addChip(new IngredientChip("green", 1));
                bag.addChip(new IngredientChip("blue", 2));
            }
            addVictoryPoints(player, scoreboard, playerNum, 3);
            if (pot != null) {
                pot.moveDropletForward(1);
            }
            rewardSummary = "+Green(1), +Blue(2) to bag, +3 VP, +1 Droplet";
        } else {
            if (bag != null) {
                bag.addChip(new IngredientChip("yellow", 1));
            }
            addVictoryPoints(player, scoreboard, playerNum, 6);
            if (pot != null) {
                pot.addRubies(1);
                pot.moveDropletForward(2);
            }
            rewardSummary = "+Yellow(1) to bag, +6 VP, +1 Ruby, +2 Droplets";
        }

        return "Player " + playerNum + " removed " + removedCount + " purple chip(s) from pot and gained " + rewardSummary + ".";
    }

    private int countPurpleChipsInPot(Pot pot) {
        if (pot == null || pot.getChipsInPot() == null) {
            return 0;
        }
        int count = 0;
        for (IngredientChip chip : pot.getChipsInPot()) {
            if (chip != null && isPurpleChip(chip)) {
                count++;
            }
        }
        return count;
    }

    private int removeAllPurpleChipsFromPot(Pot pot) {
        if (pot == null || pot.getChipsInPot() == null) {
            return 0;
        }
        int removed = 0;
        Iterator<IngredientChip> it = pot.getChipsInPot().iterator();
        while (it.hasNext()) {
            IngredientChip chip = it.next();
            if (chip != null && isPurpleChip(chip)) {
                it.remove();
                removed++;
            }
        }
        return removed;
    }

    private boolean isPurpleChip(IngredientChip chip) {
        if (chip.getColor() == null) {
            return false;
        }
        String c = chip.getColor().trim().toLowerCase();
        return "purple".equals(c) || "pink".equals(c);
    }

    private void addVictoryPoints(Player player, Scoreboard scoreboard, int playerNum, int points) {
        if (points <= 0) {
            return;
        }
        if (player != null) {
            player.addPoints(points);
        }
        if (scoreboard != null) {
            scoreboard.addPoints(playerNum, points);
        }
    }

    public List<String> getSummaryLines() {
        return summaryLines;
    }

    public void drawEvaluationOverview(Graphics g, int panelW, int panelH, int curW, int curH) {
        if (g == null) {
            return;
        }
        g.setColor(new Color(28, 24, 34));
        g.fillRect(0, 0, panelW, panelH);

        g.setColor(new Color(245, 200, 70));
        g.setFont(new Font("Serif", Font.BOLD, 52));
        g.drawString("Evaluation Phase", 730, 190);

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.PLAIN, 28));
        int y = 290;
        if (summaryLines.isEmpty()) {
            g.drawString("No evaluation effects triggered this round.", 640, y);
        } else {
            for (String line : summaryLines) {
                g.drawString(line, 420, y);
                y += 46;
            }
        }

        g.setColor(new Color(235, 185, 55));
        g.fillRoundRect(CONTINUE_EVAL_BOX.x, CONTINUE_EVAL_BOX.y,
                CONTINUE_EVAL_BOX.width, CONTINUE_EVAL_BOX.height, 24, 24);
        g.setColor(Color.BLACK);
        g.setFont(new Font("Serif", Font.BOLD, 32));
        g.drawString("CONTINUE", 875, 806);
    }

    public void drawChoiceScreen(Graphics g, int panelW, int panelH, int curW, int curH, String statusMessage) {
        if (g == null) {
            return;
        }
        g.setColor(new Color(28, 24, 34));
        g.fillRect(0, 0, panelW, panelH);

        PendingChoice choice = hasPendingChoices() ? pendingChoices.get(currentChoiceIndex) : null;
        String prompt = (choice != null) ? choice.prompt : "Choose an evaluation action:";
        String leftText = (choice != null) ? choice.leftLabel : "Exchange";
        String rightText = (choice != null) ? choice.rightLabel : "Skip";

        g.setColor(new Color(245, 200, 70));
        g.setFont(new Font("Serif", Font.BOLD, 42));
        g.drawString(prompt, 360, 290);

        g.setColor(new Color(80, 175, 110));
        g.fillRoundRect(OPTION_LEFT_BOX.x, OPTION_LEFT_BOX.y,
                OPTION_LEFT_BOX.width, OPTION_LEFT_BOX.height, 24, 24);

        g.setColor(new Color(140, 95, 75));
        g.fillRoundRect(OPTION_RIGHT_BOX.x, OPTION_RIGHT_BOX.y,
                OPTION_RIGHT_BOX.width, OPTION_RIGHT_BOX.height, 24, 24);

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 30));
        g.drawString(leftText, OPTION_LEFT_BOX.x + 70, OPTION_LEFT_BOX.y + 95);
        g.drawString(rightText, OPTION_RIGHT_BOX.x + 85, OPTION_RIGHT_BOX.y + 95);

        if (statusMessage != null && !statusMessage.isEmpty()) {
            g.setFont(new Font("SansSerif", Font.PLAIN, 24));
            g.drawString(statusMessage, 360, 760);
        }
    }
}
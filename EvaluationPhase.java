import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;

public class EvaluationPhase {
    public static final Rectangle OPTION_LEFT_BOX = new Rectangle(460, 480, 440, 140);
    public static final Rectangle OPTION_RIGHT_BOX = new Rectangle(1020, 480, 440, 140);
    public static final Rectangle CONTINUE_EVAL_BOX = new Rectangle(740, 740, 440, 110);

    public enum ChoiceKind {
        GREEN_OPTION,
        PINK_EXCHANGE
    }

    public static class EvaluationChoicePrompt {
        public final ChoiceKind kind;
        public final int playerNum;
        public final int chipCount;
        public final String title;
        public final String subtitle;
        public final String leftLabel;
        public final String rightLabel;
        public final Color leftAccent;
        public final Color rightAccent;
        public final String optAName;
        public final int optAValue;
        public final String optBName;
        public final int optBValue;

        public EvaluationChoicePrompt(ChoiceKind kind, int playerNum, int chipCount,
                                      String title, String subtitle,
                                      String leftLabel, String rightLabel,
                                      Color leftAccent, Color rightAccent,
                                      String optAName, int optAValue,
                                      String optBName, int optBValue) {
            this.kind = kind;
            this.playerNum = playerNum;
            this.chipCount = chipCount;
            this.title = title;
            this.subtitle = subtitle;
            this.leftLabel = leftLabel;
            this.rightLabel = rightLabel;
            this.leftAccent = leftAccent;
            this.rightAccent = rightAccent;
            this.optAName = optAName;
            this.optAValue = optAValue;
            this.optBName = optBName;
            this.optBValue = optBValue;
        }
    }

    private ArrayList<String> summaryLines;
    private ArrayList<EvaluationChoicePrompt> pendingChoices;
    private int currentChoiceIndex;

    public EvaluationPhase() {
        this.summaryLines = new ArrayList<>();
        this.pendingChoices = new ArrayList<>();
        this.currentChoiceIndex = 0;
    }

    public ArrayList<String> getSummaryLines() {
        return summaryLines;
    }

    public boolean hasPendingChoices() {
        return currentChoiceIndex < pendingChoices.size();
    }

    public EvaluationChoicePrompt getCurrentChoice() {
        if (!hasPendingChoices()) {
            return null;
        }
        return pendingChoices.get(currentChoiceIndex);
    }

    public int getCurrentChoicePlayerNum() {
        EvaluationChoicePrompt prompt = getCurrentChoice();
        return (prompt != null) ? prompt.playerNum : 1;
    }

    public void evaluateAll(Player[] players, Scoreboard scoreboard, int currentRound) {
        summaryLines.clear();
        pendingChoices.clear();
        currentChoiceIndex = 0;

        if (players == null || players.length == 0) {
            return;
        }

        evaluateBlack(players);
        prepareGreenEvaluations(players);
        preparePinkEvaluations(players);

        if (summaryLines.isEmpty() && pendingChoices.isEmpty()) {
            summaryLines.add("No Black, Green, or Purple evaluation effects triggered this round.");
        }
    }

    public void evaluateBlack(Player[] players) {
        int n = players.length;
        int[] blackCounts = new int[n];

        for (int i = 0; i < n; i++) {
            blackCounts[i] = countIngredientInPot(players[i], "black");
        }

        for (int i = 0; i < n; i++) {
            int leftIdx = (i - 1 + n) % n;
            int rightIdx = (i + 1) % n;

            boolean moreThanLeft = blackCounts[i] > blackCounts[leftIdx];
            boolean moreThanRight = blackCounts[i] > blackCounts[rightIdx];

            if (moreThanLeft && moreThanRight) {
                advanceDroplet(players[i], 1);
                addRuby(players[i], 1);
                summaryLines.add("Player " + (i + 1) + " (Black): beat both neighbors -> +1 droplet, +1 ruby");
            } else if (moreThanLeft || moreThanRight) {
                advanceDroplet(players[i], 1);
                summaryLines.add("Player " + (i + 1) + " (Black): beat one neighbor -> +1 droplet");
            }
        }
    }

    private void prepareGreenEvaluations(Player[] players) {
        for (int i = 0; i < players.length; i++) {
            Player player = players[i];
            if (player == null || player.getPot() == null) {
                continue;
            }
            ArrayList<IngredientChip> chips = player.getPot().getChipsInPot();
            if (chips == null || chips.isEmpty()) {
                continue;
            }

            int size = chips.size();
            for (int idx = Math.max(0, size - 2); idx < size; idx++) {
                IngredientChip chip = chips.get(idx);
                if (chip != null && "green".equalsIgnoreCase(getChipColor(chip))) {
                    int val = getChipValue(chip);
                    if (val == 1) {
                        addChipToPlayerBag(player, "orange", 1);
                        summaryLines.add("Player " + (i + 1) + " (Green 1): gained Orange (1)");
                    } else if (val == 2) {
                        pendingChoices.add(new EvaluationChoicePrompt(
                                ChoiceKind.GREEN_OPTION, i + 1, 2,
                                "Player " + (i + 1) + " — Green (2) Evaluation",
                                "Choose 1 ingredient chip to add to your bag:",
                                "Black (1)", "Red (1)",
                                colorForIngredient("black"), colorForIngredient("red"),
                                "black", 1, "red", 1));
                    } else if (val >= 4) {
                        pendingChoices.add(new EvaluationChoicePrompt(
                                ChoiceKind.GREEN_OPTION, i + 1, 4,
                                "Player " + (i + 1) + " — Green (4) Evaluation",
                                "Choose 1 ingredient chip to add to your bag:",
                                "Yellow (1)", "Purple (1)",
                                colorForIngredient("yellow"), colorForIngredient("purple"),
                                "yellow", 1, "purple", 1));
                    }
                }
            }
        }
    }

    private void preparePinkEvaluations(Player[] players) {
        for (int i = 0; i < players.length; i++) {
            int purpleCount = countIngredientInPot(players[i], "purple");
            if (purpleCount <= 0) {
                continue;
            }

            int tierCount = Math.min(3, purpleCount);
            String bonusDesc = describePinkBonus(tierCount);
            pendingChoices.add(new EvaluationChoicePrompt(
                    ChoiceKind.PINK_EXCHANGE, i + 1, tierCount,
                    "Player " + (i + 1) + " — Purple (" + tierCount + ") Bonus",
                    "Exchange purple chips for: " + bonusDesc + "?",
                    "Exchange Bonus", "Keep / Skip",
                    new Color(185, 75, 165), new Color(130, 120, 105),
                    "", 0, "", 0));
        }
    }

    private String describePinkBonus(int tierCount) {
        if (tierCount == 1) {
            return "Black (1) + 1 VP + 1 Ruby";
        }
        if (tierCount == 2) {
            return "Green (1) + Blue (2) + 3 VP + 1 Droplet";
        }
        return "Yellow (1) + 6 VP + 1 Ruby + 2 Droplets";
    }

    public String applyChoice(boolean chooseLeftOption, Player[] players, Scoreboard scoreboard) {
        EvaluationChoicePrompt prompt = getCurrentChoice();
        if (prompt == null) {
            return "";
        }

        Player player = players[prompt.playerNum - 1];
        String result;

        if (prompt.kind == ChoiceKind.GREEN_OPTION) {
            String chosenIngredient = chooseLeftOption ? prompt.optAName : prompt.optBName;
            int chosenValue = chooseLeftOption ? prompt.optAValue : prompt.optBValue;
            addChipToPlayerBag(player, chosenIngredient, chosenValue);
            result = "Player " + prompt.playerNum + " (Green " + prompt.chipCount
                    + ") chose " + capitalize(chosenIngredient) + " (" + chosenValue + ")";
        } else {
            if (chooseLeftOption) {
                applyPinkBonus(player, scoreboard, prompt.playerNum, prompt.chipCount);
                result = "Player " + prompt.playerNum + " exchanged " + prompt.chipCount
                        + " purple for " + describePinkBonus(prompt.chipCount);
            } else {
                result = "Player " + prompt.playerNum + " skipped purple exchange";
            }
        }

        summaryLines.add(result);
        currentChoiceIndex++;
        return result;
    }

    private void applyPinkBonus(Player player, Scoreboard scoreboard, int playerNum, int tierCount) {
        if (player == null) {
            return;
        }
        if (tierCount == 1) {
            addChipToPlayerBag(player, "black", 1);
            addPoints(player, scoreboard, playerNum, 1);
            addRuby(player, 1);
        } else if (tierCount == 2) {
            addChipToPlayerBag(player, "green", 1);
            addChipToPlayerBag(player, "blue", 2);
            addPoints(player, scoreboard, playerNum, 3);
            advanceDroplet(player, 1);
        } else {
            addChipToPlayerBag(player, "yellow", 1);
            addPoints(player, scoreboard, playerNum, 6);
            addRuby(player, 1);
            advanceDroplet(player, 2);
        }
    }

    public void drawEvaluationOverview(Graphics g, int panelW, int panelH, int curW, int curH) {
        if (g == null) {
            return;
        }
        double sx = curW / (double) panelW;
        double sy = curH / (double) panelH;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.scale(sx, sy);

        g2.setColor(new Color(30, 28, 36));
        g2.fillRect(0, 0, panelW, panelH);

        g2.setColor(new Color(235, 220, 175));
        g2.fillRoundRect(300, 160, 1320, 740, 40, 40);

        g2.setColor(new Color(215, 170, 55));
        g2.setStroke(new BasicStroke(6f));
        g2.drawRoundRect(300, 160, 1320, 740, 40, 40);

        g2.setColor(new Color(30, 22, 14));
        g2.setFont(new Font("Serif", Font.BOLD, 46));
        g2.drawString("Evaluation Phase (Black / Green / Pink)", 535, 240);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 26));
        int lineY = 320;
        for (int i = 0; i < summaryLines.size() && i < 8; i++) {
            g2.drawString("• " + summaryLines.get(i), 360, lineY);
            lineY += 46;
        }

        g2.setColor(new Color(235, 185, 55));
        g2.fillRoundRect(CONTINUE_EVAL_BOX.x, CONTINUE_EVAL_BOX.y,
                CONTINUE_EVAL_BOX.width, CONTINUE_EVAL_BOX.height, 32, 32);
        g2.setColor(new Color(40, 25, 10));
        g2.setFont(new Font("SansSerif", Font.BOLD, 30));
        g2.drawString("Continue", CONTINUE_EVAL_BOX.x + 148, CONTINUE_EVAL_BOX.y + 66);

        g2.dispose();
    }

    public void drawChoiceScreen(Graphics g, int panelW, int panelH, int curW, int curH, String statusMessage) {
        EvaluationChoicePrompt prompt = getCurrentChoice();
        if (g == null || prompt == null) {
            return;
        }

        double sx = curW / (double) panelW;
        double sy = curH / (double) panelH;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.scale(sx, sy);

        g2.setColor(prompt.kind == ChoiceKind.PINK_EXCHANGE
                ? new Color(42, 24, 38)
                : new Color(28, 36, 26));
        g2.fillRect(0, 0, panelW, panelH);

        g2.setColor(new Color(235, 220, 175));
        g2.fillRoundRect(340, 180, 1240, 620, 40, 40);

        g2.setColor(prompt.kind == ChoiceKind.PINK_EXCHANGE
                ? new Color(185, 75, 165)
                : new Color(45, 95, 45));
        g2.setStroke(new BasicStroke(6f));
        g2.drawRoundRect(340, 180, 1240, 620, 40, 40);

        g2.setColor(new Color(30, 22, 14));
        g2.setFont(new Font("Serif", Font.BOLD, 44));
        g2.drawString(prompt.title, 520, 270);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 28));
        g2.drawString(prompt.subtitle, 490, 345);

        drawChoiceButton(g2, OPTION_LEFT_BOX, prompt.leftLabel, prompt.leftAccent);
        drawChoiceButton(g2, OPTION_RIGHT_BOX, prompt.rightLabel, prompt.rightAccent);

        if (statusMessage != null && !statusMessage.isEmpty()) {
            g2.setColor(new Color(40, 28, 18));
            g2.setFont(new Font("SansSerif", Font.BOLD, 24));
            g2.drawString(statusMessage, 390, 735);
        }

        g2.dispose();
    }

    private void drawChoiceButton(Graphics2D g2, Rectangle box, String label, Color accent) {
        g2.setColor(new Color(245, 235, 205));
        g2.fillRoundRect(box.x, box.y, box.width, box.height, 30, 30);

        g2.setColor(accent);
        g2.setStroke(new BasicStroke(5f));
        g2.drawRoundRect(box.x, box.y, box.width, box.height, 30, 30);

        g2.fillOval(box.x + 24, box.y + 42, 56, 56);

        g2.setColor(new Color(30, 22, 14));
        g2.setFont(new Font("SansSerif", Font.BOLD, 28));
        g2.drawString(label, box.x + 96, box.y + 80);
    }

    private Color colorForIngredient(String name) {
        if ("black".equalsIgnoreCase(name)) {
            return new Color(55, 50, 52);
        }
        if ("red".equalsIgnoreCase(name)) {
            return new Color(185, 38, 38);
        }
        if ("yellow".equalsIgnoreCase(name)) {
            return new Color(225, 185, 30);
        }
        if ("purple".equalsIgnoreCase(name)) {
            return new Color(145, 55, 165);
        }
        return new Color(60, 140, 60);
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }

    private void addChipToPlayerBag(Player player, String color, int value) {
        if (player == null || player.getBag() == null) {
            return;
        }
        player.getBag().addChip(new IngredientChip(color, value));
    }

    private void addPoints(Player player, Scoreboard scoreboard, int playerNum, int points) {
        if (player != null) {
            player.addPoints(points);
        }
        if (scoreboard != null) {
            scoreboard.addPoints(playerNum, points);
        }
    }

    private int countIngredientInPot(Player player, String targetColor) {
        if (player == null || player.getPot() == null) {
            return 0;
        }
        ArrayList<IngredientChip> chips = player.getPot().getChipsInPot();
        if (chips == null) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < chips.size(); i++) {
            IngredientChip chip = chips.get(i);
            if (chip != null && targetColor.equalsIgnoreCase(getChipColor(chip))) {
                count++;
            }
        }
        return count;
    }

    private String getChipColor(IngredientChip chip) {
        String[] methods = {"getColor", "getIngredient", "getName", "getType"};
        for (String name : methods) {
            try {
                Method m = chip.getClass().getMethod(name);
                Object val = m.invoke(chip);
                if (val instanceof String) {
                    return (String) val;
                }
            } catch (Exception ignored) {
            }
        }
        String[] fields = {"color", "ingredient", "name", "type"};
        for (String fieldName : fields) {
            try {
                Field f = chip.getClass().getDeclaredField(fieldName);
                f.setAccessible(true);
                Object val = f.get(chip);
                if (val instanceof String) {
                    return (String) val;
                }
            } catch (Exception ignored) {
            }
        }
        return "";
    }

    private int getChipValue(IngredientChip chip) {
        String[] methods = {"getVal", "getValue"};
        for (String name : methods) {
            try {
                Method m = chip.getClass().getMethod(name);
                Object val = m.invoke(chip);
                if (val instanceof Integer) {
                    return (Integer) val;
                }
            } catch (Exception ignored) {
            }
        }
        String[] fields = {"val", "value"};
        for (String fieldName : fields) {
            try {
                Field f = chip.getClass().getDeclaredField(fieldName);
                f.setAccessible(true);
                Object val = f.get(chip);
                if (val instanceof Integer) {
                    return (Integer) val;
                }
            } catch (Exception ignored) {
            }
        }
        return 1;
    }

    private void addRuby(Player player, int amount) {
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
            Method m = pot.getClass().getMethod("addRuby", int.class);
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

    private void advanceDroplet(Player player, int steps) {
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
                    continue;
                } catch (Exception ignored) {
                }
                String[] fields = {"dropletLoc", "dropletPos", "dropletPosition", "droplet"};
                for (String fieldName : fields) {
                    try {
                        Field f = pot.getClass().getDeclaredField(fieldName);
                        f.setAccessible(true);
                        f.setInt(pot, f.getInt(pot) + 1);
                        break;
                    } catch (Exception ignored) {
                    }
                }
            }
        }
    }
}

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;

public class Card {
    public static class PreRoundChoice {
        public final int playerIndex;
        public final String cardKey;
        public final String prompt;
        public final String optionA;
        public final String optionB;
        public final String optionC;
        public final ArrayList<IngredientChip> drawnChips;

        public PreRoundChoice(
                int playerIndex,
                String cardKey,
                String prompt,
                String optionA,
                String optionB,
                String optionC,
                ArrayList<IngredientChip> drawnChips) {
            this.playerIndex = playerIndex;
            this.cardKey = cardKey;
            this.prompt = prompt;
            this.optionA = optionA;
            this.optionB = optionB;
            this.optionC = optionC;
            this.drawnChips = (drawnChips != null) ? drawnChips : new ArrayList<IngredientChip>();
        }
    }

    public static class DieRollEntry {
        public final int playerIndex;
        public final int dieFace;
        public final String iconKey;
        public final String summary;

        public DieRollEntry(int playerIndex, int dieFace, String iconKey, String summary) {
            this.playerIndex = playerIndex;
            this.dieFace = dieFace;
            this.iconKey = iconKey;
            this.summary = summary;
        }
    }

    private String cardName;
    private String description;
    private String color;
    private BufferedImage image;

    private final ArrayList<String> lastStartActionLog = new ArrayList<String>();
    private final ArrayList<DieRollEntry> lastDieRolls = new ArrayList<DieRollEntry>();
    private final ArrayList<PreRoundChoice> pendingPreRoundChoices = new ArrayList<PreRoundChoice>();
    private int currentChoiceIdx = 0;

    private final ArrayList<PreRoundChoice> pendingEndRoundChoices = new ArrayList<PreRoundChoice>();
    private int currentEndChoiceIdx = 0;

    private final Random rng = new Random();

    public Card(String name, String color, String description) {
        this.cardName = name;
        this.color = color;
        this.description = (description == null || description.isEmpty())
                ? lookupDefaultDescription(name) : description;
        this.image = loadCardImage(name);
    }

    public Card(String name, String color) {
        this(name, color, "");
    }

    private static String lookupDefaultDescription(String name) {
        if (name == null) return "";
        String k = name.trim().toLowerCase();
        if (k.equals("a good start")) return "Use rat stone normally OR pass 1-3 rat tails for 1-3 rubies.";
        if (k.equals("opportunist moment")) return "Draw 4 chips; upgrade 1 to next value (or take green 1-chip).";
        if (k.equals("rat infestation")) return "Count rat tails between you and the player directly ahead.";
        if (k.equals("choose wisely")) return "Move droplet 2 spaces forward OR take 1 purple 1-chip.";
        if (k.equals("you only get to choose one")) return "Take 1 black 1-chip, any 2-chip, or 3 rubies.";
        if (k.equals("roll the die")) return "Everyone rolls the bonus die once and gets the bonus.";
        if (k.equals("beginner's bonus")) return "Fewest victory points receive 1 green 1-chip.";
        if (k.equals("rats are your friends")) return "Double the number of rat tails you receive this round.";
        if (k.equals("wheel and deal")) return "Trade 1 ruby for any 1-chip (not purple or black).";
        if (k.equals("less is more")) return "Draw 5 chips: lowest sum gets blue 2-chip; others get 1 ruby.";
        if (k.equals("just in time")) return "If your pot explodes, get BOTH victory points AND buying.";
        if (k.equals("the pot is filling up")) return "Move your droplet 1 space forward.";
        if (k.equals("charity")) return "Player(s) with the fewest rubies receive 1 ruby.";
        if (k.equals("the pot is full")) return "Pot only explodes if white chips total MORE than 9.";
        if (k.equals("well stirred")) return "You may put the first white chip drawn back into your bag.";
        if (k.equals("living in luxury")) return "Every player receives 2 rubies.";
        if (k.equals("a second chance")) return "After 5 chips land in your pot, you may restart round once.";
        if (k.equals("strong ingredient")) return "Stopped without exploding: draw up to 5 chips and place 1.";
        if (k.equals("seasoned perfectly")) return "White chips total exactly 7 at round end: move droplet +1.";
        if (k.equals("schadenfreude")) return "When another pot explodes, gain 2 coins in buying phase.";
        if (k.equals("it's shining extra bright")) return "Reach a scoring field with a ruby this round: get +1 ruby.";
        if (k.equals("lucky devil")) return "Reach space 20+ without exploding: +2 VP or +1 black 1-chip.";
        if (k.equals("pumpkin patch party")) return "Every orange chip moves 1 additional space forward.";
        if (k.equals("magic potion")) return "At the end of this round, every player refills their flask.";
        return "";
    }

    private BufferedImage loadCardImage(String name) {
        if (name == null || name.isEmpty()) return null;
        String[] paths = { "/images/" + name + ".png", "/images/" + name };
        for (String path : paths) {
            try (InputStream is = Card.class.getResourceAsStream(path)) {
                if (is != null) return ImageIO.read(is);
            } catch (Exception ignored) { }
            File f = new File("src" + path);
            if (f.exists()) {
                try { return ImageIO.read(f); } catch (Exception ignored) { }
            }
        }
        return null;
    }

    public String getName() { return cardName; }
    public String getColor() { return color; }
    public String getDescription() { return description; }

    public ArrayList<String> getLastStartActionLog() {
        return lastStartActionLog;
    }

    public ArrayList<DieRollEntry> getLastDieRolls() {
        return lastDieRolls;
    }

    public boolean hasPreRoundActionSummary() {
        return !lastStartActionLog.isEmpty() || !lastDieRolls.isEmpty();
    }

    public boolean hasPendingPreRoundChoices() {
        return currentChoiceIdx < pendingPreRoundChoices.size();
    }

    public PreRoundChoice getCurrentPreRoundChoice() {
        if (!hasPendingPreRoundChoices()) return null;
        return pendingPreRoundChoices.get(currentChoiceIdx);
    }

    public boolean hasPendingEndRoundChoices() {
        return currentEndChoiceIdx < pendingEndRoundChoices.size();
    }

    public PreRoundChoice getCurrentEndRoundChoice() {
        if (!hasPendingEndRoundChoices()) return null;
        return pendingEndRoundChoices.get(currentEndChoiceIdx);
    }

    public String applyEndRoundChoice(int choiceSlot, Player[] players, Scoreboard scoreboard) {
        PreRoundChoice choice = getCurrentEndRoundChoice();
        if (choice == null) return "";
        currentEndChoiceIdx++;

        if (players == null || choice.playerIndex < 0 || choice.playerIndex >= players.length) {
            return "";
        }
        Player p = players[choice.playerIndex];
        if (p == null) return "";

        if ("lucky devil".equals(choice.cardKey)) {
            if (choiceSlot == 1) {
                p.addPoints(2);
                if (scoreboard != null) {
                    scoreboard.addPoints(choice.playerIndex + 1, 2);
                }
                return "P" + (choice.playerIndex + 1) + " (Lucky Devil): Chose +2 VP.";
            } else if (p.getBag() != null) {
                p.getBag().addChip(new IngredientChip("black", 1));
                return "P" + (choice.playerIndex + 1) + " (Lucky Devil): Chose +1 Black (1) chip.";
            }
        }
        return "";
    }

    public String applyPreRoundChoice(int choiceSlot, Player[] players, Scoreboard scoreboard) {
        PreRoundChoice choice = getCurrentPreRoundChoice();
        if (choice == null) return "";
        currentChoiceIdx++;

        if (players == null || choice.playerIndex < 0 || choice.playerIndex >= players.length) {
            return "";
        }
        Player p = players[choice.playerIndex];
        if (p == null) return "";

        Pot pot = p.getPot();
        Bag bag = p.getBag();
        String key = choice.cardKey;
        String resultLine = "";

        if ("choose wisely".equals(key)) {
            if (choiceSlot == 1 && pot != null && pot.canAdvanceDroplet()) {
                pot.moveDropletForward(2);
                resultLine = "P" + (choice.playerIndex + 1) + ": Moved droplet +2 spaces.";
            } else if (bag != null) {
                bag.addChip(new IngredientChip("purple", 1));
                resultLine = "P" + (choice.playerIndex + 1) + ": Took Purple (1) chip.";
            }
        } else if ("you only get to choose one".equals(key)) {
            if (choiceSlot == 1 && bag != null) {
                bag.addChip(new IngredientChip("black", 1));
                resultLine = "P" + (choice.playerIndex + 1) + ": Chose Black (1) chip.";
            } else if (choiceSlot == 2 && bag != null) {
                bag.addChip(new IngredientChip("blue", 2));
                resultLine = "P" + (choice.playerIndex + 1) + ": Chose Blue (2) chip.";
            } else if (pot != null) {
                pot.addRubies(3);
                resultLine = "P" + (choice.playerIndex + 1) + ": Chose +3 Rubies.";
            }
        } else if ("a good start".equals(key)) {
            int maxTrade = Math.min(3, pot != null ? pot.getRatStoneLoc() : 0);
            int tradeCount = (choiceSlot == 1) ? maxTrade : 0;
            if (tradeCount > 0 && pot != null) {
                pot.setRatStoneLoc(pot.getRatStoneLoc() - tradeCount);
                pot.addRubies(tradeCount);
                resultLine = "P" + (choice.playerIndex + 1) + ": Traded " + tradeCount + " rat tail(s) for " + tradeCount + " ruby(ies).";
            } else {
                resultLine = "P" + (choice.playerIndex + 1) + ": Kept rat stone (" + (pot != null ? pot.getRatStoneLoc() : 0) + ").";
            }
        } else if ("opportunist moment".equals(key)) {
            ArrayList<IngredientChip> drawn = choice.drawnChips;
            IngredientChip upgraded = null;
            if (choiceSlot == 1 && bag != null) {
                for (IngredientChip ch : drawn) {
                    if (ch != null && !"white".equalsIgnoreCase(ch.getColor()) && ch.getVal() < 4) {
                        int nextVal = (ch.getVal() == 1) ? 2 : 4;
                        upgraded = new IngredientChip(ch.getColor(), nextVal);
                        drawn.remove(ch);
                        bag.addChip(upgraded);
                        break;
                    }
                }
            }
            if (upgraded != null) {
                resultLine = "P" + (choice.playerIndex + 1) + ": Upgraded chip to " + upgraded.getName() + ".";
            } else if (bag != null) {
                bag.addChip(new IngredientChip("green", 1));
                resultLine = "P" + (choice.playerIndex + 1) + ": Took Green (1) chip.";
            }
            if (bag != null) {
                bag.returnChips(drawn);
            }
        }

        if (!resultLine.isEmpty()) {
            lastStartActionLog.add(resultLine);
        }
        return resultLine;
    }

    private DieRollEntry rollBonusDieForPlayer(int playerIndex, Player p, Scoreboard scoreboard) {
        int roll = rng.nextInt(6) + 1;
        Pot pot = p.getPot();
        Bag bag = p.getBag();
        String outcome;
        String iconKey;

        if (roll == 1) {
            p.addPoints(1);
            if (scoreboard != null) {
                scoreboard.addPoints(playerIndex + 1, 1);
            }
            outcome = "+1 Victory Point";
            iconKey = "dice_1";
        } else if (roll == 2) {
            p.addPoints(2);
            if (scoreboard != null) {
                scoreboard.addPoints(playerIndex + 1, 2);
            }
            outcome = "+2 Victory Points";
            iconKey = "dice_2";
        } else if (roll == 3) {
            if (pot != null) {
                pot.moveDropletForward(1);
            }
            outcome = "Droplet +1 space";
            iconKey = "dice_droplet";
        } else if (roll == 4) {
            if (bag != null) {
                bag.addChip(new IngredientChip("orange", 1));
            }
            outcome = "+1 Pumpkin (Orange 1) chip";
            iconKey = "dice_pumpkin";
        } else if (roll == 5) {
            if (pot != null) {
                pot.addRubies(1);
            }
            outcome = "+1 Ruby";
            iconKey = "dice_ruby";
        } else {
            p.addPoints(1);
            if (scoreboard != null) {
                scoreboard.addPoints(playerIndex + 1, 1);
            }
            outcome = "+1 Victory Point";
            iconKey = "dice_1";
        }

        String summary = "P" + (playerIndex + 1) + ": Rolled " + roll + " -> " + outcome + ".";
        return new DieRollEntry(playerIndex, roll, iconKey, summary);
    }

    public void cardAction(Player player) {
        if (player == null || cardName == null) return;
        String k = cardName.trim().toLowerCase();
        Pot pot = player.getPot();
        Bag bag = player.getBag();

        if (k.equals("the pot is filling up") && pot != null) {
            pot.moveDropletForward(1);
        } else if (k.equals("living in luxury") && pot != null) {
            pot.addRubies(2);
        } else if (k.equals("rats are your friends") && pot != null) {
            pot.setRatStoneLoc(pot.getRatStoneLoc() * 2);
        } else if (k.equals("choose wisely") && pot != null) {
            if (pot.canAdvanceDroplet()) {
                pot.moveDropletForward(2);
            } else if (bag != null) {
                bag.addChip(new IngredientChip("purple", 1));
            }
        } else if (k.equals("you only get to choose one")) {
            if (pot != null) {
                pot.addRubies(3);
            }
        } else if (k.equals("magic potion") && pot != null) {
            pot.setFlaskFull(true);
        } else if (k.equals("seasoned perfectly") && pot != null && !pot.potExploded() && pot.getWhiteChipTotal() == 7) {
            pot.moveDropletForward(1);
        }
    }

    public void applyGroupCardAction(Player[] players, Scoreboard scoreboard) {
        if (players == null || cardName == null) return;
        String k = cardName.trim().toLowerCase();

        if (k.equals("beginner's bonus")) {
            int min = Integer.MAX_VALUE;
            for (Player p : players) {
                if (p != null && p.getPlayerScore() < min) min = p.getPlayerScore();
            }
            for (int i = 0; i < players.length; i++) {
                Player p = players[i];
                if (p != null && p.getPlayerScore() == min && p.getBag() != null) {
                    p.getBag().addChip(new IngredientChip("green", 1));
                    lastStartActionLog.add("P" + (i + 1) + ": Lowest VP -> +Green (1) chip.");
                }
            }
        } else if (k.equals("charity")) {
            int min = Integer.MAX_VALUE;
            for (Player p : players) {
                if (p != null && p.getPot() != null && p.getPot().getRubyCount() < min) {
                    min = p.getPot().getRubyCount();
                }
            }
            for (int i = 0; i < players.length; i++) {
                Player p = players[i];
                if (p != null && p.getPot() != null && p.getPot().getRubyCount() == min) {
                    p.getPot().addRubies(1);
                    lastStartActionLog.add("P" + (i + 1) + ": Fewest rubies -> +1 Ruby.");
                }
            }
        } else if (k.equals("less is more")) {
            int[] sums = new int[players.length];
            int min = Integer.MAX_VALUE;
            for (int i = 0; i < players.length; i++) {
                if (players[i] == null || players[i].getBag() == null) continue;
                ArrayList<IngredientChip> drawn = new ArrayList<IngredientChip>();
                for (int c = 0; c < 5; c++) {
                    IngredientChip ch = players[i].getBag().getRandomChip();
                    if (ch != null) {
                        drawn.add(ch);
                        sums[i] += ch.getVal();
                    }
                }
                players[i].getBag().returnChips(drawn);
                if (sums[i] < min) min = sums[i];
            }
            for (int i = 0; i < players.length; i++) {
                if (players[i] == null) continue;
                if (sums[i] == min && players[i].getBag() != null) {
                    players[i].getBag().addChip(new IngredientChip("blue", 2));
                    lastStartActionLog.add("P" + (i + 1) + ": Lowest draw sum (" + sums[i] + ") -> +Blue (2).");
                } else if (players[i].getPot() != null) {
                    players[i].getPot().addRubies(1);
                    lastStartActionLog.add("P" + (i + 1) + ": Draw sum (" + sums[i] + ") -> +1 Ruby.");
                }
            }
        } else {
            for (int i = 0; i < players.length; i++) {
                Player p = players[i];
                if (p == null) continue;
                int beforeScore = p.getPlayerScore();
                cardAction(p);
                int gained = p.getPlayerScore() - beforeScore;
                if (gained > 0 && scoreboard != null) {
                    scoreboard.addPoints(i + 1, gained);
                }
                if (k.equals("the pot is filling up")) {
                    lastStartActionLog.add("P" + (i + 1) + ": Droplet +1 -> loc " + p.getPot().getDropletLoc() + ".");
                } else if (k.equals("living in luxury")) {
                    lastStartActionLog.add("P" + (i + 1) + ": +2 Rubies (total " + p.getPot().getRubyCount() + ").");
                } else if (k.equals("rats are your friends")) {
                    lastStartActionLog.add("P" + (i + 1) + ": Rat stone doubled -> " + p.getPot().getRatStoneLoc() + ".");
                }
            }
        }
    }

    public void drawCard(Graphics g, boolean viewing) {
        if (g == null) return;

        int x;
        int y;
        int w;
        int h;

        if (viewing) {
            w = 440;
            h = 640;
            x = (1920 - w) / 2;
            y = (1080 - h) / 2;
        } else {
            w = 210;
            h = 310;
            x = 1560;
            y = 900 - h;
        }
        if (image != null) {
            g.drawImage(image, x, y, w, h, null);
        } else {
            g.setColor("Purple".equalsIgnoreCase(color) ? new Color(75, 35, 105) : new Color(30, 65, 125));
            g.fillRoundRect(x, y, w, h, 24, 24);
            g.setColor(new Color(225, 190, 90));
            g.drawRoundRect(x, y, w, h, 24, 24);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, viewing ? 26 : 16));
            drawWrappedText(g, cardName != null ? cardName : "Fortune Card", x + 20, y + (viewing ? 60 : 35), w - 40, viewing ? 32 : 20);
            g.setColor(new Color(240, 230, 200));
            g.setFont(new Font("SansSerif", Font.PLAIN, viewing ? 20 : 12));
            drawWrappedText(g, description, x + 20, y + (viewing ? 150 : 95), w - 40, viewing ? 28 : 16);
        }
        if (viewing) {
            g.setColor(new Color(255, 240, 175));
            g.setFont(new Font("SansSerif", Font.BOLD, 24));
            g.drawString("click to continue", x + (w / 2) - 95, y + h + 36);
        }
    }

    private void drawWrappedText(Graphics g, String text, int x, int y, int maxWidth, int lineHeight) {
        if (text == null || text.isEmpty()) return;
        FontMetrics fm = g.getFontMetrics();
        List<String> lines = new ArrayList<String>();
        StringBuilder cur = new StringBuilder();
        for (String word : text.split(" ")) {
            String test = cur.length() == 0 ? word : cur + " " + word;
            if (fm.stringWidth(test) <= maxWidth) cur = new StringBuilder(test);
            else { lines.add(cur.toString()); cur = new StringBuilder(word); }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        for (String line : lines) { g.drawString(line, x, y); y += lineHeight; }
    }

    public void applyStartOfRound(Player[] players, Scoreboard scoreboard) {
        lastStartActionLog.clear();
        lastDieRolls.clear();
        pendingPreRoundChoices.clear();
        currentChoiceIdx = 0;

        if (players == null || cardName == null) return;
        String k = cardName.trim().toLowerCase();

        int limit = k.equals("the pot is full") ? 9 : Pot.EXPLOSION_LIMIT;
        int orangeBonus = k.equals("pumpkin patch party") ? 1 : 0;
        for (Player p : players) {
            if (p != null && p.getPot() != null) {
                p.getPot().setRoundModifiers(limit, orangeBonus);
            }
        }
        if (k.equals("the pot is full")) {
            lastStartActionLog.add("Explosion limit set to 9 white chip points for all players.");
        } else if (k.equals("pumpkin patch party")) {
            lastStartActionLog.add("All orange chips gain +1 movement step this round.");
        }

        if (k.equals("roll the die")) {
            for (int i = 0; i < players.length; i++) {
                if (players[i] == null) continue;
                DieRollEntry entry = rollBonusDieForPlayer(i, players[i], scoreboard);
                lastDieRolls.add(entry);
                lastStartActionLog.add(entry.summary);
            }
            return;
        }

        if (k.equals("rat infestation")) {
            for (int i = 0; i < players.length; i++) {
                if (players[i] == null || players[i].getPot() == null || scoreboard == null) continue;
                int myScore = scoreboard.getScore(i + 1);
                int nextAheadScore = Integer.MAX_VALUE;
                for (int j = 0; j < players.length; j++) {
                    int s = scoreboard.getScore(j + 1);
                    if (s > myScore && s < nextAheadScore) nextAheadScore = s;
                }
                int tails = (nextAheadScore == Integer.MAX_VALUE) ? 0
                        : scoreboard.numRattailSpots(nextAheadScore, i + 1);
                players[i].getPot().setRatStoneLoc(tails);
                lastStartActionLog.add("P" + (i + 1) + ": Rat stone set to " + tails + " tail(s).");
            }
            return;
        }

        if (k.equals("a good start")) {
            for (int i = 0; i < players.length; i++) {
                if (players[i] == null || players[i].getPot() == null) continue;
                int tails = players[i].getPot().getRatStoneLoc();
                if (tails > 0) {
                    int maxTrade = Math.min(3, tails);
                    pendingPreRoundChoices.add(new PreRoundChoice(
                            i,
                            "a good start",
                            "P" + (i + 1) + ": Pass up to " + maxTrade + " rat tail(s) for " + maxTrade + " ruby(ies)?",
                            "Trade " + maxTrade + " Tail(s) -> +" + maxTrade + " Ruby",
                            "Keep Rat Stone",
                            null,
                            null
                    ));
                } else {
                    lastStartActionLog.add("P" + (i + 1) + ": 0 rat tails to trade.");
                }
            }
            return;
        }

        if (k.equals("opportunist moment")) {
            for (int i = 0; i < players.length; i++) {
                if (players[i] == null || players[i].getBag() == null) continue;
                ArrayList<IngredientChip> drawn = new ArrayList<IngredientChip>();
                boolean hasUpgradeable = false;
                for (int c = 0; c < 4; c++) {
                    IngredientChip ch = players[i].getBag().getRandomChip();
                    if (ch != null) {
                        drawn.add(ch);
                        if (!"white".equalsIgnoreCase(ch.getColor()) && ch.getVal() < 4) {
                            hasUpgradeable = true;
                        }
                    }
                }
                if (hasUpgradeable) {
                    pendingPreRoundChoices.add(new PreRoundChoice(
                            i,
                            "opportunist moment",
                            "P" + (i + 1) + ": Upgrade a drawn chip (1->2, 2->4) or take Green (1)?",
                            "Upgrade Drawn Chip",
                            "Take Green (1) Chip",
                            null,
                            drawn
                    ));
                } else {
                    players[i].getBag().addChip(new IngredientChip("green", 1));
                    players[i].getBag().returnChips(drawn);
                    lastStartActionLog.add("P" + (i + 1) + ": No upgradeable chip -> +Green (1) chip.");
                }
            }
            return;
        }

        if (k.equals("wheel and deal")) {
            for (int i = 0; i < players.length; i++) {
                if (players[i] == null || players[i].getPot() == null || players[i].getBag() == null) continue;
                if (players[i].getPot().getRubyCount() >= 1) {
                    players[i].getPot().removeRubies(1);
                    players[i].getBag().addChip(new IngredientChip("blue", 1));
                    lastStartActionLog.add("P" + (i + 1) + ": Traded 1 ruby -> +Blue (1) chip.");
                } else {
                    lastStartActionLog.add("P" + (i + 1) + ": No ruby to trade.");
                }
            }
            return;
        }

        if (k.equals("choose wisely")) {
            for (int i = 0; i < players.length; i++) {
                if (players[i] == null) continue;
                pendingPreRoundChoices.add(new PreRoundChoice(
                        i,
                        "choose wisely",
                        "P" + (i + 1) + ": Move droplet 2 spaces forward OR take Purple (1)?",
                        "Move Droplet +2",
                        "Take Purple (1) Chip",
                        null,
                        null
                ));
            }
            return;
        }

        if (k.equals("you only get to choose one")) {
            for (int i = 0; i < players.length; i++) {
                if (players[i] == null) continue;
                pendingPreRoundChoices.add(new PreRoundChoice(
                        i,
                        "you only get to choose one",
                        "P" + (i + 1) + ": Choose Black (1), Blue (2), or +3 Rubies?",
                        "Black (1) Chip",
                        "Blue (2) Chip",
                        "+3 Rubies",
                        null
                ));
            }
            return;
        }

        if (!k.equals("seasoned perfectly") && !k.equals("magic potion")) {
            applyGroupCardAction(players, scoreboard);
        }
    }

    public void applyEndOfRound(Player[] players, Scoreboard scoreboard) {
        pendingEndRoundChoices.clear();
        currentEndChoiceIdx = 0;

        if (players == null || cardName == null) return;
        String k = cardName.trim().toLowerCase();

        for (int i = 0; i < players.length; i++) {
            Player p = players[i];
            if (p == null) continue;
            Pot pot = p.getPot();
            Bag bag = p.getBag();
            if (pot == null) continue;

            if (k.equals("seasoned perfectly") && !pot.potExploded() && pot.getWhiteChipTotal() == 7) {
                pot.moveDropletForward(1);
            } else if (k.equals("magic potion")) {
                pot.setFlaskFull(true);
            } else if (k.equals("lucky devil") && !pot.potExploded() && pot.getFinalChipLocationIndex() >= 20) {
                pendingEndRoundChoices.add(new PreRoundChoice(
                        i,
                        "lucky devil",
                        "P" + (i + 1) + ": Reached space 20+ without exploding! Choose reward:",
                        "+2 Victory Points",
                        "+1 Black (1) Chip",
                        null,
                        null
                ));
            } else if (k.equals("strong ingredient") && !pot.potExploded() && bag != null) {
                ArrayList<IngredientChip> drawn = new ArrayList<IngredientChip>();
                IngredientChip bestSafe = null;
                for (int c = 0; c < 5; c++) {
                    IngredientChip ch = bag.getRandomChip();
                    if (ch != null) {
                        drawn.add(ch);
                        boolean safeWhite = !"white".equalsIgnoreCase(ch.getColor())
                                || (pot.getWhiteChipTotal() + ch.getVal() <= pot.getExplosionLimit());
                        if (safeWhite && (bestSafe == null || ch.getVal() > bestSafe.getVal())) {
                            bestSafe = ch;
                        }
                    }
                }
                if (bestSafe != null) {
                    drawn.remove(bestSafe);
                    pot.placeChipWithBookEffects(bestSafe);
                }
                bag.returnChips(drawn);
            } else if (k.equals("schadenfreude")) {
                int otherExploded = 0;
                for (int j = 0; j < players.length; j++) {
                    if (i != j && players[j] != null && players[j].getPot() != null && players[j].getPot().potExploded()) {
                        otherExploded++;
                    }
                }
                pot.setCoinsCount(pot.getCoinsCount() + otherExploded * 2);
            }
        }
    }
}
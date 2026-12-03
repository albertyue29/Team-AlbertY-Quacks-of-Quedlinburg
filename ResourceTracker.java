import java.awt.Point;
import java.util.ArrayList;

public class ResourceTracker {

    private final int numPlayers;

    public ResourceTracker(int numPlayers) {
        this.numPlayers = Math.max(1, numPlayers);
    }

    private int indexForPlayer(int playerNum) {
        return Math.max(0, Math.min(numPlayers - 1, playerNum - 1));
    }

    public void initPlayers(Player[] players) {
        for (int i = 0; i < numPlayers; i++) {
            Player p = players != null && i < players.length ? players[i] : null;
            if (p != null && p.getPot() != null) {
                p.getPot().setRubyCount(1);
                p.getPot().setDropletLoc(0);
                p.getPot().setCoinsCount(0);
            }
        }
    }


    public void syncFromGame(Player[] players) {

    }

    public void prepareForNextRound(Player[] players) {
        if (players == null) return;

        for (int i = 0; i < Math.min(numPlayers, players.length); i++) {
            Player p = players[i];
            if (p == null || p.getPot() == null) continue;

            Pot pot = p.getPot();
            if (p.getBag() != null) {
                p.getBag().returnChips(pot.getChipsInPot());
            }

            int rubies = pot.getRubyCount();
            int droplet = pot.getDropletLoc();
            boolean flask = pot.isFlaskFull();
            int ratTails = pot.getRatStoneLoc();

            pot.resetRoundPot();

            pot.setRubyCount(rubies);
            pot.setDropletLoc(droplet);
            pot.setFlaskFull(flask);
            pot.setRatStoneLoc(ratTails);
            pot.setCoinsCount(0);
        }
    }

    private Pot potFor(Player[] players, int playerNum) {
        int idx = playerNum - 1;
        return players != null && idx >= 0 && idx < players.length
                && players[idx] != null
                ? players[idx].getPot()
                : null;
    }

    public int getRubies(Player[] players, int playerNum) {
        Pot p = potFor(players, playerNum);
        return p == null ? 0 : p.getRubyCount();
    }

    public void setRubies(Player[] players, int playerNum, int amount) {
        Pot p = potFor(players, playerNum);
        if (p != null) p.setRubyCount(amount);
    }

    public void addRubies(Player[] players, int playerNum, int amount) {
        Pot p = potFor(players, playerNum);
        if (p != null) p.addRubies(amount);
    }

    public void spendRubies(Player[] players, int playerNum, int amount) {
        Pot p = potFor(players, playerNum);
        if (p != null && amount > 0 && p.getRubyCount() >= amount) {
            p.removeRubies(amount);
        }
    }

    public int getDroplets(Player[] players, int playerNum) {
        Pot p = potFor(players, playerNum);
        return p == null ? 0 : p.getDropletLoc();
    }

    public void advanceDropletWithoutCost(Player[] players, int playerNum) {
        Pot p = potFor(players, playerNum);
        if (p != null) p.moveDropletForward();
    }

    public void setDropletLocDirect(Player player, int val) {
        if (player == null || player.getPot() == null) return;
        player.getPot().setDropletLoc(Math.max(0, val));
    }

    public int getFinalChipPotPosition(Pot pot) {
        if (pot == null) return 0;

        ArrayList<IngredientChip> chips = pot.getChipsInPot();
        if (chips == null || chips.isEmpty()) return 0;

        return pot.getFinalChipLocationIndex();
    }

    public int calculateRoundRubiesFromFinalPosition(Pot pot, int finalPos) {
        if (pot == null || finalPos <= 0) {
            return 0;
        }

       
        return pot.hasRubyAt(finalPos) ? 1 : 0;
    }

    public void refillFlask(Player player) {
        if (player != null && player.getPot() != null) {
            player.getPot().setFlaskFull(true);
        }
    }

    public int getCherryBombTotal(Pot pot) {
        return pot != null ? pot.getWhiteChipTotal() : 0;
    }

    public int getPlayerPointsDisplay(
            Player player, Scoreboard scoreboard, int playerNum) {
        int pScore = player != null ? player.getPlayerScore() : 0;
        int sbScore = scoreboard != null ? scoreboard.getScore(playerNum) : 0;
        return Math.max(pScore, sbScore);
    }

    public Point getChipSpotInPot(
            Pot pot, int[] slotBounds, int spaceIndex) {
        int idx = Math.max(0, spaceIndex);

        if (pot != null && pot.getLocationAt(idx) != null) {
            int x = slotBounds[0] + slotBounds[2] / 2;
            int y = slotBounds[1] + slotBounds[3] / 2;
            return new Point(x, y);
        }

        int centerX = slotBounds[0] + slotBounds[2] / 2 + 12;
        int centerY = slotBounds[1] + slotBounds[3] / 2 - 12;
        double angle = 0.35 + idx * 0.62;
        double radius = 26.0 + idx * 7.5;

        int x = (int) Math.round(centerX + Math.cos(angle) * radius);
        int y = (int) Math.round(
                centerY + Math.sin(angle) * radius * 0.85);

        return new Point(x, y);
    }

    private Pot getPot(Player[] players, int playerNum) {
        int idx = playerNum - 1;

        if (players == null || idx < 0 || idx >= players.length
                || players[idx] == null) {
            return null;
        }

        return players[idx].getPot();
    }
}
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.util.ArrayList;

public class RedChipManager {
    public static final int MAX_RED_CHIPS = 9;
    public static final int COLS = 3;
    public static final int ROWS = 3;
    public static final int SLOT_SIZE = 68;
    public static final int GAP = 10;
    public static final int START_X = 1555;
    public static final int START_Y = 595;

    private final int numPlayers;
    private final ArrayList<ArrayList<IngredientChip>> savedRedChips;

    public RedChipManager(int numPlayers) {
        this.numPlayers = Math.max(1, numPlayers);
        this.savedRedChips = new ArrayList<>();
        for (int i = 0; i < this.numPlayers; i++) {
            this.savedRedChips.add(new ArrayList<>());
        }
    }

    public static boolean isRedChip(IngredientChip chip) {
        if (chip == null || chip.getColor() == null) {
            return false;
        }
        return "red".equalsIgnoreCase(chip.getColor().trim());
    }

    public ArrayList<IngredientChip> getChipsForPlayer(int playerNum) {
        int idx = playerNum - 1;
        if (idx < 0 || idx >= savedRedChips.size()) {
            return new ArrayList<>();
        }
        return savedRedChips.get(idx);
    }

    public boolean canAddRedChip(int playerNum) {
        return getChipsForPlayer(playerNum).size() < MAX_RED_CHIPS;
    }

    public boolean storeRedChip(int playerNum, IngredientChip chip) {
        if (!isRedChip(chip) || !canAddRedChip(playerNum)) {
            return false;
        }
        getChipsForPlayer(playerNum).add(chip);
        return true;
    }

    public IngredientChip removeRedChipAt(int playerNum, int slotIndex) {
        ArrayList<IngredientChip> list = getChipsForPlayer(playerNum);
        if (slotIndex < 0 || slotIndex >= list.size()) {
            return null;
        }
        return list.remove(slotIndex);
    }

    public void resetAll() {
        for (int i = 0; i < savedRedChips.size(); i++) {
            savedRedChips.get(i).clear();
        }
    }

    public Rectangle getSlotBounds(int slotIndex) {
        int col = slotIndex % COLS;
        int row = slotIndex / COLS;
        int x = START_X + col * (SLOT_SIZE + GAP);
        int y = START_Y + row * (SLOT_SIZE + GAP);
        return new Rectangle(x, y, SLOT_SIZE, SLOT_SIZE);
    }

    public int findClickedSlot(int playerNum, int mx, int my) {
        ArrayList<IngredientChip> list = getChipsForPlayer(playerNum);
        int clicked = -1;
        for (int i = 0; i < list.size(); i++) {
            if (getSlotBounds(i).contains(mx, my)) {
                clicked = i;
            }
        }
        return clicked;
    }

    public void drawPlayerRedChips(Graphics g, int activePlayerNum, String gameState) {
        if (g == null || !"ROUND".equals(gameState)) {
            return;
        }
        if (activePlayerNum < 1 || activePlayerNum > numPlayers) {
            return;
        }

        ArrayList<IngredientChip> list = getChipsForPlayer(activePlayerNum);

        g.setColor(new Color(45, 30, 20));
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.drawString("P" + activePlayerNum + " Red Chips (" + list.size() + "/" + MAX_RED_CHIPS + ")",
                START_X, START_Y - 10);

        for (int i = 0; i < MAX_RED_CHIPS; i++) {
            Rectangle box = getSlotBounds(i);

            g.setColor(new Color(205, 180, 138));
            g.fillRoundRect(box.x, box.y, box.width, box.height, 14, 14);
            g.setColor(new Color(120, 95, 65));
            g.drawRoundRect(box.x, box.y, box.width, box.height, 14, 14);

            if (i < list.size()) {
                IngredientChip chip = list.get(i);
                int chipX = box.x + (box.width - 46) / 2;
                int chipY = box.y + (box.height - 46) / 2;
                chip.drawChip(g, chipX, chipY);

                g.setColor(Color.WHITE);
                g.setFont(new Font("SansSerif", Font.BOLD, 20));
                String valText = String.valueOf(chip.getVal());
                g.drawString(valText, box.x + box.width / 2 - 6, box.y + box.height / 2 + 7);
            }
        }
    }
}
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import javax.imageio.ImageIO;

public class BuyingPhaseUI {
    public static final int MAX_CHIPS_PER_ROUND = 2;
    public static final Rectangle FINISH_BUYING_BOX = new Rectangle(760, 12, 400, 96);

    public static class ShopOffer {
        public final String ingredient;
        public final int value;
        public final int cost;
        public final int unlockRound;
        public final Rectangle hitBox;

        public ShopOffer(String ingredient, int value, int cost, int unlockRound, int x, int y, int w, int h) {
            this.ingredient = ingredient;
            this.value = value;
            this.cost = cost;
            this.unlockRound = unlockRound;
            this.hitBox = new Rectangle(x, y, w, h);
        }
    }

    private BufferedImage booksImage;
    private ArrayList<ShopOffer> offers;
    private ArrayList<String> boughtIngredientsThisRound;
    private int chipsBoughtThisRound;

    public BuyingPhaseUI() {
        this.offers = new ArrayList<>();
        this.boughtIngredientsThisRound = new ArrayList<>();
        this.chipsBoughtThisRound = 0;
        loadBooksImage();
        initOffers();
    }

    private void loadBooksImage() {
        String[] paths = {"/images/ingredientBooks.png", "/ingredientBooks.png"};
        for (String path : paths) {
            try (InputStream is = getClass().getResourceAsStream(path)) {
                if (is != null) {
                    booksImage = ImageIO.read(is);
                    return;
                }
            } catch (Exception ignored) {
            }

            try {
                File f = new File("src" + path);
                if (f.exists()) {
                    booksImage = ImageIO.read(f);
                    return;
                }
            } catch (Exception ignored) {
            }
        }
    }

    public void startPlayerTurn() {
        boughtIngredientsThisRound.clear();
        chipsBoughtThisRound = 0;
    }

    public int getChipsBoughtThisRound() {
        return chipsBoughtThisRound;
    }

    private void initOffers() {
        offers.clear();


        offers.add(new ShopOffer("orange", 1, 3, 1, 595, 175, 140, 140));

        offers.add(new ShopOffer("green", 1, 6,  1, 982,  228, 72, 115));
        offers.add(new ShopOffer("green", 2, 11, 1, 1056, 228, 72, 115));
        offers.add(new ShopOffer("green", 4, 18, 1, 1130, 228, 72, 115));

        offers.add(new ShopOffer("red", 1, 4,  1, 345, 500, 85, 125));
        offers.add(new ShopOffer("red", 2, 8,  1, 430, 500, 85, 125));
        offers.add(new ShopOffer("red", 4, 14, 1, 515, 500, 85, 125));

        offers.add(new ShopOffer("black", 1, 10, 1, 795, 540, 125, 125));

        offers.add(new ShopOffer("blue", 1, 5,  1, 1212, 544, 72, 115));
        offers.add(new ShopOffer("blue", 2, 10, 1, 1286, 544, 72, 115));
        offers.add(new ShopOffer("blue", 4, 19, 1, 1360, 544, 72, 115));

        offers.add(new ShopOffer("yellow", 1, 9,  2, 540, 825, 75, 115));
        offers.add(new ShopOffer("yellow", 2, 13, 2, 617, 825, 75, 115));
        offers.add(new ShopOffer("yellow", 4, 19, 2, 694, 825, 75, 115));

        offers.add(new ShopOffer("purple", 1, 12, 3, 1055, 820, 125, 125));
    }

    public ShopOffer findOfferAt(int mx, int my) {
        for (ShopOffer offer : offers) {
            if (offer.hitBox.contains(mx, my)) {
                return offer;
            }
        }
        return null;
    }

    public String getPurchaseError(ShopOffer offer, Player player, Bag bag, int currentRound) {
        if (offer == null || player == null) {
            return "Invalid selection.";
        }
        if (currentRound < offer.unlockRound) {
            return offer.ingredient.substring(0, 1).toUpperCase() + offer.ingredient.substring(1)
                    + " unlocks on Day " + offer.unlockRound + ".";
        }
        if (chipsBoughtThisRound >= MAX_CHIPS_PER_ROUND) {
            return "You can only buy up to " + MAX_CHIPS_PER_ROUND + " chips per round.";
        }
        if (boughtIngredientsThisRound.contains(offer.ingredient)) {
            return "You cannot buy duplicate " + offer.ingredient + " chips in the same round.";
        }
        if (bag == null) {
            return "Player bag is unavailable.";
        }
        Pot pot = player.getPot();
        if (pot == null || pot.getCoinsCount() < offer.cost) {
            int have = (pot != null) ? pot.getCoinsCount() : 0;
            return "Not enough coins for " + offer.ingredient + " (costs " + offer.cost + ", you have " + have + ").";
        }
        return null;
    }

    public String tryBuyOffer(ShopOffer offer, Player player, Bag bag, int activePlayerNum, int currentRound) {
        String err = getPurchaseError(offer, player, bag, currentRound);
        if (err != null) {
            return err;
        }

        Pot pot = player.getPot();
        pot.setCoinsCount(pot.getCoinsCount() - offer.cost);
        bag.addChip(new IngredientChip(offer.ingredient, offer.value));
        boughtIngredientsThisRound.add(offer.ingredient);
        chipsBoughtThisRound++;
        return "Player " + activePlayerNum + " bought " + offer.ingredient
                + " (" + offer.value + ") for " + offer.cost + " coins.";
    }

    private Color getPlayerCornerColor(int playerIndex) {
        switch (playerIndex) {
            case 0:
                return new Color(25, 65, 175); 
            case 1:
                return new Color(35, 145, 55); 
            case 2:
                return new Color(235, 195, 35);
            case 3:
                return new Color(185, 35, 35); 
            default:
                return Color.GRAY;
        }
    }

    private void drawCornerPlayerPoints(Graphics2D g2, Player[] players) {
        int[][] badgeCoords = {
                {35, 30}, 
                {1550, 30},
                {35, 960},  
                {1550, 960}  
        };

        for (int i = 0; i < players.length && i < badgeCoords.length; i++) {
            int bx = badgeCoords[i][0];
            int by = badgeCoords[i][1];
            int pts = players[i].getPlayerScore();

            g2.setColor(new Color(245, 238, 220, 225));
            g2.fillRoundRect(bx, by, 210, 82, 40, 40);

            g2.setColor(getPlayerCornerColor(i));
            g2.fillOval(bx + 14, by + 13, 56, 56);

            g2.setColor(new Color(35, 25, 15));
            g2.setFont(new Font("SansSerif", Font.BOLD, 32));
            g2.drawString(String.valueOf(pts), bx + 92, by + 53);
        }
    }

    public void draw(Graphics g, int panelW, int panelH, int curW, int curH,
                     Player[] players, int activePlayer, String statusMessage) {
        if (g == null) {
            return;
        }
        double sx = curW / (double) panelW;
        double sy = curH / (double) panelH;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.scale(sx, sy);

        g2.setColor(new Color(224, 198, 152));
        g2.fillRect(0, 0, panelW, panelH);

        if (booksImage != null) {
            g2.drawImage(booksImage, 290, 95, 1340, 945, null);
        }

        g2.setColor(new Color(235, 185, 55));
        g2.fillRoundRect(FINISH_BUYING_BOX.x, FINISH_BUYING_BOX.y,
                FINISH_BUYING_BOX.width, FINISH_BUYING_BOX.height, 45, 45);
        g2.setColor(new Color(55, 35, 15));
        g2.setFont(new Font("Serif", Font.ITALIC | Font.BOLD, 42));
        g2.drawString("Finish buying", FINISH_BUYING_BOX.x + 82, FINISH_BUYING_BOX.y + 62);

        g2.setColor(Color.BLACK);
        g2.setFont(new Font("SansSerif", Font.BOLD, 54));
        g2.drawString("?", 1850, 70);

        drawCornerPlayerPoints(g2, players);

        Player currentPlayer = players[activePlayer - 1];
        int coins = (currentPlayer != null && currentPlayer.getPot() != null)
                ? currentPlayer.getPot().getCoinsCount()
                : 0;
        g2.setColor(new Color(40, 28, 18));
        g2.setFont(new Font("SansSerif", Font.BOLD, 26));
        g2.drawString("P" + activePlayer + " Coins: " + coins + " | Bought: " + chipsBoughtThisRound + "/" + MAX_CHIPS_PER_ROUND,
                775, 135);

        if (statusMessage != null && !statusMessage.isEmpty()) {
            g2.setColor(new Color(40, 28, 18));
            g2.setFont(new Font("SansSerif", Font.BOLD, 24));
            g2.drawString(statusMessage, 285, 1062);
        }

        g2.dispose();
    }
}
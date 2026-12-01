import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import javax.imageio.ImageIO;

public class Card {
    private String cardName;
    private String description;
    private String color;
    private BufferedImage image;

    public Card(String name, String color, String description) {
        this.cardName = name;
        this.color = color;
        this.description = description;
        this.image = loadCardImage(name);
    }

    public Card(String name, String color) {
        this(name, color, "");
    }

    private BufferedImage loadCardImage(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }

        String[] candidatePaths = {
            "/images/" + name + ".png",
            "/images/" + name
        };

        for (String path : candidatePaths) {
            try (InputStream is = Card.class.getResourceAsStream(path)) {
                if (is != null) {
                    return ImageIO.read(is);
                }
            } catch (Exception ignored) {
            }

            File localFile = new File("src" + path);
            if (localFile.exists()) {
                try {
                    return ImageIO.read(localFile);
                } catch (Exception ignored) {
                }
            }
        }

        return null;
    }

    public String getName() {
        return cardName;
    }

    public String getColor() {
        return color;
    }

    public String getDescription() {
        return description;
    }

    public void cardAction(Player player) {
        if (player == null || cardName == null) {
            return;
        }
    }

    public void drawCard(Graphics g, boolean viewing) {
        if (g == null) {
            return;
        }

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
            y =900-h;
        }

        if (image != null) {
            g.drawImage(image, x, y, w, h, null);
        } else {
            g.setColor(resolveCardThemeColor());
            g.fillRoundRect(x, y, w, h, 24, 24);
            g.setColor(new Color(225, 190, 90));
            g.drawRoundRect(x, y, w, h, 24, 24);

            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, viewing ? 26 : 16));
            g.drawString(cardName != null ? cardName : "Fortune Card", x + 20, y + (viewing ? 60 : 35));
        }

        if (viewing) {
            g.setColor(new Color(255, 240, 175));
            g.setFont(new Font("SansSerif", Font.BOLD, 24));
            g.drawString("click to continue", x + (w / 2) - 95, y + h + 36);
        }
    }

    private Color resolveCardThemeColor() {
        if ("Purple".equalsIgnoreCase(color) || "P".equalsIgnoreCase(color)) {
            return new Color(75, 35, 105);
        }
        if ("Blue".equalsIgnoreCase(color) || "B".equalsIgnoreCase(color)) {
            return new Color(30, 65, 125);
        }
        return new Color(55, 45, 40);
    }
}

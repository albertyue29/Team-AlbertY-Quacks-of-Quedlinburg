import java.awt.Graphics;
import java.util.ArrayList;
import java.util.Collections;

public class Deck {
    private ArrayList<Card> fortuneDeck;
    private Card currentCard;

    public Deck() {
        this.fortuneDeck = new ArrayList<>();
        this.currentCard = null;
        initializeCards();
        shuffle();
    }

    private void initializeCards() {

        fortuneDeck.add(new Card("A Good Start", "Purple", ""));
        fortuneDeck.add(new Card("Opportunist Moment", "Purple", ""));
        fortuneDeck.add(new Card("Rat Infestation", "Purple", ""));
        fortuneDeck.add(new Card("Choose Wisely", "Purple", ""));
        fortuneDeck.add(new Card("You Only Get To Choose One", "Purple", ""));
        fortuneDeck.add(new Card("Roll The Die", "Purple", ""));
        fortuneDeck.add(new Card("Beginner's Bonus", "Purple", ""));
        fortuneDeck.add(new Card("Rats Are Your Friends", "Purple", ""));
        fortuneDeck.add(new Card("Wheel And Deal", "Purple", ""));
        fortuneDeck.add(new Card("Less Is More", "Purple", ""));
        fortuneDeck.add(new Card("Just In Time", "Purple", ""));
        fortuneDeck.add(new Card("The Pot Is Filling Up", "Purple", ""));
        fortuneDeck.add(new Card("Charity", "Purple", ""));

        fortuneDeck.add(new Card("The Pot Is Full", "Blue", ""));
        fortuneDeck.add(new Card("Well Stirred", "Blue", ""));
        fortuneDeck.add(new Card("Living In Luxury", "Blue", ""));
        fortuneDeck.add(new Card("A Second Chance", "Blue", ""));
        fortuneDeck.add(new Card("Strong Ingredient", "Blue", ""));
        fortuneDeck.add(new Card("Seasoned Perfectly", "Blue", ""));
        fortuneDeck.add(new Card("Schadenfreude", "Blue", ""));
        fortuneDeck.add(new Card("It's Shining Extra Bright", "Blue", ""));
        fortuneDeck.add(new Card("Lucky Devil", "Blue", ""));
        fortuneDeck.add(new Card("Pumpkin Patch Party", "Blue", ""));
        fortuneDeck.add(new Card("Magic Potion", "Blue", ""));
    }

    public void shuffle() {
        Collections.shuffle(fortuneDeck);
    }

    public Card drawCard() {
        if (fortuneDeck.isEmpty()) {
            return null;
        }
        int randomIndex = (int) (Math.random() * fortuneDeck.size());
        currentCard = fortuneDeck.remove(randomIndex);
        return currentCard;
    }

    public Card getCurrentCard() {
        return currentCard;
    }

    public void drawDeck(Graphics g) {
        if (g == null || currentCard == null) {
            return;
        }
        currentCard.drawCard(g, false);
    }
}
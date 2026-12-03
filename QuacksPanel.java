import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import javax.imageio.ImageIO;
import javax.swing.JPanel;

public class QuacksPanel extends JPanel implements MouseListener {
    public static final int NUM_PLAYERS = 4;
    public static final int PANEL_WIDTH = 1920;
    public static final int PANEL_HEIGHT = 1080;

    private static final Rectangle EXPLODED_VP_BOX = new Rectangle(460, 480, 440, 140);
    private static final Rectangle EXPLODED_SHOP_BOX = new Rectangle(1020, 480, 440, 140);
    private static final Rectangle SCOREBOARD_CONTINUE_BOX = new Rectangle(1565, 470, 290, 110);

    private static final Rectangle RUBY_DROPLET_BOX = new Rectangle(370, 475, 360, 145);
    private static final Rectangle RUBY_FLASK_BOX = new Rectangle(780, 475, 360, 145);
    private static final Rectangle RUBY_SKIP_BOX = new Rectangle(1190, 475, 330, 145);

    private static final Rectangle PRE_ROUND_ACTION_CONTINUE_BOX = new Rectangle(740, 760, 440, 110);
    private static final Rectangle PRE_ROUND_OPT_1_BOX = new Rectangle(290, 470, 420, 170);
    private static final Rectangle PRE_ROUND_OPT_2_BOX = new Rectangle(750, 470, 420, 170);
    private static final Rectangle PRE_ROUND_OPT_3_BOX = new Rectangle(1210, 470, 420, 170);

    private enum AfterScoreboardAction {
        NONE,
        TO_SCORING,
        TO_EVALUATION,
        TO_EVAL_CHOICE,
        TO_EXPLODED_CHOICE,
        TO_BUYING_OR_DAY9,
        TO_POST_BUYING_RUBY_CHOICE,
        TO_NEXT_DAY
    }

    private Player[] players;
    private Scoreboard scoreboard;
    private Deck deck;
    private TurnIndicator turn;
    private int activePlayer;
    private String gameState;
    private AfterScoreboardAction pendingAfterScoreboard;

    private boolean[] usedWellStirred = new boolean[NUM_PLAYERS];
    private boolean[] usedSecondChance = new boolean[NUM_PLAYERS];
    private boolean[] playerFinishedRound;
    private boolean[] canPlayerShop;
    private ArrayList<Integer> rubyChoiceQueue;
    private int currentRubyChoiceIdx;
    private ArrayList<Integer> explodedChoiceQueue;
    private int currentExplodedChoiceIdx;

    private boolean scoringAppliedThisRound;
    private boolean viewingCard;
    private int rulesPage;
    private String previousStateBeforeRules;
    private String statusMessage;

    private BuyingPhaseUI buyingUI;
    private ScoringPhaseUI scoringUI;
    private EvaluationPhase evaluationPhase;
    private ResourceTracker tracker;
    private BoardRenderer renderer;
    private RedChipManager redChipManager;

    private BufferedImage startScreenImage;
    private BufferedImage scoreboardImage;
    private BufferedImage[] rulesImages;

    public QuacksPanel() {
        this("Quacks of Quedlinburg");
    }

    public QuacksPanel(String title) {
        addMouseListener(this);
        initGame();
        loadAssets();
    }

    private void initGame() {
        this.players = new Player[NUM_PLAYERS];
        this.playerFinishedRound = new boolean[NUM_PLAYERS];
        this.canPlayerShop = new boolean[NUM_PLAYERS];
        this.rubyChoiceQueue = new ArrayList<>();
        this.currentRubyChoiceIdx = 0;
        this.explodedChoiceQueue = new ArrayList<>();
        this.currentExplodedChoiceIdx = 0;
        this.pendingAfterScoreboard = AfterScoreboardAction.NONE;

        for (int i = 0; i < NUM_PLAYERS; i++) {
            players[i] = new Player(i + 1);
            canPlayerShop[i] = true;
            setupStartingBag(players[i]);
        }

        this.tracker = new ResourceTracker(NUM_PLAYERS);
        this.tracker.initPlayers(players);
        this.renderer = new BoardRenderer(tracker);
        this.redChipManager = new RedChipManager(NUM_PLAYERS);

        this.scoreboard = new Scoreboard();
        this.deck = new Deck();
        this.turn = new TurnIndicator(1, 1);
        this.activePlayer = 1;
        this.gameState = "START";
        this.scoringAppliedThisRound = false;
        this.viewingCard = false;
        this.rulesPage = 1;
        this.previousStateBeforeRules = "START";
        this.statusMessage = "";

        this.buyingUI = new BuyingPhaseUI();
        this.scoringUI = new ScoringPhaseUI();
        this.evaluationPhase = new EvaluationPhase();
    }

    private void setupStartingBag(Player player) {
        Bag bag = player.getBag();
        bag.getChips().clear();

        bag.addChip(new IngredientChip("white", 1));
        bag.addChip(new IngredientChip("white", 1));
        bag.addChip(new IngredientChip("white", 1));
        bag.addChip(new IngredientChip("white", 2));
        bag.addChip(new IngredientChip("white", 2));
        bag.addChip(new IngredientChip("white", 3));
        bag.addChip(new IngredientChip("green", 1));
        bag.addChip(new IngredientChip("orange", 1));
    }

    private void loadAssets() {
        startScreenImage = loadImage("/images/start_screen.png");
        scoreboardImage = loadImage("/images/Scoreboard.png");
        if (scoreboardImage == null) {
            scoreboardImage = loadImage("/images/scoreboard.png");
        }
        rulesImages = new BufferedImage[3];
        rulesImages[0] = loadImage("/images/rules_1.png");
        rulesImages[1] = loadImage("/images/rules_2.png");
        rulesImages[2] = loadImage("/images/rules_3.png");
    }

    private BufferedImage loadImage(String path) {
        try (InputStream is = getClass().getResourceAsStream(path)) {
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

    private void showScoreboardBefore(AfterScoreboardAction nextAction) {
        tracker.syncFromGame(players);
        this.pendingAfterScoreboard = (nextAction != null) ? nextAction : AfterScoreboardAction.NONE;
        this.gameState = "SCOREBOARD";
        repaint();
    }

    private void proceedFromScoreboard() {
        AfterScoreboardAction next = pendingAfterScoreboard;
        pendingAfterScoreboard = AfterScoreboardAction.NONE;

        switch (next) {
            case TO_SCORING:
                scoringUI.startScoring(players, scoreboard);
                if (!scoringUI.hasRemainingLeadersToRoll()) {
                    runEvaluationThenScoring();
                    return;
                }
                activePlayer = scoringUI.getCurrentLeaderPlayerNum();
                turn.setCurrentTurn(activePlayer);
                gameState = "SCORING";
                statusMessage = "Highest non-exploded leader(s) roll once, then evaluate & score.";
                repaint();
                break;

            case TO_EVALUATION:
                gameState = "EVALUATION";
                repaint();
                break;

            case TO_EVAL_CHOICE:
                if (evaluationPhase.hasPendingChoices()) {
                    activePlayer = evaluationPhase.getCurrentChoicePlayerNum();
                    turn.setCurrentTurn(activePlayer);
                    gameState = "EVAL_CHOICE";
                    repaint();
                } else {
                    endRound();
                }
                break;

            case TO_EXPLODED_CHOICE:
                if (!explodedChoiceQueue.isEmpty() && currentExplodedChoiceIdx < explodedChoiceQueue.size()) {
                    activePlayer = explodedChoiceQueue.get(currentExplodedChoiceIdx);
                    turn.setCurrentTurn(activePlayer);
                    gameState = "EXPLODED_CHOICE";
                    repaint();
                } else {
                    enterBuyingPhaseOrDay9();
                }
                break;

            case TO_BUYING_OR_DAY9:
                enterBuyingPhaseOrDay9();
                break;

            case TO_POST_BUYING_RUBY_CHOICE:
                if (!rubyChoiceQueue.isEmpty() && currentRubyChoiceIdx < rubyChoiceQueue.size()) {
                    activePlayer = rubyChoiceQueue.get(currentRubyChoiceIdx);
                    turn.setCurrentTurn(activePlayer);
                    gameState = "RUBY_CHOICE";
                    repaint();
                } else {
                    finishPostBuyingRubyPhase();
                }
                break;

            case TO_NEXT_DAY:
                checkWinner();
                break;

            default:
                gameState = "ROUND";
                repaint();
                break;
        }
    }

    private void enterPreRoundCardFlow(Card drawnCard) {
        if (drawnCard != null && drawnCard.hasPendingPreRoundChoices()) {
            Card.PreRoundChoice firstChoice = drawnCard.getCurrentPreRoundChoice();
            if (firstChoice != null) {
                activePlayer = firstChoice.playerIndex + 1;
                turn.setCurrentTurn(activePlayer);
            }
            viewingCard = false;
            gameState = "PRE_ROUND_CHOICE";
            repaint();
            return;
        }

        if (drawnCard != null && drawnCard.hasPreRoundActionSummary()) {
            viewingCard = false;
            gameState = "PRE_ROUND_ACTION";
            repaint();
            return;
        }

        viewingCard = false;
        gameState = "ROUND";
        repaint();
    }

    public void nextRound() {
        tracker.syncFromGame(players);
        int currentRound = turn.getCurrentRound();

        if (currentRound == 2) {
            statusMessage = "Day 2: Yellow Mandrake book unlocked!";
        } else if (currentRound == 3) {
            statusMessage = "Day 3: Pink Ghost's Breath book unlocked!";
        } else if (currentRound == 6) {
            for (Player p : players) {
                p.getBag().addChip(new IngredientChip("white", 1));
            }
            statusMessage = "Day 6: Each player adds a White 1 chip to their bag!";
        } else {
            statusMessage = "";
        }

        tracker.prepareForNextRound(players);
        for (int i = 0; i < NUM_PLAYERS; i++) {
            playerFinishedRound[i] = false;
            canPlayerShop[i] = true;
            usedWellStirred[i] = false;
            usedSecondChance[i] = false;
        }
        rubyChoiceQueue.clear();
        currentRubyChoiceIdx = 0;
        explodedChoiceQueue.clear();
        currentExplodedChoiceIdx = 0;
        pendingAfterScoreboard = AfterScoreboardAction.NONE;
        buyingUI.startPlayerTurn();
        scoringAppliedThisRound = false;

        if (currentRound >= 2) {
            int leaderScore = scoreboard.getLeaderScore();
            for (int i = 0; i < NUM_PLAYERS; i++) {
                int ratTails = scoreboard.numRattailSpots(leaderScore, i + 1);
                players[i].getPot().setRatStoneLoc(ratTails);
            }
        }

        activePlayer = 1;
        turn.setCurrentTurn(1);

        Card drawnCard = deck.drawCard();
        if (drawnCard != null) {
            drawnCard.applyStartOfRound(players, scoreboard);
            tracker.syncFromGame(players);
        }

        viewingCard = true;
        gameState = "ROUND";
        logRoundDebug("START_ROUND");
        repaint();
    }

    public void displayRules() {
        if (!"RULES".equals(gameState)) {
            previousStateBeforeRules = gameState;
            rulesPage = 1;
            gameState = "RULES";
            repaint();
        }
    }

    public void enterScoringPhase() {
        showScoreboardBefore(AfterScoreboardAction.TO_SCORING);
    }

    private void runEvaluationThenScoring() {
        evaluationPhase.evaluateAll(players, scoreboard, turn.getCurrentRound());
        tracker.syncFromGame(players);
        if (!evaluationPhase.getSummaryLines().isEmpty()) {
            statusMessage = String.join(" | ", evaluationPhase.getSummaryLines());
        }
        showScoreboardBefore(AfterScoreboardAction.TO_EVALUATION);
    }

    private void continueAfterEvaluationScreen() {
        if (evaluationPhase.hasPendingChoices()) {
            showScoreboardBefore(AfterScoreboardAction.TO_EVAL_CHOICE);
            return;
        }

        endRound();
    }

    private void startPostBuyingRubyChoiceOrNextDay() {
        tracker.syncFromGame(players);
        rubyChoiceQueue.clear();
        currentRubyChoiceIdx = 0;

        for (int i = 1; i <= NUM_PLAYERS; i++) {
            if (tracker.getRubies(players, i) >= 2) {
                rubyChoiceQueue.add(i);
            }
        }

        if (!rubyChoiceQueue.isEmpty()) {
            showScoreboardBefore(AfterScoreboardAction.TO_POST_BUYING_RUBY_CHOICE);
            return;
        }

        finishPostBuyingRubyPhase();
    }

    private void finishPostBuyingRubyPhase() {
        showScoreboardBefore(AfterScoreboardAction.TO_NEXT_DAY);
    }

    private void applyEndOfRoundPotScoring() {
        if (scoringAppliedThisRound) {
            return;
        }

        tracker.syncFromGame(players);
        explodedChoiceQueue.clear();
        currentExplodedChoiceIdx = 0;
        ArrayList<String> rubySummaries = new ArrayList<>();

        Card activeCard = deck.getCurrentCard();
        String cName = (activeCard != null && activeCard.getName() != null)
                ? activeCard.getName().trim().toLowerCase() : "";

        if (activeCard != null && !cName.equals("schadenfreude")) {
            activeCard.applyEndOfRound(players, scoreboard);
            tracker.syncFromGame(players);
        }

        for (int i = 0; i < NUM_PLAYERS; i++) {
            canPlayerShop[i] = true;
            Pot pot = players[i].getPot();
            boolean placed = pot.hasChips();
            int afterLastChipPos = tracker.getFinalChipPotPosition(pot);

            int baseCoins = placed ? Math.max(1, afterLastChipPos) : 1;
            pot.setCoinsCount(baseCoins);

            int earnedRubies = 0;
            if (placed) {
                earnedRubies = tracker.calculateRoundRubiesFromFinalPosition(pot, afterLastChipPos);
                if (earnedRubies > 0 && cName.equals("it's shining extra bright")) {
                    earnedRubies += 1;
                }
                if (earnedRubies > 0) {
                    tracker.addRubies(players, i + 1, earnedRubies);
                }
            }

            if (pot.potExploded()) {
                if (pot.hasGhostExplosionTriggered() && placed) {
                    int ghostPoints = pot.getVictoryPointsAt(afterLastChipPos);
                    players[i].addPoints(ghostPoints);
                    scoreboard.addPoints(i + 1, ghostPoints);
                    rubySummaries.add("P" + (i + 1) + ":GhostExplosion(+" + ghostPoints + "VP,+" + baseCoins + "Coins,+" + earnedRubies + "R)");
                } else if (cName.equals("just in time") && placed) {
                    int jitPoints = pot.getVictoryPointsAt(afterLastChipPos);
                    players[i].addPoints(jitPoints);
                    scoreboard.addPoints(i + 1, jitPoints);
                    canPlayerShop[i] = true;
                    rubySummaries.add("P" + (i + 1) + ":JustInTime(+" + jitPoints + "VP,+" + earnedRubies + "R)");
                } else {
                    explodedChoiceQueue.add(i + 1);
                    rubySummaries.add("P" + (i + 1) + ":+" + earnedRubies + "R(total " + tracker.getRubies(players, i + 1) + ")");
                }
            } else {
                if (placed) {
                    int basePoints = pot.getVictoryPointsAt(afterLastChipPos);
                    players[i].addPoints(basePoints);
                    scoreboard.addPoints(i + 1, basePoints);
                }
                rubySummaries.add("P" + (i + 1) + ":+" + earnedRubies + "R(total " + tracker.getRubies(players, i + 1) + ")");
            }
        }

        if (activeCard != null && cName.equals("schadenfreude")) {
            activeCard.applyEndOfRound(players, scoreboard);
        }

        statusMessage = "Rubies: " + String.join(" | ", rubySummaries);
        scoringAppliedThisRound = true;
    }

    public void endRound() {
        applyEndOfRoundPotScoring();

        if (!explodedChoiceQueue.isEmpty() && currentExplodedChoiceIdx < explodedChoiceQueue.size()) {
            showScoreboardBefore(AfterScoreboardAction.TO_EXPLODED_CHOICE);
            return;
        }

        showScoreboardBefore(AfterScoreboardAction.TO_BUYING_OR_DAY9);
    }

    private void enterBuyingPhaseOrDay9() {
        if (turn.getCurrentRound() == TurnIndicator.MAX_ROUNDS) {
            gameState = "DAY_9_EXCHANGE";
            activePlayer = 1;
            turn.setCurrentTurn(1);
            repaint();
            return;
        }

        gameState = "BUYING";
        activePlayer = 1;
        while (activePlayer <= NUM_PLAYERS && !canPlayerShop[activePlayer - 1]) {
            activePlayer++;
        }
        if (activePlayer > NUM_PLAYERS) {
            startPostBuyingRubyChoiceOrNextDay();
            return;
        }
        turn.setCurrentTurn(activePlayer);
        buyingUI.startPlayerTurn();
        repaint();
    }

    public void checkWinner() {
        if (turn.nextRound()) {
            nextRound();
        } else {
            gameState = "GAME_OVER";
            repaint();
        }
    }

    private int countActiveBrewers() {
        int active = 0;
        for (int i = 0; i < NUM_PLAYERS; i++) {
            if (!playerFinishedRound[i] && !players[i].getPot().potExploded()) {
                active++;
            }
        }
        return active;
    }

    private void logRoundDebug(String tag) {
        boolean[] exploded = new boolean[NUM_PLAYERS];
        for (int i = 0; i < NUM_PLAYERS; i++) {
            exploded[i] = players[i].getPot().potExploded();
        }
        System.out.println("[" + tag + "] Round=" + turn.getCurrentRound()
                + " activePlayer=" + activePlayer
                + " activeBrewers=" + countActiveBrewers()
                + " finished=" + Arrays.toString(playerFinishedRound)
                + " exploded=" + Arrays.toString(exploded));
    }

    private void advanceToNextBrewerOrEndRound() {
        if (countActiveBrewers() == 0) {
            logRoundDebug("ROUND_OVER_NO_ACTIVE");
            gameState = "ROUND_OVER";
            repaint();
            return;
        }

        for (int step = 1; step <= NUM_PLAYERS; step++) {
            int nextIdx = (activePlayer - 1 + step) % NUM_PLAYERS;
            if (!playerFinishedRound[nextIdx] && !players[nextIdx].getPot().potExploded()) {
                activePlayer = nextIdx + 1;
                turn.setCurrentTurn(activePlayer);
                repaint();
                return;
            }
        }

        logRoundDebug("ROUND_OVER_FALLTHROUGH");
        gameState = "ROUND_OVER";
        repaint();
    }

    private String statusWithPlayer(int playerNum, String prefix) {
        return prefix + " (" + renderer.formatPlayerStatusSummary(
                players, gameState, activePlayer, playerFinishedRound, playerNum) + ")";
    }

    private void handleActionCommand(String cmd) {
        if (cmd == null || cmd.isEmpty()) {
            return;
        }

        if ("RULES".equals(cmd)) {
            displayRules();
            return;
        }

        switch (cmd) {
            case "START":
                nextRound();
                break;

            case "STIR": {
                int pIdx = activePlayer - 1;
                Player current = players[pIdx];
                Card activeCard = deck.getCurrentCard();
                String cName = (activeCard != null && activeCard.getName() != null)
                        ? activeCard.getName().trim().toLowerCase() : "";
                IngredientChip drawn = current.getBag().getRandomChip();

                if (drawn != null) {
                    if (RedChipManager.isRedChip(drawn)) {
                        if (redChipManager.storeRedChip(activePlayer, drawn)) {
                            tracker.syncFromGame(players);
                            statusMessage = statusWithPlayer(activePlayer,
                                    "Player " + activePlayer + " drew Red (" + drawn.getVal() + ") and set it aside.");
                        } else {
                            current.getBag().addChip(drawn);
                            statusMessage = statusWithPlayer(activePlayer,
                                    "Player " + activePlayer + " already has max 9 red chips.");
                        }
                        advanceToNextBrewerOrEndRound();
                        break;
                    }
                    if (cName.equals("well stirred") && "white".equalsIgnoreCase(drawn.getColor()) && !usedWellStirred[pIdx]) {
                        usedWellStirred[pIdx] = true;
                        current.getBag().addChip(drawn);
                        statusMessage = statusWithPlayer(activePlayer, "Well Stirred: returned first white chip to bag!");
                        advanceToNextBrewerOrEndRound();
                        break;
                    }
                    String effectNote = current.getPot().placeChipWithBookEffects(drawn);
                    if (cName.equals("a second chance") && current.getPot().getChipsInPot().size() == 5 && !usedSecondChance[pIdx]) {
                        usedSecondChance[pIdx] = true;
                        current.getBag().returnChips(current.getPot().getChipsInPot());
                        current.getPot().resetRoundPot();
                        tracker.syncFromGame(players);
                        statusMessage = statusWithPlayer(activePlayer, "A Second Chance: restarted pot after 5th chip!");
                        advanceToNextBrewerOrEndRound();
                        break;
                    }
                    tracker.syncFromGame(players);
                    statusMessage = statusWithPlayer(activePlayer, "Player " + activePlayer + " drew " + drawn.getName()
                            + (current.getPot().potExploded() ? " and EXPLODED!" : "") + effectNote);
                } else {
                    playerFinishedRound[pIdx] = true;
                    statusMessage = statusWithPlayer(activePlayer, "Player " + activePlayer + " has no chips left in bag.");
                }
                advanceToNextBrewerOrEndRound();
                break;
            }

            case "WAIT": {
                if (countActiveBrewers() > 1) {
                    statusMessage = statusWithPlayer(activePlayer, "Player " + activePlayer + " waited.");
                    advanceToNextBrewerOrEndRound();
                }
                break;
            }

            case "FINISH": {
                playerFinishedRound[activePlayer - 1] = true;
                statusMessage = statusWithPlayer(activePlayer, "Player " + activePlayer + " finished brewing.");
                advanceToNextBrewerOrEndRound();
                break;
            }

            case "FLASK": {
                Pot pot = players[activePlayer - 1].getPot();
                IngredientChip returned = pot.useFlaskOnLastChip();
                if (returned != null) {
                    players[activePlayer - 1].getBag().addChip(returned);
                    statusMessage = statusWithPlayer(activePlayer,
                            "Player " + activePlayer + " used flask to return " + returned.getName());
                }
                repaint();
                break;
            }

            case "FINISH_BUYING":
            case "NO_PURCHASE": {
                tracker.syncFromGame(players);
                int next = activePlayer + 1;
                while (next <= NUM_PLAYERS && !canPlayerShop[next - 1]) {
                    next++;
                }
                if (next <= NUM_PLAYERS) {
                    activePlayer = next;
                    turn.setCurrentTurn(activePlayer);
                    buyingUI.startPlayerTurn();
                    statusMessage = "";
                } else {
                    startPostBuyingRubyChoiceOrNextDay();
                    statusMessage = "";
                }
                repaint();
                break;
            }

            case "INCREASE_DROPLET": {
                Player p = players[activePlayer - 1];
                if (p.buyDroplet()) {
                    tracker.syncFromGame(players);
                    statusMessage = "Player " + activePlayer + " moved droplet to loc "
                            + tracker.getDroplets(players, activePlayer) + "!";
                }
                repaint();
                break;
            }

            case "REFILL_FLASK": {
                Player p = players[activePlayer - 1];
                if (p.buyFlask()) {
                    tracker.syncFromGame(players);
                    statusMessage = "Player " + activePlayer + " refilled flask!";
                }
                repaint();
                break;
            }

            case "EXCHANGE_RUBIES_VP": {
                Player p = players[activePlayer - 1];
                if (tracker.getRubies(players, activePlayer) >= 2) {
                    tracker.spendRubies(players, activePlayer, 2);
                    p.addPoints(1);
                    scoreboard.addPoints(activePlayer, 1);
                }
                repaint();
                break;
            }

            case "EXCHANGE_COINS_VP": {
                Player p = players[activePlayer - 1];
                Pot pot = p.getPot();
                if (pot.getCoinsCount() >= 5) {
                    pot.setCoinsCount(pot.getCoinsCount() - 5);
                    p.addPoints(1);
                    scoreboard.addPoints(activePlayer, 1);
                }
                repaint();
                break;
            }

            case "NEXT_DAY":
                checkWinner();
                break;

            default:
                break;
        }
    }

    private void drawPreRoundActionScreen(Graphics g) {
        g.setColor(new Color(28, 24, 36));
        g.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);

        Card card = deck.getCurrentCard();
        String title = (card != null && card.getName() != null) ? card.getName() : "Pre-Round Action";
        String desc = (card != null && card.getDescription() != null) ? card.getDescription() : "";

        g.setColor(new Color(245, 200, 70));
        g.setFont(new Font("Serif", Font.BOLD, 50));
        g.drawString("Pre-Round Effect: " + title, 340, 170);

        g.setColor(new Color(210, 210, 225));
        g.setFont(new Font("SansSerif", Font.ITALIC, 24));
        g.drawString(desc, 340, 225);

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.PLAIN, 28));
        int y = 300;
        ArrayList<String> lines = (card != null) ? card.getLastStartActionLog() : new ArrayList<>();
        if (lines.isEmpty()) {
            g.drawString("Pre-round effects applied for this round.", 340, y);
        } else {
            for (String line : lines) {
                g.drawString(line, 340, y);
                y += 42;
            }
        }

        g.setColor(new Color(235, 185, 55));
        g.fillRoundRect(PRE_ROUND_ACTION_CONTINUE_BOX.x, PRE_ROUND_ACTION_CONTINUE_BOX.y,
                PRE_ROUND_ACTION_CONTINUE_BOX.width, PRE_ROUND_ACTION_CONTINUE_BOX.height, 24, 24);
        g.setColor(Color.BLACK);
        g.setFont(new Font("Serif", Font.BOLD, 32));
        g.drawString("START ROUND", 845, 826);
    }

    private void drawPreRoundChoiceScreen(Graphics g) {
        g.setColor(new Color(28, 24, 36));
        g.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);

        Card card = deck.getCurrentCard();
        Card.PreRoundChoice choice = (card != null) ? card.getCurrentPreRoundChoice() : null;
        String cardTitle = (card != null && card.getName() != null) ? card.getName() : "Pre-Round Choice";
        String prompt = (choice != null) ? choice.prompt : "Choose an option:";
        String opt1 = (choice != null) ? choice.optionA : "Option 1";
        String opt2 = (choice != null) ? choice.optionB : "Option 2";
        String opt3 = (choice != null) ? choice.optionC : null;

        g.setColor(new Color(245, 200, 70));
        g.setFont(new Font("Serif", Font.BOLD, 46));
        g.drawString(cardTitle + " - Choice", 290, 175);

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 32));
        g.drawString(prompt, 290, 265);

        g.setColor(new Color(75, 165, 115));
        g.fillRoundRect(PRE_ROUND_OPT_1_BOX.x, PRE_ROUND_OPT_1_BOX.y,
                PRE_ROUND_OPT_1_BOX.width, PRE_ROUND_OPT_1_BOX.height, 24, 24);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        g.drawString(opt1, PRE_ROUND_OPT_1_BOX.x + 28, PRE_ROUND_OPT_1_BOX.y + 92);

        g.setColor(new Color(75, 125, 185));
        g.fillRoundRect(PRE_ROUND_OPT_2_BOX.x, PRE_ROUND_OPT_2_BOX.y,
                PRE_ROUND_OPT_2_BOX.width, PRE_ROUND_OPT_2_BOX.height, 24, 24);
        g.setColor(Color.WHITE);
        g.drawString(opt2, PRE_ROUND_OPT_2_BOX.x + 28, PRE_ROUND_OPT_2_BOX.y + 92);

        if (opt3 != null) {
            g.setColor(new Color(185, 130, 55));
            g.fillRoundRect(PRE_ROUND_OPT_3_BOX.x, PRE_ROUND_OPT_3_BOX.y,
                    PRE_ROUND_OPT_3_BOX.width, PRE_ROUND_OPT_3_BOX.height, 24, 24);
            g.setColor(Color.WHITE);
            g.drawString(opt3, PRE_ROUND_OPT_3_BOX.x + 28, PRE_ROUND_OPT_3_BOX.y + 92);
        }

        if (statusMessage != null && !statusMessage.isEmpty()) {
            g.setColor(new Color(255, 235, 150));
            g.setFont(new Font("SansSerif", Font.PLAIN, 24));
            g.drawString(statusMessage, 290, 740);
        }
    }

    @Override
    public void paint(Graphics g) {
        super.paint(g);
        if (g == null) {
            return;
        }

        if ("RULES".equals(gameState)) {
            drawRulesScreen(g);
            return;
        }

        if ("START".equals(gameState)) {
            drawStartScreen(g);
            return;
        }

        if ("PRE_ROUND_CHOICE".equals(gameState)) {
            drawPreRoundChoiceScreen(g);
            return;
        }

        if ("PRE_ROUND_ACTION".equals(gameState)) {
            drawPreRoundActionScreen(g);
            return;
        }

        if ("GAME_OVER".equals(gameState)) {
            drawGameOverScreen(g);
            return;
        }

        if ("ROUND_OVER".equals(gameState)) {
            g.setColor(new Color(35, 25, 20));
            g.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);
            g.setColor(new Color(240, 195, 65));
            g.setFont(new Font("Serif", Font.BOLD, 56));
            g.drawString("ROUND OVER! click to continue", 530, 520);
            return;
        }

        int curW = Math.max(1, getWidth());
        int curH = Math.max(1, getHeight());

        if ("SCOREBOARD".equals(gameState)) {
            renderer.drawScoreboardScreen(g, scoreboardImage, players, scoreboard,
                    turn.getCurrentRound(), SCOREBOARD_CONTINUE_BOX, PANEL_WIDTH, PANEL_HEIGHT, curW, curH);
            return;
        }

        if ("SCORING".equals(gameState)) {
            scoringUI.draw(g, PANEL_WIDTH, PANEL_HEIGHT, curW, curH, players, statusMessage);
            return;
        }

        if ("EVALUATION".equals(gameState)) {
            evaluationPhase.drawEvaluationOverview(g, PANEL_WIDTH, PANEL_HEIGHT, curW, curH);
            return;
        }

        if ("EVAL_CHOICE".equals(gameState)) {
            evaluationPhase.drawChoiceScreen(g, PANEL_WIDTH, PANEL_HEIGHT, curW, curH, statusMessage);
            return;
        }

        if ("RUBY_CHOICE".equals(gameState) && currentRubyChoiceIdx < rubyChoiceQueue.size()) {
            renderer.drawRubyChoiceScreen(g, players, rubyChoiceQueue.get(currentRubyChoiceIdx),
                    RUBY_DROPLET_BOX, RUBY_FLASK_BOX, RUBY_SKIP_BOX, PANEL_WIDTH, PANEL_HEIGHT, curW, curH);
            return;
        }

        if ("EXPLODED_CHOICE".equals(gameState) && currentExplodedChoiceIdx < explodedChoiceQueue.size()) {
            renderer.drawExplodedChoiceScreen(g, players, explodedChoiceQueue.get(currentExplodedChoiceIdx),
                    EXPLODED_VP_BOX, EXPLODED_SHOP_BOX, PANEL_WIDTH, PANEL_HEIGHT, curW, curH);
            return;
        }

        if ("BUYING".equals(gameState)) {
            buyingUI.draw(g, PANEL_WIDTH, PANEL_HEIGHT, curW, curH, players, activePlayer, statusMessage);
            return;
        }

        renderer.drawPlayerPotCards(g, players, gameState, activePlayer, playerFinishedRound, statusMessage);

        g.setColor(new Color(228, 205, 162));
        g.fillRect(1510, 0, 410, PANEL_HEIGHT);

        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 54));
        g.drawString("?", 1850, 70);

        turn.drawIndicator(g, 1575, 120);
        deck.drawDeck(g);

        drawRightSidebarControls(g);
        redChipManager.drawPlayerRedChips(g, activePlayer, gameState);

        if (viewingCard && deck.getCurrentCard() != null) {
            deck.getCurrentCard().drawCard(g, true);
        }

        if (statusMessage != null && !statusMessage.isEmpty()) {
            g.setColor(new Color(35, 25, 15));
            g.setFont(new Font("SansSerif", Font.BOLD, 20));
            g.drawString(statusMessage, 1530, 960);
        }
    }

    private void drawStartScreen(Graphics g) {
        if (startScreenImage != null) {
            g.drawImage(startScreenImage, 0, 0, PANEL_WIDTH, PANEL_HEIGHT, null);
        } else {
            g.setColor(new Color(45, 32, 55));
            g.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);
            g.setColor(new Color(245, 200, 70));
            g.setFont(new Font("Serif", Font.BOLD, 64));
            g.drawString("The Quacks of Quedlinburg", 540, 340);
        }

        g.setColor(new Color(235, 185, 55));
        g.fillRoundRect(760, 720, 400, 110, 30, 30);
        g.setColor(Color.BLACK);
        g.setFont(new Font("Serif", Font.BOLD, 36));
        g.drawString("CLICK TO START", 815, 788);

        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 54));
        g.drawString("?", 1850, 70);
    }

    private void drawRulesScreen(Graphics g) {
        int idx = Math.max(0, Math.min(2, rulesPage - 1));
        if (rulesImages != null && rulesImages[idx] != null) {
            g.drawImage(rulesImages[idx], 0, 0, PANEL_WIDTH, PANEL_HEIGHT, null);
        } else {
            g.setColor(new Color(235, 215, 175));
            g.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);
            g.setColor(Color.BLACK);
            g.setFont(new Font("Serif", Font.BOLD, 42));
            g.drawString("Rules - Page " + rulesPage + " of 3 (Click to continue)", 520, 200);
        }
    }

    private void drawRightSidebarControls(Graphics g) {
        g.setFont(new Font("SansSerif", Font.BOLD, 26));
        if ("ROUND".equals(gameState)) {
            renderer.drawPillButton(g, 1545, 310, 150, 110, "Stir");
            if (countActiveBrewers() > 1) {
                renderer.drawPillButton(g, 1725, 310, 150, 110, "Wait");
            }
            renderer.drawPillButton(g, 1545, 450, 150, 110, "Finish");
            Pot p = players[activePlayer - 1].getPot();
            if (p.isFlaskFull() && p.getLastDrawnChip() != null) {
                renderer.drawPillButton(g, 1725, 450, 150, 110, "Flask");
            }
        } else if ("BUYING".equals(gameState)) {
            renderer.drawPillButton(g, 810, 25, 300, 75, "Finish buying");
        } else if ("RUBY_BUYING".equals(gameState)) {
            renderer.drawPillButton(g, 1560, 400, 310, 95, "Increase droplet");
            renderer.drawPillButton(g, 1560, 520, 310, 95, "Refill Flask");
            renderer.drawPillButton(g, 1560, 640, 310, 95, "No purchase");
        } else if ("DAY_9_EXCHANGE".equals(gameState)) {
            renderer.drawPillButton(g, 1560, 400, 310, 95, "2 Rubies -> 1 VP");
            renderer.drawPillButton(g, 1560, 640, 310, 95, "5 Coins -> 1 VP");
        } else if ("NEXT_DAY".equals(gameState)) {
            renderer.drawPillButton(g, 1565, 440, 270, 105, "Next Day");
        }
    }

    private void drawGameOverScreen(Graphics g) {
        g.setColor(new Color(30, 22, 28));
        g.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);

        int bestScore = -1;
        ArrayList<Integer> winners = new ArrayList<>();
        for (int i = 0; i < NUM_PLAYERS; i++) {
            int s = players[i].getPlayerScore();
            if (s > bestScore) {
                bestScore = s;
                winners.clear();
                winners.add(i + 1);
            } else if (s == bestScore) {
                winners.add(i + 1);
            }
        }

        g.setColor(new Color(245, 200, 70));
        g.setFont(new Font("Serif", Font.BOLD, 60));
        String headline = (winners.size() > 1)
                ? "Tie!"
                : "Player " + winners.get(0) + " wins the game!";
        g.drawString(headline, 580, 280);

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 34));
        for (int i = 0; i < NUM_PLAYERS; i++) {
            g.drawString("Player " + (i + 1) + ": " + players[i].getPlayerScore() + " pts", 760, 400 + i * 55);
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        if (e == null) {
            return;
        }

        int curW = Math.max(1, getWidth());
        int curH = Math.max(1, getHeight());
        int mx = (int) Math.round(e.getX() * (PANEL_WIDTH / (double) curW));
        int my = (int) Math.round(e.getY() * (PANEL_HEIGHT / (double) curH));
        System.out.println(mx + ", " + my);

        if ("RULES".equals(gameState)) {
            if (rulesPage < 3) {
                rulesPage++;
            } else {
                gameState = previousStateBeforeRules;
            }
            repaint();
            return;
        }

        if (viewingCard) {
            enterPreRoundCardFlow(deck.getCurrentCard());
            return;
        }

        if ("PRE_ROUND_CHOICE".equals(gameState)) {
            Card card = deck.getCurrentCard();
            Card.PreRoundChoice choice = (card != null) ? card.getCurrentPreRoundChoice() : null;
            int chosenSlot = 0;
            if (PRE_ROUND_OPT_1_BOX.contains(mx, my)) {
                chosenSlot = 1;
            } else if (PRE_ROUND_OPT_2_BOX.contains(mx, my)) {
                chosenSlot = 2;
            } else if (choice != null && choice.optionC != null && PRE_ROUND_OPT_3_BOX.contains(mx, my)) {
                chosenSlot = 3;
            }

            if (chosenSlot > 0 && card != null) {
                statusMessage = card.applyPreRoundChoice(chosenSlot, players, scoreboard);
                tracker.syncFromGame(players);
                if (card.hasPendingPreRoundChoices()) {
                    Card.PreRoundChoice nextChoice = card.getCurrentPreRoundChoice();
                    if (nextChoice != null) {
                        activePlayer = nextChoice.playerIndex + 1;
                        turn.setCurrentTurn(activePlayer);
                    }
                    repaint();
                } else {
                    activePlayer = 1;
                    turn.setCurrentTurn(1);
                    gameState = card.hasPreRoundActionSummary() ? "PRE_ROUND_ACTION" : "ROUND";
                    repaint();
                }
            }
            return;
        }

        if ("PRE_ROUND_ACTION".equals(gameState)) {
            if (PRE_ROUND_ACTION_CONTINUE_BOX.contains(mx, my)
                    || (mx >= 280 && mx <= 1640 && my >= 120 && my <= 900)) {
                activePlayer = 1;
                turn.setCurrentTurn(1);
                gameState = "ROUND";
                repaint();
            }
            return;
        }

        if ("ROUND".equals(gameState) && !playerFinishedRound[activePlayer - 1]
                && !players[activePlayer - 1].getPot().potExploded()) {
            int clickedRedSlot = redChipManager.findClickedSlot(activePlayer, mx, my);
            if (clickedRedSlot >= 0) {
                IngredientChip usedRed = redChipManager.removeRedChipAt(activePlayer, clickedRedSlot);
                if (usedRed != null) {
                    Player current = players[activePlayer - 1];
                    String effectNote = current.getPot().placeChipWithBookEffects(usedRed);
                    tracker.syncFromGame(players);
                    if (current.getPot().potExploded()) {
                        statusMessage = statusWithPlayer(activePlayer,
                                "Player " + activePlayer + " placed saved Red (" + usedRed.getVal()
                                        + ") and EXPLODED!" + effectNote);
                    } else {
                        statusMessage = statusWithPlayer(activePlayer,
                                "Player " + activePlayer + " placed saved Red (" + usedRed.getVal()
                                        + ") onto pot." + effectNote);
                    }
                    advanceToNextBrewerOrEndRound();
                }
                return;
            }
        }

        if ("ROUND_OVER".equals(gameState)) {
            enterScoringPhase();
            return;
        }

        if ("SCOREBOARD".equals(gameState)) {
            if (mx >= 1840 && mx <= 1900 && my >= 15 && my <= 85) {
                displayRules();
                return;
            }
            if (SCOREBOARD_CONTINUE_BOX.contains(mx, my)) {
                proceedFromScoreboard();
            }
            return;
        }

        if ("SCORING".equals(gameState)) {
            if (mx >= 1840 && mx <= 1900 && my >= 15 && my <= 85) {
                displayRules();
                return;
            }
            if (ScoringPhaseUI.ROLL_DICE_BOX.contains(mx, my)) {
                String[] msg = new String[1];
                boolean doneRollingAllLeaders = scoringUI.rollDiceForCurrentLeader(players, scoreboard, msg);
                statusMessage = msg[0];
                if (doneRollingAllLeaders) {
                    runEvaluationThenScoring();
                } else {
                    activePlayer = scoringUI.getCurrentLeaderPlayerNum();
                    turn.setCurrentTurn(activePlayer);
                    repaint();
                }
                return;
            }
            if (ScoringPhaseUI.CONTINUE_TO_BUYING_BOX.contains(mx, my)) {
                runEvaluationThenScoring();
                return;
            }
            return;
        }

        if ("EVALUATION".equals(gameState)) {
            if (EvaluationPhase.CONTINUE_EVAL_BOX.contains(mx, my)
                    || (mx >= 300 && mx <= 1620 && my >= 160 && my <= 900)) {
                continueAfterEvaluationScreen();
            }
            return;
        }

        if ("EVAL_CHOICE".equals(gameState)) {
            boolean clickedLeft =
                    EvaluationPhase.OPTION_LEFT_BOX.contains(mx, my);
            boolean clickedRight =
                    EvaluationPhase.OPTION_RIGHT_BOX.contains(mx, my);

            if (clickedLeft || clickedRight) {
                statusMessage = evaluationPhase.applyChoice(
                        clickedLeft, players, scoreboard);

                if (evaluationPhase.hasPendingChoices()) {
                    activePlayer =
                            evaluationPhase.getCurrentChoicePlayerNum();
                    turn.setCurrentTurn(activePlayer);
                    repaint();
                } else {
                    endRound();
                }
            }
            return;
        }

        if ("RUBY_CHOICE".equals(gameState)) {
            boolean choseDroplet =
                    RUBY_DROPLET_BOX.contains(mx, my);
            boolean choseFlask =
                    RUBY_FLASK_BOX.contains(mx, my);
            boolean choseSkip =
                    RUBY_SKIP_BOX.contains(mx, my);

            if (choseDroplet || choseFlask || choseSkip) {
                int pNum = rubyChoiceQueue.get(currentRubyChoiceIdx);
                Player rubyPlayer = players[pNum - 1];

                if (choseDroplet) {
                    if (rubyPlayer.buyDroplet()) {
                        statusMessage = "Player " + pNum
                                + " spent 2 rubies; droplet is now "
                                + tracker.getDroplets(players, pNum) + ".";
                    } else {
                        statusMessage = "Player " + pNum
                                + " could not advance droplet "
                                + "(insufficient rubies or at track end).";
                    }
                } else if (choseFlask) {
                    if (rubyPlayer.buyFlask()) {
                        statusMessage = "Player " + pNum
                                + " spent 2 rubies to refill flask.";
                    } else {
                        statusMessage = "Player " + pNum
                                + " could not refill flask "
                                + "(already full or insufficient rubies).";
                    }
                } else {
                    statusMessage = "Player " + pNum
                            + " kept their rubies.";
                }

                tracker.syncFromGame(players);

                currentRubyChoiceIdx++;

                if (currentRubyChoiceIdx < rubyChoiceQueue.size()) {
                    activePlayer =
                            rubyChoiceQueue.get(currentRubyChoiceIdx);
                    turn.setCurrentTurn(activePlayer);
                    repaint();
                } else {
                    finishPostBuyingRubyPhase();
                }
            }
            return;
        }

        if ("EXPLODED_CHOICE".equals(gameState)) {
            boolean choseVP = EXPLODED_VP_BOX.contains(mx, my);
            boolean choseShop = EXPLODED_SHOP_BOX.contains(mx, my);

            if (choseVP || choseShop) {
                int pNum =
                        explodedChoiceQueue.get(currentExplodedChoiceIdx);
                Pot pot = players[pNum - 1].getPot();

                int afterLastChipPos =
                        tracker.getFinalChipPotPosition(pot);

                int vpReward = afterLastChipPos > 0
                        ? pot.getVictoryPointsAt(afterLastChipPos)
                        : 0;

                if (choseVP) {
                    players[pNum - 1].addPoints(vpReward);
                    scoreboard.addPoints(pNum, vpReward);
                    canPlayerShop[pNum - 1] = false;

                    statusMessage = "Player " + pNum
                            + " chose +" + vpReward
                            + " VP and cannot shop.";
                } else {
                    canPlayerShop[pNum - 1] = true;
                    statusMessage = "Player " + pNum
                            + " chose to shop (no pot VP).";
                }

                currentExplodedChoiceIdx++;

                if (currentExplodedChoiceIdx
                        < explodedChoiceQueue.size()) {
                    activePlayer =
                            explodedChoiceQueue.get(currentExplodedChoiceIdx);
                    turn.setCurrentTurn(activePlayer);
                    repaint();
                } else {
                    enterBuyingPhaseOrDay9();
                }
            }
            return;
        }

        if ("BUYING".equals(gameState)) {
            if (mx >= 1840 && mx <= 1900
                    && my >= 15 && my <= 85) {
                displayRules();
                return;
            }

            if (BuyingPhaseUI.FINISH_BUYING_BOX.contains(mx, my)) {
                handleActionCommand("FINISH_BUYING");
                return;
            }

            BuyingPhaseUI.ShopOffer clickedOffer =
                    buyingUI.findOfferAt(mx, my);

            if (clickedOffer != null) {
                Player currentPlayer = players[activePlayer - 1];

                statusMessage = buyingUI.tryBuyOffer(
                        clickedOffer,
                        currentPlayer,
                        currentPlayer.getBag(),
                        activePlayer,
                        turn.getCurrentRound());

                tracker.syncFromGame(players);
                repaint();
                return;
            }
        }

        Buttons btn = new Buttons(mx, my, gameState);
        handleActionCommand(btn.action());
    }

    @Override
    public void mousePressed(MouseEvent e) {
    }

    @Override
    public void mouseReleased(MouseEvent e) {
    }

    @Override
    public void mouseEntered(MouseEvent e) {
    }

    @Override
    public void mouseExited(MouseEvent e) {
    }
}
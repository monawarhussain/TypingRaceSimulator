import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Write a description of class Typist here.
 *
 * Starter code generously abandoned by Ty Posaurus, your predecessor,
 * who typed with two fingers and considered that "good enough".
 * He left a sticky note: "the slide-back thing is optional probably".
 * It is not optional. Good luck.
 *
 * @author Mohammed Monawar Hussain
 * @version 4/12/2026
 */
public class Typist
{
    // Fields of class Typist
    // Hint: you will need six fields. Think carefully about their types.
    // One of them tracks how far along the passage the typist has reached.
    // Another tracks whether the typist is currently burnt out.
    // A third tracks HOW MANY turns of burnout remain (not just whether they are burnt out).
    // The remaining three should be fairly obvious.
    private String name;
    private char symbol;
    private String displaySymbol;
    private int progress;
    private boolean isBurntOut;
    private int burnout;
    private double accuracy;
    private boolean slidback;
    private String typingStyleName;
    private double styleAccuracyOffset;
    private double styleBurnoutMultiplier;
    private String keyboardTypeName;
    private double keyboardSpeedMultiplier;
    private double keyboardMistypeMultiplier;
    private boolean wristSupportOn;
    private boolean energyDrinkOn;
    private boolean noiseCancellingOn;
    private String sponsorName;
    private int keyboardUpgradeLevel;
    private int wristSupportUpgradeLevel;
    private double personalBestWpm;
    private List<RaceRecord> raceHistory;

    // Keep displayed/used accuracy stable at 2 decimal places.
    private static final int ACCURACY_SCALE = 100;
    private static final int KEYBOARD_UPGRADE_COST = 120;
    private static final int WRIST_SUPPORT_UPGRADE_COST = 90;

    // Constructor of class Typist
    /**
     * Constructor for objects of class Typist.
     * Creates a new typist with a given symbol, name, and accuracy rating.
     *
     * @param typistSymbol  a single Unicode character representing this typist (e.g. '①', '②', '③')
     * @param typistName    the name of the typist (e.g. "TURBOFINGERS")
     * @param typistAccuracy the typist's accuracy rating, between 0.0 and 1.0
     */
    public Typist(char typistSymbol, String typistName, double typistAccuracy)
    {
        try {
            if (typistAccuracy < 0.0 || typistAccuracy > 1.0) {
                throw new IllegalArgumentException("Accuracy must be between 0.0 and 1.0");
            }   
            symbol = typistSymbol;
            displaySymbol = String.valueOf(typistSymbol);
            name = typistName;
            accuracy = typistAccuracy;
            progress = 0;
            isBurntOut = false;
            burnout = 0;
            slidback = false;
            typingStyleName = "Unassigned";
            styleAccuracyOffset = 0.0;
            styleBurnoutMultiplier = 1.0;
            keyboardTypeName = "Standard";
            keyboardSpeedMultiplier = 1.0;
            keyboardMistypeMultiplier = 1.0;
            wristSupportOn = false;
            energyDrinkOn = false;
            noiseCancellingOn = false;
            sponsorName = "Independent";
            keyboardUpgradeLevel = 0;
            wristSupportUpgradeLevel = 0;
            personalBestWpm = 0.0;
            raceHistory = new ArrayList<RaceRecord>();
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    // Methods of class Typist

    /**
     * Sets this typist into a burnout state for a given number of turns.
     * A burnt-out typist cannot type until their burnout has worn off.
     *
     * @param turns the number of turns the burnout will last
     */
    public void burnOut(int turns)
    {
        try {
            if (turns < 0) {
                throw new IllegalArgumentException("Turns must be a non-negative integer");
            }
            burnout = turns;
            isBurntOut = turns > 0;
            slidback = false;
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        
    }

    /**
     * Reduces the remaining burnout counter by one turn.
     * When the counter reaches zero, the typist recovers automatically.
     * Has no effect if the typist is not currently burnt out.
     */
    public void recoverFromBurnout()
    {
        if (isBurntOut){
            if (burnout == 0){
                isBurntOut = false;
            }
            else {
                burnout = burnout - 1;
                isBurntOut = true;
            }
        }
    }

    /**
     * Returns the typist's accuracy rating.
     *
     * @return accuracy as a double between 0.0 and 1.0
     */
    public double getAccuracy()
    {
        try {
            if (accuracy < 0.0 || accuracy > 1.0) {
                throw new IllegalArgumentException("Accuracy must be between 0.0 and 1.0");
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        return accuracy; // placeholder - replace with correct implementation
    }

    /**
     * Returns the typist's current progress through the passage.
     * Progress is measured in characters typed correctly so far.
     * Note: this value can decrease if the typist mistypes.
     *
     * @return progress as a non-negative integer
     */
    public int getProgress()
    {
        try {
            if (progress < 0) {
                throw new IllegalArgumentException("Progress cannot be negative");
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        return progress; // placeholder - replace with correct implementation
    }

    /**
     * Returns the name of the typist.
     *
     * @return the typist's name as a String
     */
    public String getName()
    {
        try {
            if (name == null || name.isEmpty()) {
                throw new IllegalArgumentException("Name cannot be null or empty");
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        return name; // placeholder - replace with correct implementation
    }

    /**
     * Returns the character symbol used to represent this typist.
     *
     * @return the typist's symbol as a char
     */
    public char getSymbol()
    {
        try {
            if (symbol == '\0') {
                throw new IllegalArgumentException("Symbol cannot be null");
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        if (displaySymbol != null && !displaySymbol.isEmpty())
        {
            return displaySymbol.charAt(0);
        }
        return symbol; // placeholder - replace with correct implementation
    }

    /**
     * Returns the full display symbol used to render this typist.
     * Supports emoji and multi-char graphemes.
     *
     * @return display symbol text
     */
    public String getDisplaySymbol()
    {
        if (displaySymbol == null || displaySymbol.trim().isEmpty())
        {
            return String.valueOf(symbol);
        }
        return displaySymbol;
    }

    /**
     * Returns the number of turns of burnout remaining.
     * Returns 0 if the typist is not currently burnt out.
     *
     * @return burnout turns remaining as a non-negative integer
     */
    public int getBurnoutTurnsRemaining()
    {         
        try {
            if (burnout < 0) {
                throw new IllegalArgumentException("Burnout turns cannot be negative");
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        return burnout; // placeholder - replace with correct implementation
    }

    /**
     * Returns true if the typist slid back on their most recent turn, false otherwise.
     *
     * @return true if slid back, false otherwise
     */
    public boolean getSlidBack()
    {
        return slidback;
    }

    /**
     * Resets the typist to their initial state, ready for a new race.
     * Progress returns to zero, burnout is cleared entirely.
     */
    public void resetToStart()
    {
        progress = 0;
        burnout = 0;
        isBurntOut = false;
        slidback = false;
    }

    /**
     * Returns true if this typist is currently burnt out, false otherwise.
     *
     * @return true if burnt out
     */
    public boolean isBurntOut()
    {
        try {
            if (burnout < 0) {
                throw new IllegalArgumentException("Burnout turns cannot be negative");
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        return isBurntOut; // placeholder - replace with correct implementation
    }

    /**
     * Advances the typist forward by one character along the passage.
     * Should only be called when the typist is not burnt out.
     */
    public void typeCharacter()
    {
        try {
            if (isBurntOut() == false){
                progress += 1;
                slidback = false;
                if (accuracy < 1.0) {
                    setAccuracy(accuracy + 0.02);
                }
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    /**
     * Moves the typist backwards by a given number of characters (a mistype).
     * Progress cannot go below zero — the typist cannot slide off the start.
     *
     * @param amount the number of characters to slide back (must be positive)
     */
    public void slideBack(int amount)
    {
        try {
            if (amount <= 0) {
                throw new IllegalArgumentException("Amount must be a positive integer");
            }

            if (amount < progress){
                progress = progress - amount;
                slidback = true;
            }
            else {
                progress = 0;
            }

            if (accuracy > 0.0){
                setAccuracy(accuracy - 0.03);
            }
        }
        catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        
    }

    /**
     * Sets the accuracy rating of the typist.
     * Values below 0.0 should be set to 0.0; values above 1.0 should be set to 1.0.
     *
     * @param newAccuracy the new accuracy rating
     */
    public void setAccuracy(double newAccuracy)
    {
        double clampedAccuracy = newAccuracy;

        if (clampedAccuracy < 0.0) {
            clampedAccuracy = 0.0;
        }
        else if (clampedAccuracy > 1.0) {
            clampedAccuracy = 1.0;
        }

        accuracy = Math.round(clampedAccuracy * ACCURACY_SCALE) / (double) ACCURACY_SCALE;
    }

    /**
     * Sets the symbol used to represent this typist.
     *
     * @param newSymbol the new symbol character
     */
    public void setSymbol(char newSymbol)
    {
        try {
            if (newSymbol == '\0') {
                throw new IllegalArgumentException("Symbol cannot be null");
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        symbol = newSymbol;
        displaySymbol = String.valueOf(newSymbol);
    }

    /**
     * Sets a custom display symbol for this typist.
     *
     * @param newDisplaySymbol custom symbol or emoji
     */
    public void setDisplaySymbol(String newDisplaySymbol)
    {
        if (newDisplaySymbol == null)
        {
            return;
        }

        String trimmed = newDisplaySymbol.trim();
        if (trimmed.isEmpty())
        {
            return;
        }

        displaySymbol = trimmed;
        symbol = trimmed.charAt(0);
    }

    /**
     * Sets the typist name.
     *
     * @param newName new typist name
     */
    public void setName(String newName)
    {
        if (newName == null)
        {
            return;
        }

        String trimmed = newName.trim();
        if (trimmed.isEmpty())
        {
            return;
        }

        name = trimmed;
    }

    /**
     * Assigns a typing style profile to this typist.
     * Style affects only effective accuracy and burnout tendency in the race.
     *
     * @param styleName name of the style
     */
    public void setTypingStyle(String styleName)
    {
        if (styleName == null)
        {
            styleName = "";
        }

        if ("Touch Typist".equals(styleName))
        {
            typingStyleName = "Touch Typist";
            styleAccuracyOffset = 0.08;
            styleBurnoutMultiplier = 1.15;
        }
        else if ("Hunt & Peck".equals(styleName))
        {
            typingStyleName = "Hunt & Peck";
            styleAccuracyOffset = -0.08;
            styleBurnoutMultiplier = 0.75;
        }
        else if ("Phone Thumbs".equals(styleName))
        {
            typingStyleName = "Phone Thumbs";
            styleAccuracyOffset = -0.02;
            styleBurnoutMultiplier = 1.05;
        }
        else if ("Voice-to-Text".equals(styleName))
        {
            typingStyleName = "Voice-to-Text";
            styleAccuracyOffset = 0.12;
            styleBurnoutMultiplier = 1.40;
        }
        else
        {
            typingStyleName = "Unassigned";
            styleAccuracyOffset = 0.0;
            styleBurnoutMultiplier = 1.0;
        }
    }

    /**
     * Returns the label of the currently selected typing style.
     *
     * @return typing style label
     */
    public String getTypingStyle()
    {
        return typingStyleName;
    }

    /**
     * Returns the style-based accuracy offset used by the race simulator.
     *
     * @return style accuracy offset
     */
    public double getStyleAccuracyOffset()
    {
        return styleAccuracyOffset;
    }

    /**
     * Returns the style-based burnout multiplier used by the race simulator.
     *
     * @return burnout multiplier
     */
    public double getStyleBurnoutMultiplier()
    {
        double reductionFactor = 1.0 - (0.10 * wristSupportUpgradeLevel);
        if (reductionFactor < 0.50)
        {
            reductionFactor = 0.50;
        }
        return styleBurnoutMultiplier * reductionFactor;
    }

    /**
     * Assigns a keyboard profile to this typist.
     * Keyboard affects speed and mistype tendency only.
     *
     * @param keyboardType name of the keyboard type
     */
    public void setKeyboardType(String keyboardType)
    {
        if (keyboardType == null)
        {
            keyboardType = "";
        }

        if ("Mechanical".equals(keyboardType))
        {
            keyboardTypeName = "Mechanical";
            keyboardSpeedMultiplier = 1.15;
            keyboardMistypeMultiplier = 0.90;
        }
        else if ("Membrane".equals(keyboardType))
        {
            keyboardTypeName = "Membrane";
            keyboardSpeedMultiplier = 0.95;
            keyboardMistypeMultiplier = 1.05;
        }
        else if ("Touchscreen".equals(keyboardType))
        {
            keyboardTypeName = "Touchscreen";
            keyboardSpeedMultiplier = 0.90;
            keyboardMistypeMultiplier = 1.20;
        }
        else if ("Stenography".equals(keyboardType))
        {
            keyboardTypeName = "Stenography";
            keyboardSpeedMultiplier = 1.35;
            keyboardMistypeMultiplier = 0.80;
        }
        else
        {
            keyboardTypeName = "Standard";
            keyboardSpeedMultiplier = 1.0;
            keyboardMistypeMultiplier = 1.0;
        }
    }

    /**
     * Returns this typist's keyboard type label.
     *
     * @return keyboard label
     */
    public String getKeyboardType()
    {
        return keyboardTypeName;
    }

    /**
     * Returns the keyboard speed multiplier used by the race simulator.
     *
     * @return keyboard speed multiplier
     */
    public double getKeyboardSpeedMultiplier()
    {
        return keyboardSpeedMultiplier + (0.05 * keyboardUpgradeLevel);
    }

    /**
     * Returns the keyboard mistype multiplier used by the race simulator.
     *
     * @return keyboard mistype multiplier
     */
    public double getKeyboardMistypeMultiplier()
    {
        double adjusted = keyboardMistypeMultiplier - (0.04 * keyboardUpgradeLevel);
        if (adjusted < 0.60)
        {
            adjusted = 0.60;
        }
        return adjusted;
    }

    /**
     * Assigns a sponsor profile to this typist.
     *
     * @param sponsor selected sponsor name
     */
    public void setSponsor(String sponsor)
    {
        if (sponsor == null || sponsor.trim().isEmpty())
        {
            sponsorName = "Independent";
            return;
        }
        sponsorName = sponsor.trim();
    }

    /**
     * Returns the active sponsor name.
     *
     * @return sponsor label
     */
    public String getSponsor()
    {
        return sponsorName;
    }

    /**
     * Sets accessory selections for this typist.
     *
     * @param wristSupport true if wrist support is enabled
     * @param energyDrink true if energy drink is enabled
     * @param noiseCancelling true if noise-cancelling headphones are enabled
     */
    public void setAccessories(boolean wristSupport, boolean energyDrink, boolean noiseCancelling)
    {
        wristSupportOn = wristSupport;
        energyDrinkOn = energyDrink;
        noiseCancellingOn = noiseCancelling;
    }

    /**
     * Returns true when wrist support is enabled.
     *
     * @return accessory state
     */
    public boolean hasWristSupport()
    {
        return wristSupportOn;
    }

    /**
     * Returns true when energy drink is enabled.
     *
     * @return accessory state
     */
    public boolean hasEnergyDrink()
    {
        return energyDrinkOn;
    }

    /**
     * Returns true when noise-cancelling headphones are enabled.
     *
     * @return accessory state
     */
    public boolean hasNoiseCancellingHeadphones()
    {
        return noiseCancellingOn;
    }

    /**
     * Returns a short text summary of enabled accessories.
     *
     * @return accessory summary
     */
    public String getAccessorySummary()
    {
        StringBuilder summary = new StringBuilder();

        if (wristSupportOn)
        {
            summary.append("Wrist Support");
        }
        if (energyDrinkOn)
        {
            if (summary.length() > 0)
            {
                summary.append(", ");
            }
            summary.append("Energy Drink");
        }
        if (noiseCancellingOn)
        {
            if (summary.length() > 0)
            {
                summary.append(", ");
            }
            summary.append("Noise-Cancelling");
        }

        if (summary.length() == 0)
        {
            return "None";
        }

        return summary.toString();
    }

    /**
     * Adds a completed-race record to this typist's history.
     *
     * @param record race record to append
     */
    public void addRaceRecord(RaceRecord record)
    {
        if (record == null)
        {
            return;
        }

        raceHistory.add(record);
        if (record.getWpm() > personalBestWpm)
        {
            personalBestWpm = record.getWpm();
        }
    }

    /**
     * Returns this typist's personal best WPM across all races.
     *
     * @return personal best WPM
     */
    public double getPersonalBestWpm()
    {
        return personalBestWpm;
    }

    /**
     * Returns an immutable view of this typist's race history.
     *
     * @return race history list
     */
    public List<RaceRecord> getRaceHistory()
    {
        return Collections.unmodifiableList(raceHistory);
    }

    /**
     * Returns cumulative leaderboard points across this typist's race history.
     *
     * @return total points earned
     */
    public int getTotalPoints()
    {
        int totalPoints = 0;
        for (int i = 0; i < raceHistory.size(); i++)
        {
            totalPoints += raceHistory.get(i).getPointsAwarded();
        }
        return totalPoints;
    }

    /**
     * Returns total earnings accumulated across all recorded races.
     *
     * @return cumulative earnings
     */
    public int getTotalEarnings()
    {
        int totalEarnings = 0;
        for (int i = 0; i < raceHistory.size(); i++)
        {
            totalEarnings += raceHistory.get(i).getEarningsAwarded();
        }
        return totalEarnings;
    }

    /**
     * Returns currently unspent coins after upgrade investments.
     *
     * @return available coins
     */
    public int getAvailableCoins()
    {
        int available = getTotalEarnings() - getUpgradeInvestment();
        if (available < 0)
        {
            return 0;
        }
        return available;
    }

    /**
     * Attempts to buy the keyboard upgrade.
     *
     * @return true when purchase succeeds
     */
    public boolean purchaseKeyboardUpgrade()
    {
        if (getAvailableCoins() < KEYBOARD_UPGRADE_COST)
        {
            return false;
        }
        keyboardUpgradeLevel += 1;
        return true;
    }

    /**
     * Attempts to buy the wrist-support upgrade.
     *
     * @return true when purchase succeeds
     */
    public boolean purchaseWristSupportUpgrade()
    {
        if (getAvailableCoins() < WRIST_SUPPORT_UPGRADE_COST)
        {
            return false;
        }
        wristSupportUpgradeLevel += 1;
        return true;
    }

    /**
     * Returns keyboard upgrade level.
     *
     * @return keyboard upgrade level
     */
    public int getKeyboardUpgradeLevel()
    {
        return keyboardUpgradeLevel;
    }

    /**
     * Returns wrist support upgrade level.
     *
     * @return wrist upgrade level
     */
    public int getWristSupportUpgradeLevel()
    {
        return wristSupportUpgradeLevel;
    }

    /**
     * Restores both upgrade levels from persisted profile data.
     *
     * @param keyboardLevel keyboard upgrade level to restore
     * @param wristLevel wrist support upgrade level to restore
     */
    public void setUpgradeLevels(int keyboardLevel, int wristLevel)
    {
        if (keyboardLevel < 0)
        {
            keyboardLevel = 0;
        }
        if (wristLevel < 0)
        {
            wristLevel = 0;
        }

        keyboardUpgradeLevel = keyboardLevel;
        wristSupportUpgradeLevel = wristLevel;
    }

    /**
     * Returns total invested upgrade coins.
     *
     * @return total investment
     */
    public int getUpgradeInvestment()
    {
        return (keyboardUpgradeLevel * KEYBOARD_UPGRADE_COST)
            + (wristSupportUpgradeLevel * WRIST_SUPPORT_UPGRADE_COST);
    }

    /**
     * Returns all titles currently earned by this typist.
     *
     * @return immutable list of earned titles
     */
    public List<String> getEarnedTitles()
    {
        List<String> titles = new ArrayList<String>();

        if (hasConsecutiveWins(3))
        {
            titles.add("Speed Demon");
        }

        if (hasBurnoutFreeStreak(5))
        {
            titles.add("Iron Fingers");
        }

        return Collections.unmodifiableList(titles);
    }

    /**
     * Returns a display-ready title summary.
     *
     * @return comma-separated titles or "None"
     */
    public String getTitleSummary()
    {
        List<String> titles = getEarnedTitles();
        if (titles.isEmpty())
        {
            return "None";
        }

        StringBuilder summary = new StringBuilder();
        for (int i = 0; i < titles.size(); i++)
        {
            if (i > 0)
            {
                summary.append(", ");
            }
            summary.append(titles.get(i));
        }
        return summary.toString();
    }

    /**
     * Returns true when this typist has achieved the required number of consecutive wins.
     */
    private boolean hasConsecutiveWins(int requiredWins)
    {
        int streak = 0;

        for (int i = 0; i < raceHistory.size(); i++)
        {
            if (raceHistory.get(i).getPosition() == 1)
            {
                streak += 1;
                if (streak >= requiredWins)
                {
                    return true;
                }
            }
            else
            {
                streak = 0;
            }
        }

        return false;
    }

    /**
     * Returns true when this typist has completed the required number of burnout-free races in a row.
     */
    private boolean hasBurnoutFreeStreak(int requiredRaces)
    {
        int streak = 0;

        for (int i = 0; i < raceHistory.size(); i++)
        {
            if (raceHistory.get(i).getBurnoutCount() == 0)
            {
                streak += 1;
                if (streak >= requiredRaces)
                {
                    return true;
                }
            }
            else
            {
                streak = 0;
            }
        }

        return false;
    }

    /**
     * Clears all stored race history and resets personal best.
     */
    public void clearRaceHistory()
    {
        raceHistory.clear();
        personalBestWpm = 0.0;
        keyboardUpgradeLevel = 0;
        wristSupportUpgradeLevel = 0;
    }

    /**
     * Replaces race history with a new list and recalculates personal best.
     *
     * @param history replacement history records
     */
    public void replaceRaceHistory(List<RaceRecord> history)
    {
        clearRaceHistory();

        if (history == null)
        {
            return;
        }

        for (int i = 0; i < history.size(); i++)
        {
            addRaceRecord(history.get(i));
        }

        applyProgressionFromHistory();
    }

    /**
     * Restores persistent progression fields from recorded races.
     */
    private void applyProgressionFromHistory()
    {
        for (int i = 0; i < raceHistory.size(); i++)
        {
            RaceRecord record = raceHistory.get(i);
            if (record.getKeyboardUpgradeLevel() > keyboardUpgradeLevel)
            {
                keyboardUpgradeLevel = record.getKeyboardUpgradeLevel();
            }
            if (record.getWristSupportUpgradeLevel() > wristSupportUpgradeLevel)
            {
                wristSupportUpgradeLevel = record.getWristSupportUpgradeLevel();
            }
            if (record.getSponsorName() != null && !record.getSponsorName().trim().isEmpty())
            {
                sponsorName = record.getSponsorName();
            }
        }
    }

    /**
     * A historical metric snapshot for one completed race.
     */
    public static class RaceRecord
    {
        private int raceNumber;
        private int position;
        private int pointsAwarded;
        private int earningsAwarded;
        private double wpm;
        private double accuracyPercent;
        private int burnoutCount;
        private double accuracyBefore;
        private double accuracyAfter;
        private int keyboardUpgradeLevel;
        private int wristSupportUpgradeLevel;
        private String sponsorName;

        public RaceRecord(
            int raceNumber,
            int position,
            int pointsAwarded,
            int earningsAwarded,
            double wpm,
            double accuracyPercent,
            int burnoutCount,
            double accuracyBefore,
            double accuracyAfter,
            int keyboardUpgradeLevel,
            int wristSupportUpgradeLevel,
            String sponsorName)
        {
            this.raceNumber = raceNumber;
            this.position = position;
            this.pointsAwarded = pointsAwarded;
            this.earningsAwarded = earningsAwarded;
            this.wpm = wpm;
            this.accuracyPercent = accuracyPercent;
            this.burnoutCount = burnoutCount;
            this.accuracyBefore = accuracyBefore;
            this.accuracyAfter = accuracyAfter;
            this.keyboardUpgradeLevel = keyboardUpgradeLevel;
            this.wristSupportUpgradeLevel = wristSupportUpgradeLevel;
            this.sponsorName = sponsorName == null ? "Independent" : sponsorName;
        }

        public RaceRecord(
            int raceNumber,
            int position,
            int pointsAwarded,
            int earningsAwarded,
            double wpm,
            double accuracyPercent,
            int burnoutCount,
            double accuracyBefore,
            double accuracyAfter)
        {
            this(
                raceNumber,
                position,
                pointsAwarded,
                earningsAwarded,
                wpm,
                accuracyPercent,
                burnoutCount,
                accuracyBefore,
                accuracyAfter,
                0,
                0,
                "Independent"
            );
        }

        /**
         * Backward-compatible constructor for older call sites/history payloads.
         */
        public RaceRecord(
            int raceNumber,
            int position,
            double wpm,
            double accuracyPercent,
            int burnoutCount,
            double accuracyBefore,
            double accuracyAfter)
        {
            this(raceNumber, position, 0, 0, wpm, accuracyPercent, burnoutCount, accuracyBefore, accuracyAfter);
        }

        public int getRaceNumber()
        {
            return raceNumber;
        }

        public int getPosition()
        {
            return position;
        }

        public int getPointsAwarded()
        {
            return pointsAwarded;
        }

        public int getEarningsAwarded()
        {
            return earningsAwarded;
        }

        public double getWpm()
        {
            return wpm;
        }

        public double getAccuracyPercent()
        {
            return accuracyPercent;
        }

        public int getBurnoutCount()
        {
            return burnoutCount;
        }

        public double getAccuracyBefore()
        {
            return accuracyBefore;
        }

        public double getAccuracyAfter()
        {
            return accuracyAfter;
        }

        public double getAccuracyDelta()
        {
            return accuracyAfter - accuracyBefore;
        }

        public int getKeyboardUpgradeLevel()
        {
            return keyboardUpgradeLevel;
        }

        public int getWristSupportUpgradeLevel()
        {
            return wristSupportUpgradeLevel;
        }

        public String getSponsorName()
        {
            return sponsorName;
        }
    }
}

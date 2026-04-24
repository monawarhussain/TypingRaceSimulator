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
    private int progress;
    private boolean isBurntOut;
    private int burnout;
    private double accuracy;
    private boolean slidback;

    // Keep displayed/used accuracy stable at 2 decimal places.
    private static final int ACCURACY_SCALE = 100;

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
            name = typistName;
            accuracy = typistAccuracy;
            progress = 0;
            isBurntOut = false;
            burnout = 0;
            slidback = false;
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
        return symbol; // placeholder - replace with correct implementation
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
    }
}

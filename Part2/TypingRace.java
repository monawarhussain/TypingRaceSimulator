import java.util.concurrent.TimeUnit;
import java.lang.Math;
import javax.swing.*;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.nio.charset.StandardCharsets;

/**
 * A typing race simulation. Three typists race to complete a passage of text,
 * advancing character by character — or sliding backwards when they mistype.
 *
 * Originally written by Ty Posaurus, who left this project to "focus on his
 * two-finger technique". He assured us the code was "basically done".
 * We have found evidence to the contrary.
 *
 * @author TyPosaurus
 * @version 0.7 (the other 0.3 is left as an exercise for the reader)
 */
public class TypingRace
{
    private int passageLength;   // Total characters in the passage to type
    private String passageText;
    private Typist[] typists;
    private int seatCount;
    private JFrame raceFrame;
    private JEditorPane raceDisplay;
    private JLabel resultLabel;
    private JLabel resultLabel2;
    private boolean autocorrectOn;
    private boolean caffeineModeOn;
    private boolean nightShiftOn;
    private boolean rankImpactOn;
    private int turnCount;
    private int raceCounter;
    private boolean raceInProgress;
    private Map<String, List<Typist.RaceRecord>> persistedHistoryByKey;
    private Map<String, int[]> persistedUpgradeLevelsByKey;
    private double[] rankImpactBurnoutMultipliers;
    private boolean isFirstRaceOfSession;

    private static final String SHORT_PASSAGE = "The quick brown fox jumps over the lazy dog";
    private static final String MEDIUM_PASSAGE = "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua.";
    private static final String LONG_PASSAGE = "As the sun dipped below the horizon, casting a warm golden glow across the tranquil sea, a solitary figure stood on the shore, lost in thought. The gentle waves lapped at their feet, whispering secrets of distant lands and forgotten dreams. In that moment, time seemed to stand still, and the world was filled with endless possibilities.";

    // Accuracy thresholds for mistype and burnout events
    // (Ty tuned these values "by feel". They may need adjustment.)
    private static final double MISTYPE_BASE_CHANCE = 0.3;
    private static final int    SLIDE_BACK_AMOUNT   = 2;
    private static final int    BURNOUT_DURATION     = 3;
    private static final int    MIN_SEAT_COUNT       = 2;
    private static final int    MAX_SEAT_COUNT       = 6;
    private static final String[] TYPING_STYLE_OPTIONS = {
        "Touch Typist", "Hunt & Peck", "Phone Thumbs", "Voice-to-Text"
    };
    private static final String[] KEYBOARD_TYPE_OPTIONS = {
        "Mechanical", "Membrane", "Touchscreen", "Stenography"
    };
    private static final String HISTORY_FILE_NAME = "typing_race_history.txt";
    private static final int FIRST_PLACE_POINTS = 3;
    private static final int SECOND_PLACE_POINTS = 2;
    private static final int THIRD_PLACE_POINTS = 1;
    private static final int FIRST_PLACE_PRIZE = 180;
    private static final int SECOND_PLACE_PRIZE = 120;
    private static final int THIRD_PLACE_PRIZE = 75;
    private static final int PARTICIPATION_PRIZE = 40;
    private static final double SPEED_BONUS_WPM_THRESHOLD = 45.0;
    private static final int SPEED_BONUS_PER_WPM = 4;
    private static final int BURNOUT_PENALTY_PER_EVENT = 20;
    private static final int SPONSOR_BONUS_KEYCORP = 50;
    private static final int SPONSOR_BONUS_VELOCITY = 45;
    private static final int SPONSOR_BONUS_ENDURANCE = 40;
    private static final String[] SPONSOR_OPTIONS = {
        "Independent",
        "KeyCorp",
        "Velocity Drinks",
        "Endurance Labs"
    };
    private static final int KEYBOARD_UPGRADE_COST = 120;
    private static final int WRIST_UPGRADE_COST = 90;

    private static final String[] COMPLETED_COLORS = {
        "#0d47a1", "#1b5e20", "#b71c1c", "#4a148c", "#e65100", "#004d40"
    };
    private static final String[] COMPLETED_BACKGROUNDS = {
        "#bbdefb", "#c8e6c9", "#ffcdd2", "#e1bee7", "#ffe0b2", "#b2dfdb"
    };

    /**
     * Constructor for objects of class TypingRace.
     * Sets up the race with a passage of the given length.
     * Initially there are no typists seated.
     *
     * @param passageLength the number of characters in the passage to type
     */
    public TypingRace(int passageLength)
    {
        this.passageLength = passageLength;
        this.passageText = SHORT_PASSAGE;
        this.seatCount = 3;
        this.typists = new Typist[MAX_SEAT_COUNT];
        this.autocorrectOn = false;
        this.caffeineModeOn = false;
        this.nightShiftOn = false;
        this.rankImpactOn = false;
        this.turnCount = 0;
        this.raceCounter = 0;
        this.raceInProgress = false;
        this.persistedHistoryByKey = new HashMap<String, List<Typist.RaceRecord>>();
        this.persistedUpgradeLevelsByKey = new HashMap<String, int[]>();
        this.rankImpactBurnoutMultipliers = new double[MAX_SEAT_COUNT];
        this.isFirstRaceOfSession = true;
        loadPersistedHistory();
    }

    /**
     * Ensures GUI creation happens on Swing's event dispatch thread.
     */
    private void initialiseGuiOnEdt()
    {
        if (raceFrame != null)
        {
            return;
        }

        try
        {
            SwingUtilities.invokeAndWait(new Runnable()
            {
                public void run()
                {
                    initialiseGui();
                }
            });
        }
        catch (Exception e)
        {
            initialiseGui();
        }
    }

    /**
     * Creates the GUI used to display the race state.
     */
    private void initialiseGui()
    {
        raceFrame = new JFrame("Typing Race Simulator");
        raceFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel rootPanel = new JPanel();
        rootPanel.setLayout(new BoxLayout(rootPanel, BoxLayout.Y_AXIS));
        rootPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JMenuBar menuBar = new JMenuBar();

        JMenu raceMenu = new JMenu("Race");
        JMenuItem backToBeginningItem = new JMenuItem("Back To Beginning");
        backToBeginningItem.addActionListener(e ->
        {
            if (raceInProgress)
            {
                JOptionPane.showMessageDialog(
                    raceFrame,
                    "Cannot reset while a race is running.",
                    "Race In Progress",
                    JOptionPane.WARNING_MESSAGE
                );
                return;
            }
            resetToBeginningView();
            startRaceAsync();
        });
        raceMenu.add(backToBeginningItem);
        menuBar.add(raceMenu);

        JMenu statsMenu = new JMenu("Stats");
        JMenuItem allPlayersItem = new JMenuItem("All Players (All-Time)");
        allPlayersItem.addActionListener(e -> showAllPlayersStatsDialog());
        JMenuItem resetPlayerStatsItem = new JMenuItem("Reset Player Stats...");
        resetPlayerStatsItem.addActionListener(e -> promptResetPlayerStats());
        JMenuItem deletePlayerItem = new JMenuItem("Delete Player...");
        deletePlayerItem.addActionListener(e -> promptDeletePlayerProfile());
        JMenuItem resetAllStatsItem = new JMenuItem("Reset All Stats...");
        resetAllStatsItem.addActionListener(e -> promptResetAllStats());
        JMenuItem deleteAllPlayersItem = new JMenuItem("Delete All Players...");
        deleteAllPlayersItem.addActionListener(e -> promptDeleteAllPlayers());
        statsMenu.add(allPlayersItem);
        statsMenu.addSeparator();
        statsMenu.add(resetPlayerStatsItem);
        statsMenu.add(deletePlayerItem);
        statsMenu.addSeparator();
        statsMenu.add(resetAllStatsItem);
        statsMenu.add(deleteAllPlayersItem);
        menuBar.add(statsMenu);
        raceFrame.setJMenuBar(menuBar);

        raceDisplay = new JEditorPane();
        raceDisplay.setContentType("text/html");
        raceDisplay.setEditable(false);
        raceDisplay.setText("<html><body style='font-family: monospace;'>Race not started yet...</body></html>");

        JScrollPane scrollPane = new JScrollPane(raceDisplay);
        resultLabel = new JLabel("Click Run to start the simulation.");
        resultLabel2 = new JLabel(" ");
        resultLabel.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));
        resultLabel2.setBorder(BorderFactory.createEmptyBorder(0, 8, 8, 8));

        JPanel statusPanel = new JPanel();
        statusPanel.setLayout(new BoxLayout(statusPanel, BoxLayout.Y_AXIS));
        statusPanel.add(resultLabel);
        statusPanel.add(resultLabel2);

        rootPanel.add(scrollPane);
        rootPanel.add(statusPanel);
        raceFrame.setContentPane(rootPanel);
        raceFrame.pack();

        // Provide a large default window so the full simulator is visible
        // without requiring maximize.
        raceFrame.setSize(1200, 750);

        raceFrame.setLocationRelativeTo(null);
        raceFrame.setVisible(true);
    }

    /**
     * Seats a typist at the given seat number.
     *
     * @param theTypist  the typist to seat
     * @param seatNumber the seat to place them in (1-6)
     */
    public void addTypist(Typist theTypist, int seatNumber)
    {
        if (seatNumber >= 1 && seatNumber <= MAX_SEAT_COUNT)
        {
            typists[seatNumber - 1] = theTypist;
        }
        else
        {
            setResultLabelText("Cannot seat typist at seat " + seatNumber + " - there is no such seat.", "");
        }
    }

    /**
     * Starts the typing race.
     * All typists are reset to the beginning, then the simulation runs
     * turn by turn until one typist completes the full passage.
     *
     * Note from Ty: "I didn't bother printing the winner at the end,
     * you can probably figure that out yourself."
     */
    public void startRace()
    {
        if (raceInProgress)
        {
            setResultLabelText("Race already in progress.", "Please wait for this race to finish.");
            return;
        }

        raceInProgress = true;

        try
        {
            chooseModifiers();
            chooseSeatCount();
            choosePassage();
            seedMissingTypists();

            initialiseGuiOnEdt();
            setResultLabelText(
                "Passage length: " + passageLength + " chars",
                "Typing race in progress with " + seatCount + " typists."
            );

            if (!ensureRaceReady())
            {
                return;
            }

            chooseTypistProfiles();

            boolean finished = false;
            int[] correctKeystrokes = new int[seatCount];
            int[] mistypeKeystrokes = new int[seatCount];
            int[] burnoutCounts = new int[seatCount];

        // Reset all typists to the start of the passage
        // (Ty was in a hurry here)
        for (int i = 0; i < seatCount; i++)
        {
            typists[i].resetToStart();
        }

        if (nightShiftOn)
        {
            for (int i = 0; i < seatCount; i++)
            {
                typists[i].setAccuracy(typists[i].getAccuracy() - 0.05);
            }
        }

        double[] raceStartAccuracies = new double[seatCount];
        for (int i = 0; i < seatCount; i++)
        {
            raceStartAccuracies[i] = typists[i].getAccuracy();
        }

        long raceStartTimeMs = System.currentTimeMillis();

        while (!finished)
        {
            turnCount += 1;

            // Advance each typist by one turn
            for (int i = 0; i < seatCount; i++)
            {
                advanceTypist(typists[i], i, correctKeystrokes, mistypeKeystrokes, burnoutCounts);
            }

            // Print the current state of the race
            printRace();

            // Check if any typist has finished the passage
            for (int i = 0; i < seatCount; i++)
            {
                if (raceFinishedBy(typists[i]))
                {
                    finished = true;
                    typists[i].setAccuracy(typists[i].getAccuracy() + 0.05);
                }
            }

            // Wait 200ms between turns so the animation is visible
            try {
                TimeUnit.MILLISECONDS.sleep(200);
            } catch (Exception e) {}
        }

        long raceDurationMs = System.currentTimeMillis() - raceStartTimeMs;
        if (raceDurationMs <= 0)
        {
            raceDurationMs = 1;
        }

        raceCounter += 1;
        int[] finalPositions = calculateRacePositions();
        double[] raceWpm = new double[seatCount];
        double[] raceAccuracyPercent = new double[seatCount];
        int[] raceEarnings = new int[seatCount];

        for (int i = 0; i < seatCount; i++)
        {
            raceWpm[i] = calculateWpm(correctKeystrokes[i], raceDurationMs);

            int totalKeystrokes = correctKeystrokes[i] + mistypeKeystrokes[i];
            if (totalKeystrokes == 0)
            {
                raceAccuracyPercent[i] = 0.0;
            }
            else
            {
                raceAccuracyPercent[i] = (correctKeystrokes[i] * 100.0) / totalKeystrokes;
            }

            raceEarnings[i] = calculateRaceEarnings(
                typists[i],
                finalPositions[i],
                raceWpm[i],
                burnoutCounts[i]
            );

            typists[i].addRaceRecord(new Typist.RaceRecord(
                raceCounter,
                finalPositions[i],
                getPointsForPosition(finalPositions[i]),
                raceEarnings[i],
                raceWpm[i],
                raceAccuracyPercent[i],
                burnoutCounts[i],
                raceStartAccuracies[i],
                typists[i].getAccuracy(),
                typists[i].getKeyboardUpgradeLevel(),
                typists[i].getWristSupportUpgradeLevel(),
                typists[i].getSponsor()
            ));
        }

        offerUpgradePurchases();

        updatePersistenceCacheFromCurrentTypists();
        savePersistedHistory();

            // TODO (Task 2a): Print the winner's name here
            endMessage(raceStartAccuracies);
            showPerformanceReport(raceDurationMs, raceWpm, raceAccuracyPercent, burnoutCounts, raceStartAccuracies, finalPositions, raceEarnings);
            offerComparisonView();
        }
        finally
        {
            raceInProgress = false;
        }
    }

    /**
     * Ensures all active seats have a typist so customization can proceed.
     */
    private void seedMissingTypists()
    {
        for (int i = 0; i < seatCount; i++)
        {
            if (typists[i] == null)
            {
                char symbol = (char) ('\u2460' + i);
                String name = "PLAYER_" + (i + 1);
                typists[i] = new Typist(symbol, name, 0.60);
            }
        }
    }

    /**
     * Resets the display and current typists to the initial pre-race state.
     */
    private void resetToBeginningView()
    {
        turnCount = 0;

        for (int i = 0; i < seatCount; i++)
        {
            if (typists[i] != null)
            {
                typists[i].resetToStart();
            }
        }

        setResultLabelText("Click Run to start the simulation.", " ");

        SwingUtilities.invokeLater(new Runnable()
        {
            public void run()
            {
                if (raceDisplay != null)
                {
                    raceDisplay.setText("<html><body style='font-family: monospace;'>Race not started yet...</body></html>");
                    raceDisplay.setCaretPosition(0);
                }
            }
        });
    }

    /**
     * Starts a new race on a background thread so the EDT remains responsive.
     */
    private void startRaceAsync()
    {
        Thread raceThread = new Thread(new Runnable()
        {
            public void run()
            {
                startRace();
            }
        });
        raceThread.setName("TypingRace-Runner");
        raceThread.start();
    }

    /**
     * Lets each active typist choose a typing style profile.
     */
    private void chooseTypistProfiles()
    {
        for (int i = 0; i < seatCount; i++)
        {
            final int seatIndex = i;
            final Typist currentTypist = typists[i];
            boolean confirmed = false;

            while (!confirmed)
            {
                final String[] selectedName = new String[1];
                final String[] selectedSymbol = new String[1];
                final String[] selectedStyle = new String[1];
                final String[] selectedKeyboard = new String[1];
                final String[] selectedSponsor = new String[1];
                final boolean[] selectedWristSupport = new boolean[1];
                final boolean[] selectedEnergyDrink = new boolean[1];
                final boolean[] selectedNoiseCancelling = new boolean[1];
                final boolean[] roundConfirmed = new boolean[] {false};

                try
                {
                    SwingUtilities.invokeAndWait(new Runnable()
                    {
                        public void run()
                        {
                            JTextField nameField = new JTextField(currentTypist.getName(), 14);
                            JTextField symbolField = new JTextField(currentTypist.getDisplaySymbol(), 6);
                            JComboBox<String> styleBox = new JComboBox<String>(TYPING_STYLE_OPTIONS);
                            JComboBox<String> keyboardBox = new JComboBox<String>(KEYBOARD_TYPE_OPTIONS);
                            JComboBox<String> sponsorBox = new JComboBox<String>(SPONSOR_OPTIONS);
                            sponsorBox.setSelectedItem(currentTypist.getSponsor());
                            JCheckBox wristSupportBox = new JCheckBox("Wrist Support (shorter burnout)", currentTypist.hasWristSupport());
                            JCheckBox energyDrinkBox = new JCheckBox("Energy Drink (strong start, weaker finish)", currentTypist.hasEnergyDrink());
                            JCheckBox noiseCancellingBox = new JCheckBox("Noise-Cancelling Headphones (fewer mistypes)", currentTypist.hasNoiseCancellingHeadphones());
                            JLabel economyLabel = new JLabel(
                                "Coins: " + currentTypist.getAvailableCoins()
                                + " | Keyboard Upgrades: " + currentTypist.getKeyboardUpgradeLevel()
                                + " | Wrist Upgrades: " + currentTypist.getWristSupportUpgradeLevel()
                            );

                            JTextArea impactArea = new JTextArea(10, 44);
                            impactArea.setEditable(false);
                            impactArea.setLineWrap(true);
                            impactArea.setWrapStyleWord(true);
                            impactArea.setOpaque(false);
                            impactArea.setText(buildImpactSummary(
                                styleBox.getSelectedItem().toString(),
                                keyboardBox.getSelectedItem().toString(),
                                wristSupportBox.isSelected(),
                                energyDrinkBox.isSelected(),
                                noiseCancellingBox.isSelected()
                            ));

                            Runnable refreshImpact = () -> impactArea.setText(buildImpactSummary(
                                styleBox.getSelectedItem().toString(),
                                keyboardBox.getSelectedItem().toString(),
                                wristSupportBox.isSelected(),
                                energyDrinkBox.isSelected(),
                                noiseCancellingBox.isSelected()
                            ));

                            styleBox.addActionListener(e -> refreshImpact.run());
                            keyboardBox.addActionListener(e -> refreshImpact.run());
                            wristSupportBox.addActionListener(e -> refreshImpact.run());
                            energyDrinkBox.addActionListener(e -> refreshImpact.run());
                            noiseCancellingBox.addActionListener(e -> refreshImpact.run());

                            JPanel chooserPanel = new JPanel();
                            chooserPanel.setLayout(new BoxLayout(chooserPanel, BoxLayout.Y_AXIS));
                            chooserPanel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

                            chooserPanel.add(new JLabel("Name:"));
                            chooserPanel.add(nameField);
                            chooserPanel.add(Box.createVerticalStrut(4));
                            chooserPanel.add(new JLabel("Symbol / Emoji:"));
                            chooserPanel.add(symbolField);
                            chooserPanel.add(Box.createVerticalStrut(4));
                            chooserPanel.add(new JLabel("Typing Style:"));
                            chooserPanel.add(styleBox);
                            chooserPanel.add(Box.createVerticalStrut(4));
                            chooserPanel.add(new JLabel("Keyboard Type:"));
                            chooserPanel.add(keyboardBox);
                            chooserPanel.add(Box.createVerticalStrut(4));
                            chooserPanel.add(new JLabel("Sponsor:"));
                            chooserPanel.add(sponsorBox);
                            chooserPanel.add(new JLabel("Sponsor Deal: " + getSponsorDealText(sponsorBox.getSelectedItem().toString())));
                            chooserPanel.add(economyLabel);
                            chooserPanel.add(Box.createVerticalStrut(4));
                            chooserPanel.add(new JLabel("Accessories (optional):"));
                            chooserPanel.add(wristSupportBox);
                            chooserPanel.add(energyDrinkBox);
                            chooserPanel.add(noiseCancellingBox);
                            chooserPanel.add(Box.createVerticalStrut(6));
                            chooserPanel.add(new JLabel("Attribute Impact:"));
                            JScrollPane impactScrollPane = new JScrollPane(impactArea);
                            chooserPanel.add(impactScrollPane);

                            int result = JOptionPane.showConfirmDialog(
                                raceFrame,
                                chooserPanel,
                                "Typist Setup",
                                JOptionPane.OK_CANCEL_OPTION,
                                JOptionPane.QUESTION_MESSAGE
                            );

                            if (result != JOptionPane.OK_OPTION)
                            {
                                JOptionPane.showMessageDialog(
                                    raceFrame,
                                    "Each typist needs name, symbol, style and keyboard before the race can start.",
                                    "Typist Setup Required",
                                    JOptionPane.WARNING_MESSAGE
                                );
                                return;
                            }

                            String typedName = nameField.getText() == null ? "" : nameField.getText().trim();
                            String typedSymbol = symbolField.getText() == null ? "" : symbolField.getText().trim();
                            if (typedName.isEmpty() || typedSymbol.isEmpty())
                            {
                                JOptionPane.showMessageDialog(
                                    raceFrame,
                                    "Name and symbol cannot be empty.",
                                    "Typist Setup Required",
                                    JOptionPane.WARNING_MESSAGE
                                );
                                return;
                            }

                            if (isDuplicateNameInConfiguredSeats(typedName, seatIndex))
                            {
                                JOptionPane.showMessageDialog(
                                    raceFrame,
                                    "That name is already used by another typist. Please choose a unique name.",
                                    "Duplicate Name",
                                    JOptionPane.WARNING_MESSAGE
                                );
                                return;
                            }

                            selectedName[0] = typedName;
                            selectedSymbol[0] = typedSymbol;
                            selectedStyle[0] = styleBox.getSelectedItem().toString();
                            selectedKeyboard[0] = keyboardBox.getSelectedItem().toString();
                            selectedSponsor[0] = sponsorBox.getSelectedItem().toString();
                            selectedWristSupport[0] = wristSupportBox.isSelected();
                            selectedEnergyDrink[0] = energyDrinkBox.isSelected();
                            selectedNoiseCancelling[0] = noiseCancellingBox.isSelected();
                            roundConfirmed[0] = true;
                        }
                    });
                }
                catch (Exception e)
                {
                    selectedName[0] = currentTypist.getName();
                    selectedSymbol[0] = currentTypist.getDisplaySymbol();
                    selectedStyle[0] = TYPING_STYLE_OPTIONS[0];
                    selectedKeyboard[0] = KEYBOARD_TYPE_OPTIONS[0];
                    selectedSponsor[0] = SPONSOR_OPTIONS[0];
                    selectedWristSupport[0] = false;
                    selectedEnergyDrink[0] = false;
                    selectedNoiseCancelling[0] = false;
                    roundConfirmed[0] = true;
                }

                if (roundConfirmed[0])
                {
                    currentTypist.setName(selectedName[0]);
                    currentTypist.setDisplaySymbol(selectedSymbol[0]);
                    currentTypist.setTypingStyle(selectedStyle[0]);
                    currentTypist.setKeyboardType(selectedKeyboard[0]);
                    currentTypist.setAccessories(
                        selectedWristSupport[0],
                        selectedEnergyDrink[0],
                        selectedNoiseCancelling[0]
                    );
                    boolean wasExistingPlayer = hasExistingHistory(currentTypist);
                    applyPersistedHistoryToTypist(currentTypist);
                    
                    // Set sponsor AFTER loading history so UI selection takes precedence
                    currentTypist.setSponsor(selectedSponsor[0]);
                    
                    // Show upgrade status on first race for returning players
                    if (isFirstRaceOfSession && wasExistingPlayer)
                    {
                        showPlayerUpgrades(currentTypist);
                    }
                    
                    confirmed = true;
                }
            }
        }

        if (isFirstRaceOfSession)
        {
            isFirstRaceOfSession = false;
        }
    }

    /**
     * Returns true if the provided name is already used by an earlier configured seat.
     * Comparison is case-insensitive after trimming.
     *
     * @param name candidate typist name
     * @param currentSeatIndex seat index currently being configured
     * @return true when duplicate exists
     */
    private boolean isDuplicateNameInConfiguredSeats(String name, int currentSeatIndex)
    {
        String candidate = name == null ? "" : name.trim();
        if (candidate.isEmpty())
        {
            return false;
        }

        for (int i = 0; i < currentSeatIndex; i++)
        {
            if (typists[i] == null)
            {
                continue;
            }

            String existingName = typists[i].getName();
            if (existingName != null && candidate.equalsIgnoreCase(existingName.trim()))
            {
                return true;
            }
        }

        return false;
    }

    /**
     * Verifies that all seats have a typist before the race starts.
     *
     * @return true when race can start
     */
    private boolean ensureRaceReady()
    {
        for (int i = 0; i < seatCount; i++)
        {
            if (typists[i] == null)
            {
                setResultLabelText("Race cannot start until seats 1 to " + seatCount + " are filled.", "");
                return false;
            }
        }
        return true;
    }

    /**
     * Lets the user enable or disable global race modifiers.
     */
    private void chooseModifiers()
    {
        autocorrectOn = askYesNo("Enable Autocorrect?", "When enabled, slide-back is reduced by half.");
        caffeineModeOn = askYesNo("Enable Caffeine Mode?", "First 10 turns are faster, then burnout risk increases.");
        nightShiftOn = askYesNo("Enable Night Shift?", "Everyone starts slightly less accurate.");
    }

    /**
     * Prompts a yes/no question and returns the user's choice.
     *
     * @param title dialog title
     * @param message dialog message
     * @return true for yes, false for no or cancel
     */
    private boolean askYesNo(String title, String message)
    {
        final boolean[] choice = new boolean[] {false};

        try
        {
            SwingUtilities.invokeAndWait(new Runnable()
            {
                public void run()
                {
                    int result = JOptionPane.showConfirmDialog(
                        null,
                        message,
                        title,
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE
                    );
                    choice[0] = (result == JOptionPane.YES_OPTION);
                }
            });
        }
        catch (Exception e)
        {
            choice[0] = false;
        }

        return choice[0];
    }

    /**
     * Lets the user choose how many typists will compete.
     */
    private void chooseSeatCount()
    {
        boolean confirmed = false;

        while (!confirmed)
        {
            final int[] selectedSeatCount = new int[] {seatCount};
            final boolean[] roundConfirmed = new boolean[] {false};

            try
            {
                SwingUtilities.invokeAndWait(new Runnable()
                {
                    public void run()
                    {
                        Integer[] options = {2, 3, 4, 5, 6};
                        Object selection = JOptionPane.showInputDialog(
                            null,
                            "How many typists should compete?",
                            "Seat Count",
                            JOptionPane.QUESTION_MESSAGE,
                            null,
                            options,
                            Integer.valueOf(seatCount)
                        );

                        if (selection == null)
                        {
                            JOptionPane.showMessageDialog(
                                null,
                                "Choose a seat count between 2 and 6.",
                                "Seat Count Required",
                                JOptionPane.WARNING_MESSAGE
                            );
                            return;
                        }

                        selectedSeatCount[0] = Integer.parseInt(selection.toString());
                        roundConfirmed[0] = true;
                    }
                });
            }
            catch (Exception e)
            {
                selectedSeatCount[0] = 3;
                roundConfirmed[0] = true;
            }

            if (roundConfirmed[0]
                && selectedSeatCount[0] >= MIN_SEAT_COUNT
                && selectedSeatCount[0] <= MAX_SEAT_COUNT)
            {
                seatCount = selectedSeatCount[0];
                confirmed = true;
            }
        }
    }

    /**
     * Lets the user pick short/medium/long passages or enter custom text.
     * The selected text length becomes the race track length.
     */
    private void choosePassage()
    {
        final String[] chosenPassage = new String[1];
        boolean confirmed = false;

        while (!confirmed)
        {
            final boolean[] roundConfirmed = new boolean[] {false};

            try
            {
                SwingUtilities.invokeAndWait(new Runnable()
                {
                    public void run()
                    {
                        String[] options = {"Short", "Medium", "Long", "Custom"};
                        Object selection = JOptionPane.showInputDialog(
                            raceFrame,
                            "Choose a passage:",
                            "Passage Selection",
                            JOptionPane.QUESTION_MESSAGE,
                            null,
                            options,
                            options[0]
                        );

                        if (selection == null)
                        {
                            JOptionPane.showMessageDialog(
                                raceFrame,
                                "You must choose a passage before the race can start.",
                                "Passage Required",
                                JOptionPane.WARNING_MESSAGE
                            );
                            return;
                        }
                        else if ("Short".equals(selection.toString()))
                        {
                            chosenPassage[0] = SHORT_PASSAGE;
                            roundConfirmed[0] = true;
                        }
                        else if ("Medium".equals(selection.toString()))
                        {
                            chosenPassage[0] = MEDIUM_PASSAGE;
                            roundConfirmed[0] = true;
                        }
                        else if ("Long".equals(selection.toString()))
                        {
                            chosenPassage[0] = LONG_PASSAGE;
                            roundConfirmed[0] = true;
                        }
                        else
                        {
                            JTextArea inputArea = new JTextArea(6, 45);
                            inputArea.setLineWrap(true);
                            inputArea.setWrapStyleWord(true);
                            int result = JOptionPane.showConfirmDialog(
                                raceFrame,
                                new JScrollPane(inputArea),
                                "Enter custom passage",
                                JOptionPane.OK_CANCEL_OPTION,
                                JOptionPane.PLAIN_MESSAGE
                            );

                            if (result == JOptionPane.OK_OPTION)
                            {
                                String customPassage = normalizePassage(inputArea.getText());
                                if (customPassage.length() > 0)
                                {
                                    chosenPassage[0] = customPassage;
                                    roundConfirmed[0] = true;
                                }
                                else
                                {
                                    JOptionPane.showMessageDialog(
                                        raceFrame,
                                        "Custom passage cannot be empty.",
                                        "Passage Required",
                                        JOptionPane.WARNING_MESSAGE
                                    );
                                }
                            }
                            else
                            {
                                JOptionPane.showMessageDialog(
                                    raceFrame,
                                    "You must choose a passage before the race can start.",
                                    "Passage Required",
                                    JOptionPane.WARNING_MESSAGE
                                );
                            }
                        }
                    }
                });
            }
            catch (Exception e)
            {
                chosenPassage[0] = SHORT_PASSAGE;
                roundConfirmed[0] = true;
            }

            confirmed = roundConfirmed[0];
        }

        passageText = normalizePassage(chosenPassage[0]);
        passageLength = passageText.length();
    }

    /**
     * Normalizes custom passage text into a single-line race track.
     *
     * @param rawPassage user-provided or predefined passage
     * @return normalized passage text
     */
    private String normalizePassage(String rawPassage)
    {
        if (rawPassage == null)
        {
            return "";
        }

        String cleaned = rawPassage.replace('\n', ' ').replace('\r', ' ').trim();
        cleaned = cleaned.replaceAll("\\s+", " ");
        return cleaned;
    }

    /**
     * Delivers the final message.
     * congratulates the winner(s) and tells them their final accuracy.
     * Method by Monawar.
     * @param initialAccuracies
     */
    private void endMessage(double[] initialAccuracies){
        int winningTypistCount = 0;

        // Determines the length of the winningTypists and winningAccuracies array
        for (int i = 0; i < seatCount; i++) {
            if (raceFinishedBy(typists[i])){
                winningTypistCount += 1;
            }
        }

        // Creates the winningTypists and winningAccuracies arrays
        Typist[] winningTypists = new Typist[winningTypistCount];
        double[] winningAccuracies = new double[winningTypistCount];
        
        // Populates the winningTypists and winningAccuracies arrays
        int winnerIndex = 0;
        for (int j = 0; j < seatCount; j++){
            if (raceFinishedBy(typists[j])){
                winningTypists[winnerIndex] = typists[j];
                winningAccuracies[winnerIndex] = initialAccuracies[j];
                winnerIndex += 1;
            }
        }

        // Delivers appropriate message for whoever wins
        if (winningTypists.length > 1){
            StringBuilder winnersText = new StringBuilder();
            StringBuilder accuracyText = new StringBuilder("Final accuracies: ");
            for (int i = 0; i < winningTypists.length - 2; i++){
                winnersText.append(winningTypists[i].getName()).append(", ");
            }  
            winnersText.append(winningTypists[winningTypists.length - 2].getName())
                .append(" and ")
                .append(winningTypists[winningTypists.length - 1].getName())
                .append("!");
            for (int i = 0; i < winningAccuracies.length; i++){
                accuracyText.append(winningTypists[i].getName())
                    .append(" ")
                    .append(winningTypists[i].getAccuracy())
                    .append(" (from ")
                    .append(winningAccuracies[i])
                    .append(")");
                if (i < winningAccuracies.length - 1)
                {
                    accuracyText.append(" | ");
                }
            }
            setResultLabelText("And the winners are... " + winnersText.toString(), accuracyText.toString());
        }
        else {
            setResultLabelText("And the winner is... " + winningTypists[0].getName() + "!", "Final accuracy: " + winningTypists[0].getAccuracy() + " (Improved from " + winningAccuracies[0] + ")");
        }
    }

    /**
     * Calculates the race ranking by final progress, breaking ties by accuracy.
     *
     * @return per-typist finishing positions (1 = best)
     */
    private int[] calculateRacePositions()
    {
        int[] positions = new int[seatCount];

        for (int i = 0; i < seatCount; i++)
        {
            int rank = 1;
            for (int j = 0; j < seatCount; j++)
            {
                if (i == j)
                {
                    continue;
                }

                int iProgress = typists[i].getProgress();
                int jProgress = typists[j].getProgress();

                if (jProgress > iProgress)
                {
                    rank += 1;
                }
                else if (jProgress == iProgress && typists[j].getAccuracy() > typists[i].getAccuracy())
                {
                    rank += 1;
                }
            }
            positions[i] = rank;
        }

        return positions;
    }

    /**
     * Calculates words per minute from correct keystrokes and elapsed time.
     *
     * @param correctKeystrokes total correct keystrokes
     * @param elapsedMs elapsed race duration in milliseconds
     * @return words per minute
     */
    private double calculateWpm(int correctKeystrokes, long elapsedMs)
    {
        double minutes = elapsedMs / 60000.0;
        if (minutes <= 0.0)
        {
            return 0.0;
        }

        double wordsTyped = correctKeystrokes / 5.0;
        return wordsTyped / minutes;
    }

    /**
     * Shows a detailed per-race performance report and trends.
     * Includes a summary table, graphical bars, and historical trends for each typist.
     * @param raceDurationMs total duration of the race in milliseconds
     * @param raceWpm array of WPM values for each typist
     * @param raceAccuracyPercent array of accuracy percentages for each typist
     * @param burnoutCounts array of burnout counts for each typist
     * @param raceStartAccuracies array of starting accuracies for each typist (to calculate changes)
     * @param positions array of finishing positions for each typist (1 = best)
     */
    private void showPerformanceReport(long raceDurationMs, double[] raceWpm, double[] raceAccuracyPercent, int[] burnoutCounts, double[] raceStartAccuracies, int[] positions, int[] raceEarnings)
    {
        StringBuilder report = new StringBuilder();
        report.append("<html><body style='font-family:Segoe UI,Arial,sans-serif;padding:8px;'>");
        report.append("<h2 style='margin-top:0;'>Race ").append(raceCounter).append(" Performance Summary</h2>");
        report.append("<div style='margin-bottom:8px;'>Race duration: ")
            .append(formatDouble(raceDurationMs / 1000.0))
            .append(" seconds</div>");

        report.append("<table border='1' cellspacing='0' cellpadding='5' style='border-collapse:collapse;font-size:12px;'>");
        report.append("<tr style='background:#f2f2f2;'>")
            .append("<th>Typist</th><th>Position</th><th>Points</th><th>Total Points</th><th>Race Earnings</th><th>Total Earnings</th><th>Titles</th><th>WPM</th><th>Accuracy %</th><th>Burnouts</th><th>Accuracy Change</th><th>Personal Best WPM</th>")
            .append("</tr>");

        for (int i = 0; i < seatCount; i++)
        {
            double accuracyAfter = typists[i].getAccuracy();
            double delta = accuracyAfter - raceStartAccuracies[i];
            int awardedPoints = getPointsForPosition(positions[i]);
            int totalPoints = typists[i].getTotalPoints();
            int totalCoins = typists[i].getTotalEarnings();
            String titleSummary = typists[i].getTitleSummary();

            report.append("<tr>")
                .append("<td>").append(escapeHtml(typists[i].getDisplaySymbol() + " " + typists[i].getName())).append("</td>")
                .append("<td>").append(positions[i]).append("</td>")
                .append("<td>").append(awardedPoints).append("</td>")
                .append("<td>").append(totalPoints).append("</td>")
                .append("<td>").append(raceEarnings[i]).append("</td>")
                .append("<td>").append(totalCoins).append("</td>")
                .append("<td>").append(escapeHtml(titleSummary)).append("</td>")
                .append("<td>").append(formatDouble(raceWpm[i])).append("</td>")
                .append("<td>").append(formatDouble(raceAccuracyPercent[i])).append("%</td>")
                .append("<td>").append(burnoutCounts[i]).append("</td>")
                .append("<td>").append(formatSigned(delta)).append(" (from ").append(formatDouble(raceStartAccuracies[i])).append(" to ").append(formatDouble(accuracyAfter)).append(")</td>")
                .append("<td>").append(formatDouble(typists[i].getPersonalBestWpm())).append("</td>")
                .append("</tr>");
        }
        report.append("</table>");

        report.append(buildGlobalLeaderboardHtml());
            report.append(buildFinancialLeaderboardHtml());

        report.append("<h3 style='margin-bottom:4px;'>Graphical Snapshot</h3>");
        double maxWpm = 1.0;
        for (int i = 0; i < seatCount; i++)
        {
            if (raceWpm[i] > maxWpm)
            {
                maxWpm = raceWpm[i];
            }
        }

        for (int i = 0; i < seatCount; i++)
        {
            report.append("<div style='margin:5px 0;padding:6px;border:1px solid #ddd;border-radius:6px;'>")
                .append("<b>").append(escapeHtml(typists[i].getDisplaySymbol() + " " + typists[i].getName())).append("</b><br/>")
                .append("WPM ").append(formatDouble(raceWpm[i]))
                .append(buildBar(raceWpm[i], maxWpm, 260, "#1976d2"))
                .append("Accuracy ").append(formatDouble(raceAccuracyPercent[i])).append("%")
                .append(buildBar(raceAccuracyPercent[i], 100.0, 260, "#2e7d32"))
                .append("</div>");
        }

        report.append("<h3 style='margin-bottom:4px;'>Historical Trends</h3>");
        for (int i = 0; i < seatCount; i++)
        {
            List<Typist.RaceRecord> history = typists[i].getRaceHistory();
            report.append("<div style='margin:6px 0;padding:6px;border:1px solid #ddd;border-radius:6px;'>")
                .append("<b>").append(escapeHtml(typists[i].getDisplaySymbol() + " " + typists[i].getName())).append("</b>")
                .append("<br/>Races: ").append(history.size())
                .append("<br/>WPM trend: ").append(escapeHtml(buildMetricTrend(history, "WPM")))
                .append("<br/>Accuracy trend: ").append(escapeHtml(buildMetricTrend(history, "Accuracy")))
                .append("<br/>Burnout trend: ").append(escapeHtml(buildMetricTrend(history, "Burnout")))
                .append("</div>");
        }

        report.append("</body></html>");

        JEditorPane reportPane = new JEditorPane("text/html", report.toString());
        reportPane.setEditable(false);
        reportPane.setCaretPosition(0);
        JScrollPane scrollPane = new JScrollPane(reportPane);
        JDialog reportDialog = new JDialog(raceFrame, "Performance Metrics", true);
        reportDialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        reportDialog.setContentPane(scrollPane);
        reportDialog.setSize(980, 540);
        reportDialog.setLocationRelativeTo(raceFrame);
        reportDialog.setVisible(true);
    }

    /**
     * Offers an optional side-by-side comparison view for selected typists.
     */
    private void offerComparisonView()
    {
        if (!askYesNo("Comparison View", "Open side-by-side typist comparison?"))
        {
            return;
        }

        final String[] metricOptions = {
            "Points", "Earnings", "WPM", "Accuracy %", "Burnout Count", "Accuracy Change", "Personal Best WPM"
        };
        final String[] selectedMetric = new String[1];
        final int[][] selectedIndexes = new int[1][];

        try
        {
            SwingUtilities.invokeAndWait(new Runnable()
            {
                public void run()
                {
                    Object metric = JOptionPane.showInputDialog(
                        raceFrame,
                        "Choose a metric to compare:",
                        "Comparison Metric",
                        JOptionPane.QUESTION_MESSAGE,
                        null,
                        metricOptions,
                        metricOptions[0]
                    );

                    if (metric == null)
                    {
                        return;
                    }

                    selectedMetric[0] = metric.toString();

                    String[] names = new String[seatCount];
                    for (int i = 0; i < seatCount; i++)
                    {
                        names[i] = typists[i].getDisplaySymbol() + " " + typists[i].getName();
                    }

                    JList<String> typistList = new JList<String>(names);
                    typistList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
                    typistList.setVisibleRowCount(Math.min(seatCount, 6));

                    int result = JOptionPane.showConfirmDialog(
                        raceFrame,
                        new JScrollPane(typistList),
                        "Select Two or More Typists",
                        JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.QUESTION_MESSAGE
                    );

                    if (result != JOptionPane.OK_OPTION)
                    {
                        return;
                    }

                    selectedIndexes[0] = typistList.getSelectedIndices();
                }
            });
        }
        catch (Exception e)
        {
            return;
        }

        if (selectedMetric[0] == null || selectedIndexes[0] == null || selectedIndexes[0].length < 2)
        {
            JOptionPane.showMessageDialog(
                raceFrame,
                "Pick at least two typists to compare.",
                "Comparison Skipped",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        StringBuilder comparison = new StringBuilder();
        comparison.append("<html><body style='font-family:Segoe UI,Arial,sans-serif;padding:8px;'>")
            .append("<h2 style='margin-top:0;'>Comparison: ")
            .append(escapeHtml(selectedMetric[0]))
            .append("</h2>")
            .append("<table border='1' cellspacing='0' cellpadding='5' style='border-collapse:collapse;'>")
            .append("<tr style='background:#f2f2f2;'><th>Typist</th><th>Value</th><th>Recent Trend</th></tr>");

        for (int k = 0; k < selectedIndexes[0].length; k++)
        {
            int idx = selectedIndexes[0][k];
            Typist typist = typists[idx];
            Typist.RaceRecord latest = getLatestRecord(typist);
            String value = formatComparisonValue(typist, latest, selectedMetric[0]);
            String trend = buildMetricTrend(typist.getRaceHistory(), selectedMetric[0]);

            comparison.append("<tr><td>")
                .append(escapeHtml(typist.getDisplaySymbol() + " " + typist.getName()))
                .append("</td><td>")
                .append(escapeHtml(value))
                .append("</td><td>")
                .append(escapeHtml(trend))
                .append("</td></tr>");
        }

        comparison.append("</table></body></html>");
        JEditorPane comparePane = new JEditorPane("text/html", comparison.toString());
        comparePane.setEditable(false);
        JScrollPane comparisonScroll = new JScrollPane(comparePane);
        comparisonScroll.setSize(760, 380);
        JOptionPane.showMessageDialog(raceFrame, comparisonScroll, "Typist Comparison", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Returns the latest race record for a typist.
     * @param typist the typist whose record to retrieve
     * @return the most recent RaceRecord or null if no history exists
     */
    private Typist.RaceRecord getLatestRecord(Typist typist)
    {
        List<Typist.RaceRecord> history = typist.getRaceHistory();
        if (history.isEmpty())
        {
            return null;
        }
        return history.get(history.size() - 1);
    }

    /**
     * Formats metric value for the comparison table.
     * @param typist the typist whose metric to format
     * @param latest the latest race record for the typist
     * @param metric the metric being compared (e.g. "WPM", "Accuracy %", "Points")
     * @return formatted string representation of the metric value, or "N/A" if not applicable
     */
    private String formatComparisonValue(Typist typist, Typist.RaceRecord latest, String metric)
    {
        if ("Personal Best WPM".equals(metric))
        {
            return formatDouble(typist.getPersonalBestWpm());
        }
        if (latest == null)
        {
            return "N/A";
        }
        if ("Points".equals(metric))
        {
            return String.valueOf(latest.getPointsAwarded());
        }
        if ("Earnings".equals(metric))
        {
            return String.valueOf(latest.getEarningsAwarded());
        }
        if ("WPM".equals(metric))
        {
            return formatDouble(latest.getWpm());
        }
        if ("Accuracy %".equals(metric))
        {
            return formatDouble(latest.getAccuracyPercent()) + "%";
        }
        if ("Burnout Count".equals(metric))
        {
            return String.valueOf(latest.getBurnoutCount());
        }
        if ("Accuracy Change".equals(metric))
        {
            return formatSigned(latest.getAccuracyDelta());
        }
        return "N/A";
    }

    /**
     * Builds a compact trend line from race history for a metric.
     * @param history the race history for the typist
     * @param metric the metric for which to build the trend
     * @return a string representing the trend
     */
    private String buildMetricTrend(List<Typist.RaceRecord> history, String metric)
    {
        if (history.isEmpty())
        {
            return "No races yet";
        }

        StringBuilder trend = new StringBuilder();
        int start = Math.max(0, history.size() - 6);
        for (int i = start; i < history.size(); i++)
        {
            Typist.RaceRecord record = history.get(i);
            if (trend.length() > 0)
            {
                trend.append(" -> ");
            }

            if ("WPM".equals(metric) || "Personal Best WPM".equals(metric))
            {
                trend.append("R").append(record.getRaceNumber()).append(": ").append(formatDouble(record.getWpm()));
            }
            else if ("Points".equals(metric))
            {
                trend.append("R").append(record.getRaceNumber()).append(": ").append(record.getPointsAwarded());
            }
            else if ("Earnings".equals(metric))
            {
                trend.append("R").append(record.getRaceNumber()).append(": ").append(record.getEarningsAwarded());
            }
            else if ("Accuracy".equals(metric) || "Accuracy %".equals(metric))
            {
                trend.append("R").append(record.getRaceNumber()).append(": ").append(formatDouble(record.getAccuracyPercent())).append("%");
            }
            else if ("Burnout".equals(metric) || "Burnout Count".equals(metric))
            {
                trend.append("R").append(record.getRaceNumber()).append(": ").append(record.getBurnoutCount());
            }
            else if ("Accuracy Change".equals(metric))
            {
                trend.append("R").append(record.getRaceNumber()).append(": ").append(formatSigned(record.getAccuracyDelta()));
            }
        }
        return trend.toString();
    }

    /**
     * Formats numbers to two decimals for UI output.
     * @param value the number to format
     * @return formatted string with two decimal places
     */
    private String formatDouble(double value)
    {
        return String.format("%.2f", value);
    }

    /**
     * Formats signed decimal values for UI output.
     * @param value the number to format
     * @return formatted string with a "+" sign for positive values and two decimal places
     */
    private String formatSigned(double value)
    {
        if (value >= 0)
        {
            return "+" + formatDouble(value);
        }
        return formatDouble(value);
    }

    /**
     * Builds a simple horizontal bar for visual metric comparison.
     * @param value the metric value to represent
     * @param maxValue the maximum value for scaling the bar
     * @param maxPixelWidth the maximum pixel width of the bar
     * @param color the color of the filled portion of the bar
     * @return HTML string representing the bar
     */
    private String buildBar(double value, double maxValue, int maxPixelWidth, String color)
    {
        int width = 0;
        if (maxValue > 0)
        {
            width = (int) Math.round((value / maxValue) * maxPixelWidth);
        }
        if (width < 0)
        {
            width = 0;
        }

        return "<div style='margin:2px 0 6px 0;background:#eceff1;height:10px;width:" + maxPixelWidth + "px;'>"
            + "<div style='height:10px;width:" + width + "px;background:" + color + ";'></div></div>";
    }

    /**
     * Creates a stable persistence key for a typist identity.
     * @param typist the typist for whom to create the key
     * @return a string key combining the typist's display symbol and name
     */
    private String getTypistKey(Typist typist)
    {
        return typist.getDisplaySymbol() + "||" + typist.getName();
    }

    /**
     * Applies persisted history to a typist after name/symbol selection.
     * If a player with the same name exists but different symbol,
     * updates the symbol and loads that player's history.
     * @param typist the typist to whom to apply the persisted history
     */
    private void applyPersistedHistoryToTypist(Typist typist)
    {
        String currentKey = getTypistKey(typist);
        List<Typist.RaceRecord> persistedHistory = persistedHistoryByKey.get(currentKey);
        int[] persistedLevels = getPersistedUpgradeLevels(currentKey);

        // Exact match found
        if (persistedHistory != null)
        {
            typist.replaceRaceHistory(cloneHistory(persistedHistory));
            typist.setUpgradeLevels(persistedLevels[0], persistedLevels[1]);
            return;
        }

        // Try to find an existing player with the same name but different symbol
        String typistName = typist.getName();
        String existingKeyWithSameName = findPlayerKeyByName(typistName);

        if (existingKeyWithSameName != null)
        {
            // Found a player with the same name but different symbol
            List<Typist.RaceRecord> existingHistory = persistedHistoryByKey.get(existingKeyWithSameName);
            if (existingHistory != null)
            {
                // Load the existing player's history
                typist.replaceRaceHistory(cloneHistory(existingHistory));
                int[] existingLevels = getPersistedUpgradeLevels(existingKeyWithSameName);
                typist.setUpgradeLevels(existingLevels[0], existingLevels[1]);

                // Move the history to the new key (with updated symbol)
                persistedHistoryByKey.remove(existingKeyWithSameName);
                persistedHistoryByKey.put(currentKey, cloneHistory(existingHistory));
                persistedUpgradeLevelsByKey.remove(existingKeyWithSameName);
                persistedUpgradeLevelsByKey.put(currentKey, new int[] {existingLevels[0], existingLevels[1]});
                return;
            }
        }

        // No existing player found; start fresh
        typist.clearRaceHistory();
        typist.setUpgradeLevels(0, 0);
    }

    /**
     * Returns the persisted upgrade levels for the given player key.
     *
     * @param key persistence key
     * @return array containing keyboard and wrist upgrade levels
     */
    private int[] getPersistedUpgradeLevels(String key)
    {
        int[] levels = persistedUpgradeLevelsByKey.get(key);
        if (levels == null)
        {
            return new int[] {0, 0};
        }

        return new int[] {levels[0], levels[1]};
    }

    /**
     * Finds a player's persistence key by name only (ignoring symbol).
     * Returns the first matching key where the name part matches.
     * @param name the player name to search for
     * @return the persistence key if found, or null
     */
    private String findPlayerKeyByName(String name)
    {
        if (name == null || name.isEmpty())
        {
            return null;
        }

        String namePart = "||" + name;

        for (String key : persistedHistoryByKey.keySet())
        {
            if (key.endsWith(namePart))
            {
                return key;
            }
        }

        return null;
    }

    /**
     * Checks if a player profile has existing race history in persistence before loading.
     * Used to detect returning players on first race of session.
     * @param typist the typist to check
     * @return true if any persisted history exists for this player
     */
    private boolean hasExistingHistory(Typist typist)
    {
        String currentKey = getTypistKey(typist);
        if (persistedHistoryByKey.containsKey(currentKey))
        {
            return true;
        }

        String nameKey = findPlayerKeyByName(typist.getName());
        return nameKey != null;
    }

    /**
     * Displays a dialog showing a returning player's accumulated upgrades.
     * Called on first race after game launch for players with upgrades.
     * @param typist the returning player
     */
    private void showPlayerUpgrades(Typist typist)
    {
        StringBuilder message = new StringBuilder();
        message.append("Welcome back, ").append(typist.getName()).append("!\n\n");
        message.append("Your accumulated upgrades:\n");
        message.append("- Keyboard Upgrades: Level ").append(typist.getKeyboardUpgradeLevel()).append("\n");
        message.append("- Wrist Support Upgrades: Level ").append(typist.getWristSupportUpgradeLevel()).append("\n");
        message.append("- Available Coins: ").append(typist.getAvailableCoins()).append("\n");

        JOptionPane.showMessageDialog(
            raceFrame,
            message.toString(),
            "Player Status",
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    /**
     * Merges currently seated typists' history into the persistence cache.
     */
    private void updatePersistenceCacheFromCurrentTypists()
    {
        for (int i = 0; i < seatCount; i++)
        {
            String key = getTypistKey(typists[i]);
            persistedHistoryByKey.put(key, cloneHistory(typists[i].getRaceHistory()));
            persistedUpgradeLevelsByKey.put(
                key,
                new int[] {typists[i].getKeyboardUpgradeLevel(), typists[i].getWristSupportUpgradeLevel()}
            );
        }
    }

    /**
     * Deep-copies race history records for safe cache/file handling.
     * @param history the list of RaceRecord objects to clone
     * @return a new list containing copies of the original RaceRecord objects
     */
    private List<Typist.RaceRecord> cloneHistory(List<Typist.RaceRecord> history)
    {
        List<Typist.RaceRecord> copy = new ArrayList<Typist.RaceRecord>();

        if (history == null)
        {
            return copy;
        }

        for (int i = 0; i < history.size(); i++)
        {
            Typist.RaceRecord record = history.get(i);
            copy.add(new Typist.RaceRecord(
                record.getRaceNumber(),
                record.getPosition(),
                record.getPointsAwarded(),
                record.getEarningsAwarded(),
                record.getWpm(),
                record.getAccuracyPercent(),
                record.getBurnoutCount(),
                record.getAccuracyBefore(),
                record.getAccuracyAfter(),
                record.getKeyboardUpgradeLevel(),
                record.getWristSupportUpgradeLevel(),
                record.getSponsorName()
            ));
        }

        return copy;
    }

    /**
     * Loads persisted race history and race numbering from disk.
     */
    private void loadPersistedHistory()
    {
        File file = new File(HISTORY_FILE_NAME);
        if (!file.exists())
        {
            return;
        }

        try
        {
            BufferedReader reader = new BufferedReader(new FileReader(file));
            String line;

            while ((line = reader.readLine()) != null)
            {
                if (line.trim().isEmpty())
                {
                    continue;
                }

                String[] parts = line.split("\\|", -1);
                if (parts.length == 2 && "RACE_COUNTER".equals(parts[0]))
                {
                    raceCounter = Integer.parseInt(parts[1]);
                    continue;
                }

                if (parts.length == 2 && "PLAYER".equals(parts[0]))
                {
                    String key = decodeText(parts[1]);
                    if (!persistedHistoryByKey.containsKey(key))
                    {
                        persistedHistoryByKey.put(key, new ArrayList<Typist.RaceRecord>());
                    }
                    if (!persistedUpgradeLevelsByKey.containsKey(key))
                    {
                        persistedUpgradeLevelsByKey.put(key, new int[] {0, 0});
                    }
                    continue;
                }

                if (parts.length >= 4 && "PLAYER".equals(parts[0]))
                {
                    String key = decodeText(parts[1]);
                    int keyboardLevel = Integer.parseInt(parts[2]);
                    int wristLevel = Integer.parseInt(parts[3]);

                    if (!persistedHistoryByKey.containsKey(key))
                    {
                        persistedHistoryByKey.put(key, new ArrayList<Typist.RaceRecord>());
                    }

                    persistedUpgradeLevelsByKey.put(key, new int[] {keyboardLevel, wristLevel});
                    continue;
                }

                if ((parts.length != 9 && parts.length != 10 && parts.length != 14) || !"REC".equals(parts[0]))
                {
                    continue;
                }

                String key = decodeText(parts[1]);
                int pointsAwarded = 0;
                int earningsAwarded = 0;
                int keyboardUpgradeLevel = 0;
                int wristSupportUpgradeLevel = 0;
                String sponsorName = "Independent";
                int nextIndex = 4;
                if (parts.length == 10)
                {
                    pointsAwarded = Integer.parseInt(parts[4]);
                    nextIndex = 5;
                }
                else if (parts.length == 14)
                {
                    pointsAwarded = Integer.parseInt(parts[4]);
                    nextIndex = 5;
                    earningsAwarded = Integer.parseInt(parts[10]);
                    keyboardUpgradeLevel = Integer.parseInt(parts[11]);
                    wristSupportUpgradeLevel = Integer.parseInt(parts[12]);
                    sponsorName = decodeText(parts[13]);
                }
                else
                {
                    pointsAwarded = getPointsForPosition(Integer.parseInt(parts[3]));
                }

                Typist.RaceRecord record = new Typist.RaceRecord(
                    Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[3]),
                    pointsAwarded,
                    earningsAwarded,
                    Double.parseDouble(parts[nextIndex]),
                    Double.parseDouble(parts[nextIndex + 1]),
                    Integer.parseInt(parts[nextIndex + 2]),
                    Double.parseDouble(parts[nextIndex + 3]),
                    Double.parseDouble(parts[nextIndex + 4]),
                    keyboardUpgradeLevel,
                    wristSupportUpgradeLevel,
                    sponsorName
                );

                if (!persistedHistoryByKey.containsKey(key))
                {
                    persistedHistoryByKey.put(key, new ArrayList<Typist.RaceRecord>());
                }
                persistedHistoryByKey.get(key).add(record);

                if (record.getRaceNumber() > raceCounter)
                {
                    raceCounter = record.getRaceNumber();
                }
            }

            reader.close();
        }
        catch (Exception e)
        {
            persistedHistoryByKey.clear();
            persistedUpgradeLevelsByKey.clear();
            raceCounter = 0;
        }
    }

    /**
     * Saves full persistence cache so history survives app restarts.
     */
    private void savePersistedHistory()
    {
        try
        {
            BufferedWriter writer = new BufferedWriter(new FileWriter(HISTORY_FILE_NAME));
            writer.write("RACE_COUNTER|" + raceCounter);
            writer.newLine();

            for (Map.Entry<String, List<Typist.RaceRecord>> entry : persistedHistoryByKey.entrySet())
            {
                String keyEncoded = encodeText(entry.getKey());
                List<Typist.RaceRecord> history = entry.getValue();
                int[] upgradeLevels = getPersistedUpgradeLevels(entry.getKey());

                writer.write("PLAYER|" + keyEncoded + "|" + upgradeLevels[0] + "|" + upgradeLevels[1]);
                writer.newLine();

                for (int i = 0; i < history.size(); i++)
                {
                    Typist.RaceRecord record = history.get(i);
                    writer.write(
                        "REC|"
                        + keyEncoded + "|"
                        + record.getRaceNumber() + "|"
                        + record.getPosition() + "|"
                        + record.getPointsAwarded() + "|"
                        + record.getWpm() + "|"
                        + record.getAccuracyPercent() + "|"
                        + record.getBurnoutCount() + "|"
                        + record.getAccuracyBefore() + "|"
                        + record.getAccuracyAfter() + "|"
                        + record.getEarningsAwarded() + "|"
                        + record.getKeyboardUpgradeLevel() + "|"
                        + record.getWristSupportUpgradeLevel() + "|"
                        + encodeText(record.getSponsorName())
                    );
                    writer.newLine();
                }
            }

            writer.close();
        }
        catch (Exception e)
        {
            // Best-effort persistence: race flow continues even if save fails.
        }
    }

    /**
     * Shows all-time statistics for every persisted typist profile.
     */
    private void showAllPlayersStatsDialog()
    {
        if (persistedHistoryByKey.isEmpty())
        {
            JOptionPane.showMessageDialog(
                raceFrame,
                "No historical stats found yet. Finish at least one race first.",
                "All-Time Player Stats",
                JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        List<String> keys = new ArrayList<String>(persistedHistoryByKey.keySet());
        Collections.sort(keys, new java.util.Comparator<String>()
        {
            public int compare(String keyA, String keyB)
            {
                int pointsA = getTotalPointsForKey(keyA);
                int pointsB = getTotalPointsForKey(keyB);

                if (pointsA < pointsB)
                {
                    return 1;
                }
                if (pointsA > pointsB)
                {
                    return -1;
                }

                return decodeTypistKeyForDisplay(keyA).compareToIgnoreCase(decodeTypistKeyForDisplay(keyB));
            }
        });

        StringBuilder html = new StringBuilder();
        html.append("<html><body style='font-family:Segoe UI,Arial,sans-serif;padding:8px;'>");
        html.append("<h2 style='margin-top:0;'>All Players - Lifetime Statistics</h2>");
        html.append("<table border='1' cellspacing='0' cellpadding='5' style='border-collapse:collapse;font-size:12px;'>");
        html.append("<tr style='background:#f2f2f2;'>")
            .append("<th>Rank</th><th>Player</th><th>Total Points</th><th>Total Coins</th><th>Titles</th><th>Races</th><th>Best WPM</th><th>Avg WPM</th><th>Avg Accuracy %</th><th>Total Burnouts</th><th>Latest Position</th>")
            .append("</tr>");

        for (int i = 0; i < keys.size(); i++)
        {
            String key = keys.get(i);
            List<Typist.RaceRecord> history = persistedHistoryByKey.get(key);
            if (history == null)
            {
                continue;
            }

            String playerLabel = decodeTypistKeyForDisplay(key);
            double totalWpm = 0.0;
            double bestWpm = 0.0;
            double totalAccuracy = 0.0;
            int totalBurnouts = 0;
            int totalPoints = 0;
            int totalEarnings = 0;
            String titleSummary = getTitleSummaryForHistory(history);

            for (int j = 0; j < history.size(); j++)
            {
                Typist.RaceRecord record = history.get(j);
                totalWpm += record.getWpm();
                totalAccuracy += record.getAccuracyPercent();
                totalBurnouts += record.getBurnoutCount();
                totalPoints += record.getPointsAwarded();
                totalEarnings += record.getEarningsAwarded();
                if (record.getWpm() > bestWpm)
                {
                    bestWpm = record.getWpm();
                }
            }

            String latestPositionText = "N/A";
            double avgWpm = 0.0;
            double avgAccuracy = 0.0;
            if (!history.isEmpty())
            {
                Typist.RaceRecord latest = history.get(history.size() - 1);
                latestPositionText = latest.getPosition() + " (Race " + latest.getRaceNumber() + ")";
                avgWpm = totalWpm / history.size();
                avgAccuracy = totalAccuracy / history.size();
            }

            html.append("<tr>")
                .append("<td>").append(i + 1).append("</td>")
                .append("<td>").append(escapeHtml(playerLabel)).append("</td>")
                .append("<td>").append(totalPoints).append("</td>")
                .append("<td>").append(totalEarnings).append("</td>")
                .append("<td>").append(escapeHtml(titleSummary)).append("</td>")
                .append("<td>").append(history.size()).append("</td>")
                .append("<td>").append(formatDouble(bestWpm)).append("</td>")
                .append("<td>").append(formatDouble(avgWpm)).append("</td>")
                .append("<td>").append(formatDouble(avgAccuracy)).append("%</td>")
                .append("<td>").append(totalBurnouts).append("</td>")
                .append("<td>").append(escapeHtml(latestPositionText)).append("</td>")
                .append("</tr>");
        }

        html.append("</table></body></html>");

        JEditorPane statsPane = new JEditorPane("text/html", html.toString());
        statsPane.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(statsPane);
        scrollPane.setSize(920, 500);

        JOptionPane.showMessageDialog(
            raceFrame,
            scrollPane,
            "All-Time Player Stats",
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    /**
     * Prompts the user to select one persisted player profile.
     *
     * @param title dialog title
     * @param message dialog prompt
     * @return selected persistence key, or null when cancelled/no players exist
     */
    private String promptSelectPlayerKey(String title, String message)
    {
        if (persistedHistoryByKey.isEmpty())
        {
            JOptionPane.showMessageDialog(
                raceFrame,
                "No players found in saved stats.",
                title,
                JOptionPane.INFORMATION_MESSAGE
            );
            return null;
        }

        List<String> keys = new ArrayList<String>(persistedHistoryByKey.keySet());
        Collections.sort(keys);

        String[] options = new String[keys.size()];
        for (int i = 0; i < keys.size(); i++)
        {
            options[i] = decodeTypistKeyForDisplay(keys.get(i));
        }

        Object selection = JOptionPane.showInputDialog(
            raceFrame,
            message,
            title,
            JOptionPane.QUESTION_MESSAGE,
            null,
            options,
            options[0]
        );

        if (selection == null)
        {
            return null;
        }

        for (int i = 0; i < keys.size(); i++)
        {
            if (options[i].equals(selection.toString()))
            {
                return keys.get(i);
            }
        }

        return null;
    }

    /**
     * Resets stats history for one selected player profile.
     */
    private void promptResetPlayerStats()
    {
        String key = promptSelectPlayerKey("Reset Player Stats", "Select a player to reset stats:");
        if (key == null)
        {
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            raceFrame,
            "Reset all saved stats for " + decodeTypistKeyForDisplay(key) + "?",
            "Confirm Reset",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (confirm != JOptionPane.YES_OPTION)
        {
            return;
        }

        persistedHistoryByKey.put(key, new ArrayList<Typist.RaceRecord>());

        for (int i = 0; i < seatCount; i++)
        {
            if (typists[i] != null && key.equals(getTypistKey(typists[i])))
            {
                typists[i].clearRaceHistory();
            }
        }

        savePersistedHistory();
        JOptionPane.showMessageDialog(raceFrame, "Stats reset for " + decodeTypistKeyForDisplay(key) + ".", "Reset Complete", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Deletes one selected player profile and all saved stats.
     */
    private void promptDeletePlayerProfile()
    {
        String key = promptSelectPlayerKey("Delete Player", "Select a player to delete:");
        if (key == null)
        {
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
            raceFrame,
            "Delete player profile and all stats for " + decodeTypistKeyForDisplay(key) + "?",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (confirm != JOptionPane.YES_OPTION)
        {
            return;
        }

        persistedHistoryByKey.remove(key);

        for (int i = 0; i < seatCount; i++)
        {
            if (typists[i] != null && key.equals(getTypistKey(typists[i])))
            {
                typists[i].clearRaceHistory();
            }
        }

        savePersistedHistory();
        JOptionPane.showMessageDialog(raceFrame, "Deleted " + decodeTypistKeyForDisplay(key) + ".", "Delete Complete", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Resets all players' stats and race counter, but keeps player profiles.
     */
    private void promptResetAllStats()
    {
        int confirm = JOptionPane.showConfirmDialog(
            raceFrame,
            "Reset stats for every saved player and set race count to 0?",
            "Confirm Reset All",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (confirm != JOptionPane.YES_OPTION)
        {
            return;
        }

        List<String> keys = new ArrayList<String>(persistedHistoryByKey.keySet());
        for (int i = 0; i < keys.size(); i++)
        {
            persistedHistoryByKey.put(keys.get(i), new ArrayList<Typist.RaceRecord>());
        }

        raceCounter = 0;

        for (int i = 0; i < seatCount; i++)
        {
            if (typists[i] != null)
            {
                typists[i].clearRaceHistory();
            }
        }

        savePersistedHistory();
        JOptionPane.showMessageDialog(
            raceFrame,
            "All player stats have been reset. Race count is now 0.",
            "Reset All Complete",
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    /**
     * Deletes every saved player profile and resets race counter.
     */
    private void promptDeleteAllPlayers()
    {
        int confirm = JOptionPane.showConfirmDialog(
            raceFrame,
            "Delete ALL saved players and stats, and set race count to 0?",
            "Confirm Delete All",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (confirm != JOptionPane.YES_OPTION)
        {
            return;
        }

        persistedHistoryByKey.clear();
        raceCounter = 0;

        for (int i = 0; i < seatCount; i++)
        {
            if (typists[i] != null)
            {
                typists[i].clearRaceHistory();
            }
        }

        savePersistedHistory();
        JOptionPane.showMessageDialog(
            raceFrame,
            "All saved players were deleted. Race count is now 0.",
            "Delete All Complete",
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    /**
     * Decodes identity key into "symbol name" for display.
     * @param key the identity key to decode
     * @return the decoded display name
     */
    private String decodeTypistKeyForDisplay(String key)
    {
        int separator = key.indexOf("||");
        if (separator < 0)
        {
            return key;
        }

        String symbol = key.substring(0, separator);
        String name = key.substring(separator + 2);
        return symbol + " " + name;
    }

    /**
     * Returns the best WPM for a persisted player profile key.
     * @param key the identity key for which to calculate the best WPM
     * @return the highest WPM achieved across all races for the player
     */
    private double getBestWpmForKey(String key)
    {
        List<Typist.RaceRecord> history = persistedHistoryByKey.get(key);
        if (history == null || history.isEmpty())
        {
            return 0.0;
        }

        double bestWpm = 0.0;
        for (int i = 0; i < history.size(); i++)
        {
            if (history.get(i).getWpm() > bestWpm)
            {
                bestWpm = history.get(i).getWpm();
            }
        }
        return bestWpm;
    }

    /**
     * Returns total cumulative points for a persisted player profile key.
     * @param key the identity key for which to calculate total points
     * @return the sum of points awarded across all races for the player
     */
    private int getTotalPointsForKey(String key)
    {
        List<Typist.RaceRecord> history = persistedHistoryByKey.get(key);
        if (history == null || history.isEmpty())
        {
            return 0;
        }

        int totalPoints = 0;
        for (int i = 0; i < history.size(); i++)
        {
            totalPoints += history.get(i).getPointsAwarded();
        }
        return totalPoints;
    }

    /**
     * Builds a title summary from persisted history.
     *
     * @param history saved race history for a player
     * @return title summary text or "None"
     */
    private String getTitleSummaryForHistory(List<Typist.RaceRecord> history)
    {
        if (history == null || history.isEmpty())
        {
            return "None";
        }

        List<String> titles = new ArrayList<String>();
        int winStreak = 0;
        int burnoutFreeStreak = 0;

        for (int i = 0; i < history.size(); i++)
        {
            Typist.RaceRecord record = history.get(i);

            if (record.getPosition() == 1)
            {
                winStreak += 1;
            }
            else
            {
                winStreak = 0;
            }

            if (record.getBurnoutCount() == 0)
            {
                burnoutFreeStreak += 1;
            }
            else
            {
                burnoutFreeStreak = 0;
            }

            if (winStreak >= 3 && !titles.contains("Speed Demon"))
            {
                titles.add("Speed Demon");
            }

            if (burnoutFreeStreak >= 5 && !titles.contains("Iron Fingers"))
            {
                titles.add("Iron Fingers");
            }
        }

        return formatTitleList(titles);
    }

    /**
     * Formats titles for display.
     *
     * @param titles list of earned titles
     * @return a comma-separated string or "None"
     */
    private String formatTitleList(List<String> titles)
    {
        if (titles == null || titles.isEmpty())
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
     * Computes race earnings from finish position, speed, burnout penalties, and sponsor deal.
     */
    private int calculateRaceEarnings(Typist typist, int position, double raceWpm, int burnoutCount)
    {
        int basePrize = getBasePrizeForPosition(position);
        int speedBonus = 0;
        if (raceWpm > SPEED_BONUS_WPM_THRESHOLD)
        {
            speedBonus = (int) Math.floor(raceWpm - SPEED_BONUS_WPM_THRESHOLD) * SPEED_BONUS_PER_WPM;
        }
        int burnoutPenalty = burnoutCount * BURNOUT_PENALTY_PER_EVENT;
        int sponsorBonus = getSponsorBonus(typist, position, raceWpm, burnoutCount);

        int earnings = basePrize + speedBonus + sponsorBonus - burnoutPenalty;
        if (earnings < 0)
        {
            return 0;
        }
        return earnings;
    }

    /**
     * Returns base prize by finishing position.
     */
    private int getBasePrizeForPosition(int position)
    {
        if (position == 1)
        {
            return FIRST_PLACE_PRIZE;
        }
        if (position == 2)
        {
            return SECOND_PLACE_PRIZE;
        }
        if (position == 3)
        {
            return THIRD_PLACE_PRIZE;
        }
        return PARTICIPATION_PRIZE;
    }

    /**
     * Applies sponsor-specific bonus conditions.
     */
    private int getSponsorBonus(Typist typist, int position, double raceWpm, int burnoutCount)
    {
        String sponsor = typist.getSponsor();
        if ("KeyCorp".equals(sponsor) && burnoutCount == 0)
        {
            return SPONSOR_BONUS_KEYCORP;
        }
        if ("Velocity Drinks".equals(sponsor) && raceWpm >= 50.0)
        {
            return SPONSOR_BONUS_VELOCITY;
        }
        if ("Endurance Labs".equals(sponsor) && position <= 2)
        {
            return SPONSOR_BONUS_ENDURANCE;
        }
        return 0;
    }

    /**
     * Returns a short readable sponsor deal description.
     */
    private String getSponsorDealText(String sponsor)
    {
        if ("KeyCorp".equals(sponsor))
        {
            return "+50 coins if burnout count is 0.";
        }
        if ("Velocity Drinks".equals(sponsor))
        {
            return "+45 coins if WPM is 50 or above.";
        }
        if ("Endurance Labs".equals(sponsor))
        {
            return "+40 coins for finishing 1st or 2nd.";
        }
        return "No sponsor bonus conditions.";
    }

    /**
     * Offers post-race upgrade purchases using cumulative earnings.
     */
    private void offerUpgradePurchases()
    {
        for (int i = 0; i < seatCount; i++)
        {
            Typist typist = typists[i];
            boolean keepShopping = true;

            while (keepShopping)
            {
                StringBuilder menu = new StringBuilder();
                menu.append("Coins available: ").append(typist.getAvailableCoins()).append("\n");
                menu.append("Keyboard Upgrade Lv ").append(typist.getKeyboardUpgradeLevel())
                    .append(" (Cost ").append(KEYBOARD_UPGRADE_COST).append(")\n");
                menu.append("Wrist Support Upgrade Lv ").append(typist.getWristSupportUpgradeLevel())
                    .append(" (Cost ").append(WRIST_UPGRADE_COST).append(")\n\n");
                menu.append("Choose an upgrade for ").append(typist.getName()).append(":");

                String[] choices = {
                    "Keyboard Upgrade",
                    "Wrist Support Upgrade",
                    "Skip"
                };

                Object selection = JOptionPane.showInputDialog(
                    raceFrame,
                    menu.toString(),
                    "Upgrade Shop",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    choices,
                    choices[0]
                );

                if (selection == null || "Skip".equals(selection.toString()))
                {
                    keepShopping = false;
                }
                else if ("Keyboard Upgrade".equals(selection.toString()))
                {
                    if (!typist.purchaseKeyboardUpgrade())
                    {
                        JOptionPane.showMessageDialog(raceFrame, "Not enough coins for Keyboard Upgrade.", "Upgrade Shop", JOptionPane.WARNING_MESSAGE);
                        keepShopping = false;
                    }
                }
                else
                {
                    if (!typist.purchaseWristSupportUpgrade())
                    {
                        JOptionPane.showMessageDialog(raceFrame, "Not enough coins for Wrist Support Upgrade.", "Upgrade Shop", JOptionPane.WARNING_MESSAGE);
                        keepShopping = false;
                    }
                }
            }
        }
    }

    /**
     * Returns cumulative earnings for one persisted typist key.
     */
    private int getTotalEarningsForKey(String key)
    {
        List<Typist.RaceRecord> history = persistedHistoryByKey.get(key);
        if (history == null || history.isEmpty())
        {
            return 0;
        }

        int totalEarnings = 0;
        for (int i = 0; i < history.size(); i++)
        {
            totalEarnings += history.get(i).getEarningsAwarded();
        }
        return totalEarnings;
    }

    /**
     * Builds a leaderboard ordered by cumulative earnings.
     */
    private String buildFinancialLeaderboardHtml()
    {
        if (persistedHistoryByKey.isEmpty())
        {
            return "";
        }

        List<String> keys = new ArrayList<String>(persistedHistoryByKey.keySet());
        Collections.sort(keys, new java.util.Comparator<String>()
        {
            public int compare(String keyA, String keyB)
            {
                int earningsA = getTotalEarningsForKey(keyA);
                int earningsB = getTotalEarningsForKey(keyB);
                if (earningsA < earningsB)
                {
                    return 1;
                }
                if (earningsA > earningsB)
                {
                    return -1;
                }
                return decodeTypistKeyForDisplay(keyA).compareToIgnoreCase(decodeTypistKeyForDisplay(keyB));
            }
        });

        StringBuilder leaderboard = new StringBuilder();
        leaderboard.append("<h3 style='margin:8px 0 4px 0;'>Financial Leaderboard (Total Earnings)</h3>");
        leaderboard.append("<table border='1' cellspacing='0' cellpadding='5' style='border-collapse:collapse;font-size:12px;'>");
        leaderboard.append("<tr style='background:#f2f2f2;'><th>Rank</th><th>Player</th><th>Total Earnings</th><th>Races</th></tr>");

        for (int i = 0; i < keys.size(); i++)
        {
            String key = keys.get(i);
            List<Typist.RaceRecord> history = persistedHistoryByKey.get(key);
            int raceCount = history == null ? 0 : history.size();

            leaderboard.append("<tr>")
                .append("<td>").append(i + 1).append("</td>")
                .append("<td>").append(escapeHtml(decodeTypistKeyForDisplay(key))).append("</td>")
                .append("<td>").append(getTotalEarningsForKey(key)).append("</td>")
                .append("<td>").append(raceCount).append("</td>")
                .append("</tr>");
        }

        leaderboard.append("</table>");
        return leaderboard.toString();
    }

    /**
     * Awards race points by finishing position.
     * @param position the finishing position (1 for first place, etc.)
     * @return the points awarded for the given position
     */
    private int getPointsForPosition(int position)
    {
        if (position == 1)
        {
            return FIRST_PLACE_POINTS;
        }
        if (position == 2)
        {
            return SECOND_PLACE_POINTS;
        }
        if (position == 3)
        {
            return THIRD_PLACE_POINTS;
        }
        return 0;
    }

    /**
     * Applies optional rank-based pressure effects before a race starts.
     * Previous higher ranks receive a small starting accuracy boost and
     * a stronger burnout multiplier during the race.
     */
    private void applyRankImpactModifiers()
    {
        for (int i = 0; i < MAX_SEAT_COUNT; i++)
        {
            rankImpactBurnoutMultipliers[i] = 1.0;
        }

        if (!rankImpactOn)
        {
            return;
        }

        for (int i = 0; i < seatCount; i++)
        {
            int previousRank = getLastRecordedPosition(typists[i]);
            double accuracyBoost = getRankImpactAccuracyBoost(previousRank);
            rankImpactBurnoutMultipliers[i] = getRankImpactBurnoutMultiplierForPosition(previousRank);

            if (accuracyBoost > 0.0)
            {
                typists[i].setAccuracy(typists[i].getAccuracy() + accuracyBoost);
            }
        }
    }

    /**
     * Returns the burnout multiplier to use for a typist seat index.
     */
    private double getRankImpactBurnoutMultiplier(int typistIndex)
    {
        if (typistIndex < 0 || typistIndex >= rankImpactBurnoutMultipliers.length)
        {
            return 1.0;
        }
        return rankImpactBurnoutMultipliers[typistIndex];
    }

    /**
     * Returns a typist's most recent recorded finishing position.
     */
    private int getLastRecordedPosition(Typist typist)
    {
        if (typist == null)
        {
            return 0;
        }

        List<Typist.RaceRecord> history = typist.getRaceHistory();
        if (history.isEmpty())
        {
            return 0;
        }

        return history.get(history.size() - 1).getPosition();
    }

    /**
     * Returns the starting-accuracy bonus based on previous finishing rank.
     */
    private double getRankImpactAccuracyBoost(int previousPosition)
    {
        if (previousPosition == 1)
        {
            return 0.06;
        }
        if (previousPosition == 2)
        {
            return 0.03;
        }
        if (previousPosition == 3)
        {
            return 0.01;
        }
        return 0.0;
    }

    /**
     * Returns the burnout multiplier based on previous finishing rank.
     */
    private double getRankImpactBurnoutMultiplierForPosition(int previousPosition)
    {
        if (previousPosition == 1)
        {
            return 1.35;
        }
        if (previousPosition == 2)
        {
            return 1.18;
        }
        if (previousPosition == 3)
        {
            return 1.08;
        }
        return 1.0;
    }

    /**
     * Builds a global leaderboard table ordered by cumulative points.
     * @return HTML string representing the global leaderboard
     */
    private String buildGlobalLeaderboardHtml()
    {
        if (persistedHistoryByKey.isEmpty())
        {
            return "";
        }

        List<String> keys = new ArrayList<String>(persistedHistoryByKey.keySet());
        Collections.sort(keys, new java.util.Comparator<String>()
        {
            public int compare(String keyA, String keyB)
            {
                int pointsA = getTotalPointsForKey(keyA);
                int pointsB = getTotalPointsForKey(keyB);

                if (pointsA < pointsB)
                {
                    return 1;
                }
                if (pointsA > pointsB)
                {
                    return -1;
                }

                return decodeTypistKeyForDisplay(keyA).compareToIgnoreCase(decodeTypistKeyForDisplay(keyB));
            }
        });

        StringBuilder leaderboard = new StringBuilder();
        leaderboard.append("<h3 style='margin-bottom:4px;'>Global Leaderboard (Points)</h3>");
        leaderboard.append("<table border='1' cellspacing='0' cellpadding='5' style='border-collapse:collapse;font-size:12px;'>");
        leaderboard.append("<tr style='background:#f2f2f2;'><th>Rank</th><th>Player</th><th>Total Points</th><th>Titles</th><th>Races</th></tr>");

        for (int i = 0; i < keys.size(); i++)
        {
            String key = keys.get(i);
            List<Typist.RaceRecord> history = persistedHistoryByKey.get(key);
            int raceCount = history == null ? 0 : history.size();
            String titleSummary = getTitleSummaryForHistory(history);

            leaderboard.append("<tr>")
                .append("<td>").append(i + 1).append("</td>")
                .append("<td>").append(escapeHtml(decodeTypistKeyForDisplay(key))).append("</td>")
                .append("<td>").append(getTotalPointsForKey(key)).append("</td>")
                .append("<td>").append(escapeHtml(titleSummary)).append("</td>")
                .append("<td>").append(raceCount).append("</td>")
                .append("</tr>");
        }

        leaderboard.append("</table>");
        return leaderboard.toString();
    }

    /**
     * Encodes text into a file-safe base64 string.
     * @param value the text to encode
     * @return the base64-encoded string representation of the input text
     */
    private String encodeText(String value)
    {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Decodes text from a file-safe base64 string.
     * @param value the base64-encoded string to decode
     * @return the original text represented by the input base64 string
     */
    private String decodeText(String value)
    {
        byte[] decoded = Base64.getDecoder().decode(value);
        return new String(decoded, StandardCharsets.UTF_8);
    }

    /**
     * Simulates one turn for a typist.
     *
     * If the typist is burnt out, they recover one turn's worth and skip typing.
     * Otherwise:
     *   - They may type a character (advancing progress) based on their accuracy.
     *   - They may mistype (sliding back) — the chance of a mistype should decrease
     *     for more accurate typists.
     *   - They may burn out — more likely for very high-accuracy typists
     *     who are pushing themselves too hard.
     *
     * @param theTypist the typist to advance
     * @param typistIndex index of the typist (for recording stats)
     * @param correctKeystrokes array tracking correct keystrokes for each typist
     * @param mistypeKeystrokes array tracking mistype keystrokes for each typist
     * @param burnoutCounts array tracking burnout occurrences for each typist
     */
    private void advanceTypist(Typist theTypist, int typistIndex, int[] correctKeystrokes, int[] mistypeKeystrokes, int[] burnoutCounts)
    {
        if (theTypist.isBurntOut())
        {
            // Recovering from burnout — skip this turn
            theTypist.recoverFromBurnout();
            return;
        }

        // Mistype check — the probability should reflect the typist's accuracy
        double mistypeChance = getStyledAccuracy(theTypist) * MISTYPE_BASE_CHANCE;
        mistypeChance = mistypeChance * theTypist.getKeyboardMistypeMultiplier();
        if (theTypist.hasNoiseCancellingHeadphones())
        {
            mistypeChance = mistypeChance * 0.70;
        }
        mistypeChance = clampProbability(mistypeChance);
        if (Math.random() < mistypeChance)
        {
            int slideAmount = SLIDE_BACK_AMOUNT;
            if (autocorrectOn)
            {
                slideAmount = Math.max(1, SLIDE_BACK_AMOUNT / 2);
            }
            theTypist.slideBack(slideAmount);
            mistypeKeystrokes[typistIndex] += 1;
            return;
        }

        // Attempt to type a character
        double effectiveAccuracy = getStyledAccuracy(theTypist);
        if (theTypist.hasEnergyDrink())
        {
            if (theTypist.getProgress() < (passageLength / 2))
            {
                effectiveAccuracy = effectiveAccuracy + 0.10;
            }
            else
            {
                effectiveAccuracy = effectiveAccuracy - 0.10;
            }
        }
        if (caffeineModeOn && turnCount <= 10)
        {
            effectiveAccuracy = Math.min(1.0, effectiveAccuracy + 0.12);
        }
        effectiveAccuracy = clampProbability(effectiveAccuracy * theTypist.getKeyboardSpeedMultiplier());

        if (Math.random() < effectiveAccuracy)
        {
            theTypist.typeCharacter();
            correctKeystrokes[typistIndex] += 1;

            // Fast keyboard types can occasionally register an extra character.
            double bonusTypeChance = (theTypist.getKeyboardSpeedMultiplier() - 1.0) * 0.6;
            if (Math.random() < clampProbability(bonusTypeChance))
            {
                theTypist.typeCharacter();
                correctKeystrokes[typistIndex] += 1;
            }
        }
        // Burnout check — pushing too hard increases burnout risk
        // (probability scales with accuracy squared, capped at ~0.05)
        double burnoutChance = 0.05 * effectiveAccuracy * effectiveAccuracy;
        burnoutChance = burnoutChance * theTypist.getStyleBurnoutMultiplier();
        burnoutChance = burnoutChance * getRankImpactBurnoutMultiplier(typistIndex);
        if (caffeineModeOn && turnCount > 10)
        {
            burnoutChance = burnoutChance * 1.5;
        }

        if (Math.random() < burnoutChance)
        {
            int burnoutDuration = BURNOUT_DURATION;
            if (theTypist.hasWristSupport())
            {
                burnoutDuration = Math.max(1, burnoutDuration - 1);
            }
            theTypist.burnOut(burnoutDuration);
            burnoutCounts[typistIndex] += 1;
            return;
        }
    }

    /**
     * Returns true if the given typist has completed the full passage.
     *
     * @param theTypist the typist to check
     * @return true if their progress has reached or passed the passage length
     */
    private boolean raceFinishedBy(Typist theTypist)
    {
        // Ty was confident this condition was correct
        if (theTypist.getProgress() >= passageLength)
        {
            return true;
        }
        else
        {
            return false;
        }
    }

    /**
     * Prints the current state of the race to the terminal.
     * Shows each typist's position along the passage, burnout state,
     * and a WPM estimate based on current progress.
     */
    private void printRace()
    {
        String raceText = buildRaceHtml();

        SwingUtilities.invokeLater(new Runnable()
        {
            public void run()
            {
                raceDisplay.setText(raceText);
                raceDisplay.setCaretPosition(0);
            }
        });
    }

    /**
     * Updates the bottom status label on the EDT.
     *
     * @param winnerText the text to show in the first status label (e.g. winner announcement)
     * @param resultText the text to show in the second status label (e.g. detailed results)
     */
    private void setResultLabelText(String winnerText, String resultText)
    {
        SwingUtilities.invokeLater(new Runnable()
        {
            public void run()
            {
                if (resultLabel == null || resultLabel2 == null)
                {
                    return;
                }
                resultLabel.setText(winnerText);
                resultLabel2.setText(resultText);
            }
        });
    }

    /**
     * Builds an HTML snapshot of the full race state.
     *
     * @return the complete race display html
     */
    private String buildRaceHtml()
    {
        StringBuilder raceBuilder = new StringBuilder();
        raceBuilder.append("<html><body style='font-family:Segoe UI,Arial,sans-serif;margin:12px;'>");
        raceBuilder.append("<div style='font-size:15px;font-weight:bold;margin-bottom:8px;'>TYPING RACE - ")
            .append("passage length: ")
            .append(passageLength)
            .append(" chars</div>");

        for (int i = 0; i < seatCount; i++)
        {
            appendTypistHtml(
                raceBuilder,
                typists[i],
                COMPLETED_COLORS[i % COMPLETED_COLORS.length],
                COMPLETED_BACKGROUNDS[i % COMPLETED_BACKGROUNDS.length]
            );
        }

        raceBuilder.append("<div style='margin-top:10px;color:#555;'>")
            .append("Legend: highlighted text = completed, underlined character = current cursor, ~ = burnt out, &lt; = just mistyped")
            .append("</div>");
        raceBuilder.append("</body></html>");
        return raceBuilder.toString();
    }

    /**
     * Appends one typist lane to the html renderer.
     *
     * @param builder html builder
     * @param theTypist typist to render
     * @param completedColor text color for completed segment
     * @param completedBackground background for completed segment
     */
    private void appendTypistHtml(StringBuilder builder, Typist theTypist, String completedColor, String completedBackground)
    {
        int progress = theTypist.getProgress();
        if (progress < 0)
        {
            progress = 0;
        }
        if (progress > passageLength)
        {
            progress = passageLength;
        }

        String completed = escapeHtml(passageText.substring(0, progress));
        String current = "";
        String remaining = "";

        if (progress < passageLength)
        {
            current = escapeHtml(String.valueOf(passageText.charAt(progress)));
            remaining = escapeHtml(passageText.substring(progress + 1));
        }

        String stateSuffix = "";
        if (theTypist.isBurntOut())
        {
            stateSuffix = " ~ BURNT OUT (" + theTypist.getBurnoutTurnsRemaining() + " turns)";
        }
        else if (theTypist.getSlidBack())
        {
            stateSuffix = " < MISTYPED";
        }

        builder.append("<div style='border:1px solid #d9d9d9;border-radius:8px;padding:8px;margin:8px 0;'>");
        builder.append("<div style='font-weight:600;margin-bottom:6px;'>")
            .append(escapeHtml(theTypist.getDisplaySymbol() + " " + theTypist.getName()))
            .append(" | Accuracy: ")
            .append(theTypist.getAccuracy())
            .append(" | Style: ")
            .append(escapeHtml(theTypist.getTypingStyle()))
            .append(" | Keyboard: ")
            .append(escapeHtml(theTypist.getKeyboardType()))
            .append(" (Lv ")
            .append(theTypist.getKeyboardUpgradeLevel())
            .append(")")
            .append(" | Accessories: ")
            .append(escapeHtml(theTypist.getAccessorySummary()))
            .append(" | Wrist Upgrades: Lv ")
            .append(theTypist.getWristSupportUpgradeLevel())
            .append(" | Sponsor: ")
            .append(escapeHtml(theTypist.getSponsor()))
            .append(" | Coins: ")
            .append(theTypist.getAvailableCoins())
            .append(escapeHtml(stateSuffix))
            .append("</div>");

        builder.append("<div style='font-family:Consolas,monospace;white-space:pre-wrap;line-height:1.5;'>");
        builder.append("<span style='background:").append(completedBackground).append(";color:").append(completedColor).append(";'>")
            .append(completed)
            .append("</span>");

        if (progress < passageLength)
        {
            builder.append("<span style='text-decoration:underline;text-decoration-thickness:2px;font-weight:700;'>")
                .append(current)
                .append("</span>");
        }
        else
        {
            builder.append("<span style='font-weight:700;'>|</span>");
        }

        builder.append("<span>").append(remaining).append("</span>");
        builder.append("</div>");
        builder.append("</div>");
    }

    /**
     * Escapes plain text so it can be safely embedded in html.
     *
     * @param text raw text
     * @return html-safe text
     */
    private String escapeHtml(String text)
    {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;");
    }

    /**
     * Returns a typist's effective accuracy after typing style is applied.
     *
     * @param theTypist typist being evaluated
     * @return clamped effective accuracy between 0.0 and 1.0
     */
    private double getStyledAccuracy(Typist theTypist)
    {
        double styledAccuracy = theTypist.getAccuracy() + theTypist.getStyleAccuracyOffset();
        return clampProbability(styledAccuracy);
    }

    /**
     * Clamps a probability value into [0, 1].
     *
     * @param value raw probability value
     * @return clamped probability
     */
    private double clampProbability(double value)
    {
        if (value < 0.0)
        {
            return 0.0;
        }
        if (value > 1.0)
        {
            return 1.0;
        }
        return value;
    }

    /**
     * Builds a user-facing description of active customization effects.
     *
     * @param style selected typing style
     * @param keyboard selected keyboard type
     * @param wristSupport whether wrist support is enabled
     * @param energyDrink whether energy drink is enabled
     * @param noiseCancelling whether noise-cancelling is enabled
     * @return readable impact summary
     */
    private String buildImpactSummary(String style, String keyboard, boolean wristSupport, boolean energyDrink, boolean noiseCancelling)
    {
        StringBuilder summary = new StringBuilder();
        summary.append("Accuracy: ").append(getStyleAccuracyImpactText(style)).append("\n");
        summary.append("Speed: ").append(getKeyboardSpeedImpactText(keyboard)).append("\n");
        summary.append("Mistype rate: ").append(getMistypeImpactText(keyboard, noiseCancelling)).append("\n");
        summary.append("Burnout risk: ").append(getStyleBurnoutImpactText(style)).append("\n");
        summary.append("Burnout duration: ");
        if (wristSupport)
        {
            summary.append("Wrist Support enabled -> each burnout lasts 1 turn less (minimum 1).");
        }
        else
        {
            summary.append("Standard burnout duration.");
        }
        summary.append("\n");

        if (energyDrink)
        {
            summary.append("Energy Drink: +0.10 effective accuracy in the first half of the passage, then -0.10 in the second half.");
        }
        else
        {
            summary.append("Energy Drink: not enabled.");
        }

        return summary.toString();
    }

    /**
     * Returns style-based accuracy effect text.
     * @param style the typing style to evaluate
     * @return user-facing description of the style's impact on effective accuracy
     */
    private String getStyleAccuracyImpactText(String style)
    {
        if ("Touch Typist".equals(style))
        {
            return "+0.08 effective accuracy.";
        }
        if ("Hunt & Peck".equals(style))
        {
            return "-0.08 effective accuracy.";
        }
        if ("Phone Thumbs".equals(style))
        {
            return "-0.02 effective accuracy.";
        }
        if ("Voice-to-Text".equals(style))
        {
            return "+0.12 effective accuracy.";
        }
        return "No style-based accuracy change.";
    }

    /**
     * Returns style-based burnout effect text.
     * @param style the typing style to evaluate
     * @return user-facing description of the style's impact on burnout risk multiplier
     */
    private String getStyleBurnoutImpactText(String style)
    {
        if ("Touch Typist".equals(style))
        {
            return "15% higher burnout risk multiplier.";
        }
        if ("Hunt & Peck".equals(style))
        {
            return "25% lower burnout risk multiplier.";
        }
        if ("Phone Thumbs".equals(style))
        {
            return "5% higher burnout risk multiplier.";
        }
        if ("Voice-to-Text".equals(style))
        {
            return "40% higher burnout risk multiplier.";
        }
        return "No style-based burnout change.";
    }

    /**
     * Returns keyboard-based speed effect text.
     * @param keyboard the keyboard type to evaluate
     * @return user-facing description of the keyboard's impact on speed
     */
    private String getKeyboardSpeedImpactText(String keyboard)
    {
        if ("Mechanical".equals(keyboard))
        {
            return "15% speed multiplier with small extra-character chance.";
        }
        if ("Membrane".equals(keyboard))
        {
            return "5% slower speed multiplier.";
        }
        if ("Touchscreen".equals(keyboard))
        {
            return "10% slower speed multiplier.";
        }
        if ("Stenography".equals(keyboard))
        {
            return "35% speed multiplier with higher extra-character chance.";
        }
        return "No keyboard speed change.";
    }

    /**
     * Returns combined mistype effect text from keyboard and headphones.
     * @param keyboard the keyboard type to evaluate
     * @param noiseCancelling whether noise cancellation is enabled
     * @return user-facing description of the combined mistype impact
     */
    private String getMistypeImpactText(String keyboard, boolean noiseCancelling)
    {
        double keyboardMultiplier = 1.0;
        if ("Mechanical".equals(keyboard))
        {
            keyboardMultiplier = 0.90;
        }
        else if ("Membrane".equals(keyboard))
        {
            keyboardMultiplier = 1.05;
        }
        else if ("Touchscreen".equals(keyboard))
        {
            keyboardMultiplier = 1.20;
        }
        else if ("Stenography".equals(keyboard))
        {
            keyboardMultiplier = 0.80;
        }

        if (noiseCancelling)
        {
            keyboardMultiplier = keyboardMultiplier * 0.70;
        }

        int percent = (int) Math.round(keyboardMultiplier * 100.0);
        return percent + "% of baseline mistype chance.";
    }

    /**
     * Displays the main menu with options to start the game or view instructions.
     */
    private void showMainMenu()
    {
        String[] options = { "Start Game", "How to Play", "Exit" };
        int choice = JOptionPane.showOptionDialog(
            null,
            "Welcome to Typing Race Simulator!\n\nChoose an option:",
            "Main Menu",
            JOptionPane.YES_NO_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE,
            null,
            options,
            options[0]
        );

        if (choice == 0)
        {
            // Start Game
            startRace();
        }
        else if (choice == 1)
        {
            // How to Play
            showHowToPlay();
            // Show menu again after viewing instructions
            showMainMenu();
        }
        // choice == 2 or -1 (closed): Exit game
    }

    /**
     * Displays the "How to Play" instructions dialog.
     */
    private void showHowToPlay()
    {
        String instructions = "<html><body style='font-family: Arial; font-size: 12px; padding: 10px;'>" +
            "<h2>How to Play - Typing Race Simulator</h2>" +
            "<p><b>Game Objective:</b> Compete against other typists to complete a passage of text first!</p>" +
            
            "<h3>Race Mechanics:</h3>" +
            "<ul>" +
            "<li><b>Typing:</b> Type characters from the passage as they appear on screen</li>" +
            "<li><b>Accuracy:</b> Mistyped characters cause you to slide backward 2 positions</li>" +
            "<li><b>Burnout:</b> High accuracy increases burnout risk (pushing too hard!). Burnout temporarily reduces typing speed for 3 turns</li>" +
            "<li><b>Position:</b> The first typist to complete the passage wins!</li>" +
            "</ul>" +
            
            "<h3>Points System:</h3>" +
            "<ul>" +
            "<li>1st Place: 3 points</li>" +
            "<li>2nd Place: 2 points</li>" +
            "<li>3rd Place: 1 point</li>" +
            "<li>Other: 0 points</li>" +
            "</ul>" +
            
            "<h3>Achievements:</h3>" +
            "<ul>" +
            "<li><b>Speed Demon:</b> Earn 3 consecutive 1st place finishes</li>" +
            "<li><b>Iron Fingers:</b> Complete 5 races without any burnout events</li>" +
            "</ul>" +
            
            "<h3>Economy & Upgrades:</h3>" +
            "<ul>" +
            "<li><b>Earnings:</b> Earn coins based on your finishing position and typing speed</li>" +
            "<li><b>Sponsors:</b> Choose a sponsor for each race to receive bonus earnings (with conditions)</li>" +
            "<li><b>Upgrades:</b> Purchase keyboard upgrades (+speed) or wrist support (+burnout resistance) between races</li>" +
            "</ul>" +
            
            "<h3>Game Options:</h3>" +
            "<ul>" +
            "<li><b>Autocorrect:</b> Automatically corrects your typos</li>" +
            "<li><b>Caffeine Mode:</b> Increases mistype chance but provides speed boost after burnout recovery</li>" +
            "<li><b>Night Shift:</b> Affects visibility and typing dynamics</li>" +
            "</ul>" +
            
            "<p style='margin-top: 20px; font-weight: bold;'>Good luck and happy typing!</p>" +
            "</body></html>";

        JEditorPane editorPane = new JEditorPane("text/html", instructions);
        editorPane.setEditable(false);
        editorPane.setOpaque(false);

        JScrollPane scrollPane = new JScrollPane(editorPane);
        scrollPane.setPreferredSize(new java.awt.Dimension(600, 500));

        JOptionPane.showMessageDialog(
            null,
            scrollPane,
            "How to Play",
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    /**
     * Runs an interactive typing race.
     */
    private static void runInteractiveRace()
    {
        TypingRace race = new TypingRace(40);
        race.showMainMenu();
    }

    /**
     * Main entry point to run the typing race.
     * @param args command-line arguments (not used)
     */
    public static void main(String[] args)
    {
        runInteractiveRace();
    }
}

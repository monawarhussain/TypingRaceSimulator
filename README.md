# TypingRaceSimulator

Object Oriented Programming Project — ECS414U

## Project Structure

```
TypingRaceSimulator/
├── Part1/    # Textual simulation (Java, command-line)
└── Part2/    # GUI simulation (Java Swing)
```

## Part 1 — Textual Simulation

### How to compile

```bash
cd Part1
javac Typist.java TypingRace.java Test.java
```

### How to run

Part 1 currently starts from `Test.java`:

```bash
java Test
```

(If you later add a `main` method directly to `TypingRace`, you can run `java TypingRace` instead.)

## Part 2 - GUI Simulation

Part 2 is now implemented in Swing.

### How to compile

```bash
cd Part2
javac Typist.java TypingRace.java
```

### How to run

```bash
java TypingRace
```

The GUI opens with a main menu:
- Start Game
- How to Play
- Exit

## Dependencies

- Java Development Kit (JDK) 11 or higher
- No external libraries required (Swing is included in the standard JDK)

## Notes

- All code should compile and run using standard command-line tools without any IDE-specific configuration.
- Part 2 stores race history and progression in `Part2/typing_race_history.txt`.

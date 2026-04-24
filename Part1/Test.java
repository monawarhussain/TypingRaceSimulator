public class Test 
{
    public static void main(String[] args)
    {
        TypingRace race = new TypingRace(40);
        race.addTypist(new Typist('\u2460', "TURBOFINGERS", 0.85), 1);
        race.addTypist(new Typist('\u2461', "QWERTY_QUEEN", 0.6), 2);
        race.addTypist(new Typist('\u2462', "HUNT_N_PECK", 0.3), 3);
        race.startRace();
    }
}

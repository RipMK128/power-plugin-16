package com.mythicpowers.chat;

/**
 * 2.5.0: was that for the power? A player who talks out loud doesn't only talk to their power, so this looks at what was said
 * and at who else could be meant. Nothing in here needs a server, so it can be tried out without one.
 */
final class Meant {
    /** How clear (0 to 1) words without the power's name have to be while other players can hear them too. */
    private static final double COMPANY = 0.7;
    /** Nobody else can hear the player: a name that only sounds right, or a sentence about the power, is enough sooner. */
    private static final double ALONE = 0.5;

    private Meant() {
    }

    /**
     * What a player said to their power, written the way a person would write it ("Tell me a joke", "What is 2 plus 2?").
     *
     * @param said    the words, in small letters, the way the speech program writes them
     * @param open    true while the two of them are talking: the name isn't needed then
     * @param company true when another player can hear this one
     * @param name    the power's name, in small letters
     * @return "" when it was only the name, null when it wasn't meant for the power
     */
    static String message(Calls calls, String said, boolean open, boolean company, String name, Talk talk, Talk.Facts facts) {
        Calls.Call call = calls.spoken(said, name);
        if (call == null) {
            // a breath becomes "the" and a cough "huh": that is nobody talking
            if (!open || Calls.noise(said)) {
                return null;
            }

            String message = write(said);
            return !company || talk.meant(message, facts) >= COMPANY ? message : null;
        }

        if (call.rest().isEmpty()) {
            return call.sure() || !company ? "" : null;
        }

        String message = write(call.rest());
        double needs = company ? call.needs() : (open ? 0.0 : call.needs() * ALONE);
        return needs <= 0.0 || talk.meant(message, facts) >= needs ? message : null;
    }

    private static String write(String said) {
        return Calls.neat(Calls.sums(said));
    }
}

package kete.convergence.world;

/** The kinds of Convergence fleet the world spawns. */
public enum FleetKind {
    /** Appears after a salvage operation; revealed and hostile from the start. */
    AMBUSH,
    /** Dormant at a derelict or salvage site in a remote system; guards it. */
    SLEEPER,
    /** Looks like an ordinary independent fleet and closes on the player until revealed. */
    IMPOSTOR;

    public String key() {
        return name().toLowerCase();
    }
}

# Debugging and Troubleshooting

## Console Commands (optional)
| Command | Does |
| --- | --- |
| `conv_status` | Lists the Convergence stage and captain identity/stage of every ship in your fleet |
| `conv_shipstage <index> <original\|taken\|bound\|converged>` | Moves a ship to a stage. The index comes from `conv_status` |
| `conv_captainstage <index> <identity_id> <stage>` | Binds the ship's officer to a captain identity and sets their stage, which updates the portrait |

## Errors don't crash the game
Every script, listener, hullmod hook and load step runs inside a guard:
- An error is **logged** to `starsector.log`, with full stack traces for the first three, instead of crashing the game.
- A feature that fails **10 times** is switched off for the session, and you get a one-time message: *"The Convergence: … kept failing and has been switched off until you restart. Details are in starsector.log."* Saves aren't touched, so the next session tries again.

Please report these with the log.

## One-time notices
These show once per session when something is quietly unavailable:
- A data or config file didn't load (the defaults are used).
- CCC is installed, but its crew or notable-captain interface can't be used. Update CCC.
- The Galatia Academy wasn't found in the Sector.
- The Convergence faction is missing, or no Convergence ships could be loaded.

## Useful lines in `starsector.log`
| Line | Tells you |
| --- | --- |
| `Convergence: N Convergence system(s) for M active Remnant system(s): …` | Which systems are Convergence systems |
| `Convergence: warning beacon (…) raised at …` | A beacon was placed |
| `Convergence: CCC notable-captain API found (CrewApi version …)` | The CCC integration is live |
| `Convergence: Captains, Crews & Consciousness found; Severed crew enabled` | Severed crew are on |
| `Convergence: lattice glow drawn on <hull>` | The glow is rendering |
| `Convergence: market restriction for Convergence hulls enabled` | The sale restriction is working |
| `Convergence: LunaLib settings applied (TEST MODE)` | Test mode is on |

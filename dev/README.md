# Developer checks

Nothing in `dev/` ships with the mod or is loaded by Starsector.

```bash
dev/verify.sh
# full run, with the debug commands and the Janino compile:
CONSOLE_JAR=/path/to/mods/Console\ Commands/jars/lw_Console.jar \
JANINO_CP=/path/to/janino-2.5.x-classes \
dev/verify.sh
```

| Step | What it proves |
|------|----------------|
| javac vs `api-stubs/` | Scripts are type-correct against the API signatures they use |
| javac vs `lw_Console.jar` | Debug commands match the real Console Commands interface |
| Janino via `JavaSourceClassLoader` | Loose sources compile with the same compiler family and the same loading path as the game (tested with Janino 2.5.10) |
| `janino_lint.py` | No generics, enums, annotations, lambdas or diamonds in shipped sources |
| `tests/ConvergenceCoreTest` | Stage parsing, captain/ship independence, identity retention, portrait fallbacks, respawn, serialisation round trip |
| `check_data.py` | `mod_info`, settings, faction, CSVs and rules parse; every referenced image exists; portraits are 128×128 |

## About the stubs
`api-stubs/` re-declares only the Starsector API members this mod calls, so the code compiles without the game installed. These signatures were checked against the official javadoc (fractalsoftworks.com/starfarer.api): `BaseModPlugin`, `CampaignFleetAPI.addAssignment/setCommander/getFleetData/setNoFactionInName/forceSync/getCommander/despawn`, `SectorEntityToken.setLocation/getContainingLocation`, `PersonAPI` name/portrait/rank/post/personality setters, `FactionAPI.setRelationship`, `FleetMemberAPI.getId/setCaptain/setFlagship`, `SettingsAPI.getMergedSpreadsheetDataForMod/loadTexture/doesVariantExist/optBoolean`, and `LocationAPI.addEntity/getName/getLocation`.

The rest come from established modding usage but were **not** checked against 0.98.5a. The in-game test plan (`docs/testing-milestone-1.md`) exercises every one of them:
`FactoryAPI.createEmptyFleet/createFleetMember/createPerson`, `SectorAPI.getPersistentData/getAllFactions/getStarSystem(s)`, `PersonAPI.setId/setFaction/getStats`, `FullName(String, String, Gender)`, `FleetMemberAPI.setShipName/getRepairTracker/getHullSpec`, `FleetDataAPI.addFleetMember/getMembersListCopy`, `LocationAPI.createToken/getPlanets/hasTag`, `PlanetAPI.isStar`, `MemoryAPI.set/getBoolean`, `Misc.getMarketsInLocation`, `FleetAssignment.ORBIT_PASSIVE`, `RepLevel.VENGEFUL`, `Ranks`, `Personalities`.

If the game reports a compile error at launch, it names the file and line. Update the stub to match the real API, then fix the call.

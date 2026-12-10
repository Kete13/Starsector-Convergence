package org.lazywizard.console;

/** Compile-only stand-in for Console Commands' BaseCommand (the real one is used at runtime). Never packaged. */
public interface BaseCommand {
    CommandResult runCommand(String args, CommandContext context);

    enum CommandContext {
        CAMPAIGN_MAP, CAMPAIGN_MARKET, COMBAT_CAMPAIGN, COMBAT_MISSION, COMBAT_SIMULATION, MAIN_MENU;

        public boolean isInCampaign() { throw new UnsupportedOperationException(); }

        public boolean isInCombat() { throw new UnsupportedOperationException(); }
    }

    enum CommandResult { SUCCESS, BAD_SYNTAX, WRONG_CONTEXT, ERROR }
}

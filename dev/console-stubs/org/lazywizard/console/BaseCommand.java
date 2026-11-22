// COMPILE-CHECK STUB ONLY - copies the signatures of Console Commands' BaseCommand
// (verified against lw_Console.jar by dev/verify.sh step 3). Used only for the Janino step. Not shipped.
package org.lazywizard.console;
public interface BaseCommand {
    CommandResult runCommand(String args, CommandContext context);
    enum CommandResult { SUCCESS, BAD_SYNTAX, WRONG_CONTEXT, ERROR }
    enum CommandContext {
        CAMPAIGN_MAP, CAMPAIGN_MARKET, COMBAT_CAMPAIGN, COMBAT_MISSION, COMBAT_SIMULATION, MAIN_MENU;
        public boolean isInCampaign() { return this == CAMPAIGN_MAP || this == CAMPAIGN_MARKET; }
    }
}

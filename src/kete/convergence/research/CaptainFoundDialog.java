package kete.convergence.research;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.InteractionDialogPlugin;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.combat.EngagementResultAPI;
import kete.convergence.Text;

import java.util.Map;

/** After a won battle: the boarding crews find a catatonic captain wired into a bridge. */
public class CaptainFoundDialog implements InteractionDialogPlugin {
    private enum Opt { TAKE, LEAVE, LEAVE_CONFIRM, BACK, DONE }

    private final PersonAPI person;
    private final String identityId;
    private final String ship;
    private InteractionDialogAPI dialog;

    public CaptainFoundDialog(PersonAPI person, String identityId, String ship) {
        this.person = person;
        this.identityId = identityId;
        this.ship = ship;
    }

    @Override
    public void init(InteractionDialogAPI dialog) {
        this.dialog = dialog;
        dialog.getVisualPanel().showPersonInfo(person, true);
        Text.add(dialog.getTextPanel(), "found_intro", "ship", ship != null ? " of the " + ship : "");
        options();
    }

    private void options() {
        dialog.getOptionPanel().clearOptions();
        dialog.getOptionPanel().addOption(Text.get("found_opt_take"), Opt.TAKE);
        dialog.getOptionPanel().addOption(Text.get("found_opt_leave"), Opt.LEAVE);
    }

    @Override
    public void optionSelected(String text, Object data) {
        if (data == Opt.TAKE) {
            ResearchState.get().takeAboard(person, identityId, ship);
            Text.add(dialog.getTextPanel(), "found_take");
            done();
        } else if (data == Opt.LEAVE) {
            Text.add(dialog.getTextPanel(), "found_leave_ask");
            dialog.getOptionPanel().clearOptions();
            dialog.getOptionPanel().addOption(Text.get("found_opt_leave_confirm"), Opt.LEAVE_CONFIRM);
            dialog.getOptionPanel().addOption(Text.get("found_opt_reconsider"), Opt.BACK);
        } else if (data == Opt.LEAVE_CONFIRM) {
            Text.add(dialog.getTextPanel(), "found_leave");
            done();
        } else if (data == Opt.BACK) {
            options();
        } else if (data == Opt.DONE) {
            dialog.dismiss();
        }
    }

    private void done() {
        dialog.getOptionPanel().clearOptions();
        dialog.getOptionPanel().addOption(Text.get("opt_continue"), Opt.DONE);
    }

    @Override
    public void optionMousedOver(String text, Object data) {}

    @Override
    public void advance(float amount) {}

    @Override
    public void backFromEngagement(EngagementResultAPI result) {}

    @Override
    public Object getContext() {
        return null;
    }

    @Override
    public Map<String, MemoryAPI> getMemoryMap() {
        return null;
    }
}

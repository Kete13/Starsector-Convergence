package kete.convergence.rulecmd;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.impl.campaign.rulecmd.BaseCommandPlugin;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.research.AcademyDialog;

import java.util.List;
import java.util.Map;

/** rules.csv command: opens the Convergence conversation inside the Academy's dialog. */
public class ConvAcademy extends BaseCommandPlugin {
    @Override
    public boolean execute(String ruleId, InteractionDialogAPI dialog, List<Misc.Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null) return false;
        AcademyDialog plugin = new AcademyDialog(dialog.getPlugin(), memoryMap);
        dialog.setPlugin(plugin);
        plugin.init(dialog);
        return true;
    }
}

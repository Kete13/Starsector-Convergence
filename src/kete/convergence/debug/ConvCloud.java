package kete.convergence.debug;

import kete.convergence.world.ConvergenceFleetManager;
import org.lazywizard.console.BaseCommand;
import org.lazywizard.console.Console;

/** Console Commands is optional; debug tools never run without an explicit command. */
public class ConvCloud implements BaseCommand {
    private int mode(String text) {
        if ("still".equals(text)) return 0;
        if ("ripple".equals(text)) return 1;
        if ("sway".equals(text)) return 2;
        if ("all".equals(text)) return 3;
        throw new IllegalArgumentException("Motion must be still, ripple, sway or all.");
    }
    @Override public CommandResult runCommand(String args, CommandContext context) {
        if (!context.isInCampaign()) return CommandResult.WRONG_CONTEXT;
        String[] a = args.trim().toLowerCase(java.util.Locale.ROOT).split("\\s+");
        try {
            String action = a[0]; int image = 0, style = -1;
            if ("spawn".equals(action)) {
                if (a.length < 2 || a.length > 3) return CommandResult.BAD_SYNTAX;
                image = Integer.parseInt(a[1]);
                if (image < 1 || image > 10) throw new IllegalArgumentException("Sprite must be 1–10 (7–10 are orbital arcs).");
                style = a.length == 3 ? mode(a[2]) : 3;
            } else if ("motion".equals(action)) {
                if (a.length != 2) return CommandResult.BAD_SYNTAX;
                style = mode(a[1]);
            } else if ("sprite".equals(action)) {
                if (a.length != 2) return CommandResult.BAD_SYNTAX;
                image = Integer.parseInt(a[1]);
                if (image < 1 || image > 10) return CommandResult.BAD_SYNTAX;
            } else if ("lighting".equals(action)) {
                if (a.length != 2) return CommandResult.BAD_SYNTAX;
                if ("both".equals(a[1])) image = 0;
                else if ("bolts".equals(a[1])) image = 1;
                else if ("internal".equals(a[1])) image = 2;
                else if ("off".equals(a[1])) image = 3;
                else return CommandResult.BAD_SYNTAX;
            } else if ("orbit".equals(action)) {
                if (a.length > 2) return CommandResult.BAD_SYNTAX;
                image = a.length == 2 ? Integer.parseInt(a[1]) : 0;
                if (image != 0 && (image < 7 || image > 10)) return CommandResult.BAD_SYNTAX;
            } else if (!("flash".equals(action) || "fade".equals(action) || "orbit".equals(action)
                    || "status".equals(action) || "clear".equals(action)) || a.length != 1) return CommandResult.BAD_SYNTAX;
            Console.showMessage(ConvergenceFleetManager.get().debugCloud(action, image, style));
            return CommandResult.SUCCESS;
        } catch (IllegalArgumentException ex) {
            Console.showMessage(ex.getMessage()); return CommandResult.BAD_SYNTAX;
        }
    }
}

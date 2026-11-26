package kete.convergence.debug;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

import java.util.List;

/** Shared helpers for the optional Console Commands debug commands. */
final class DebugFleet {
    private DebugFleet() {}

    static List<FleetMemberAPI> members() {
        return Global.getSector().getPlayerFleet().getFleetData().getMembersListCopy();
    }

    /** Ship by zero-based fleet index, or null. */
    static FleetMemberAPI byIndex(String s) {
        try {
            int i = Integer.parseInt(s.trim());
            List<FleetMemberAPI> list = members();
            return i >= 0 && i < list.size() ? list.get(i) : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}

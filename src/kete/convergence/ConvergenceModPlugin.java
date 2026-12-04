package kete.convergence;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.RepLevel;
import com.fs.starfarer.api.campaign.SectorAPI;
import kete.convergence.campaign.ConvergenceRegistry;
import kete.convergence.world.CommsListener;
import kete.convergence.world.ConvergenceFleetManager;
import kete.convergence.world.SalvageListener;
import kete.convergence.world.SettledSpace;
import kete.convergence.world.SpawnConfig;
import org.apache.log4j.Logger;

public class ConvergenceModPlugin extends BaseModPlugin {
    private static final Logger log = Global.getLogger(ConvergenceModPlugin.class);

    @Override
    public void onApplicationLoad() throws Exception {
        StageHullTable.load();
        CaptainIdentityTable.load();
        ReskinTable.load();
        SpawnConfig.load();
    }

    @Override
    public void onNewGame() {
        ConvergenceRegistry.get();
    }

    @Override
    public void onNewGameAfterEconomyLoad() {
        enforceHostility();
    }

    @Override
    public void onGameLoad(boolean newGame) {
        ConvergenceRegistry.get();
        // Re-applied on every load so factions from mods added mid-save are covered.
        enforceHostility();

        // Convergence fleets in the world: the manager is saved with the game,
        // the listeners are transient and re-added on every load.
        SettledSpace.invalidate();
        ConvergenceFleetManager.get();
        SectorAPI sector = Global.getSector();
        sector.getListenerManager().addListener(new SalvageListener(), true);
        sector.addTransientListener(new CommsListener());
    }

    /** The Convergence negotiates with no one. */
    private static void enforceHostility() {
        SectorAPI sector = Global.getSector();
        FactionAPI conv = sector.getFaction(ConvIds.FACTION);
        if (conv == null) {
            log.error("Convergence: faction '" + ConvIds.FACTION + "' is missing");
            return;
        }
        for (FactionAPI other : sector.getAllFactions()) {
            if (other == conv) continue;
            conv.setRelationship(other.getId(), RepLevel.VENGEFUL);
        }
    }
}

package kete.convergence;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.FactionAPI;
import com.fs.starfarer.api.campaign.RepLevel;
import com.fs.starfarer.api.campaign.SectorAPI;
import kete.convergence.campaign.ConvergenceRegistry;
import kete.convergence.research.Academy;
import kete.convergence.research.RecoveryListener;
import kete.convergence.research.ResearchConfig;
import kete.convergence.research.ResearchState;
import kete.convergence.world.CommsListener;
import kete.convergence.world.ConvergenceFleetManager;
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
        ResearchConfig.load();
        LatticeConfig.load();
        Text.load();
        LunaBridge.apply();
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
        LunaBridge.apply();  // LunaLib may have loaded after us at startup; re-read its values
        SettledSpace.invalidate();
        ConvergenceFleetManager.get().crewFleets();
        kete.convergence.world.WarningBeacons.upgradeOld();
        SectorAPI sector = Global.getSector();
        sector.addTransientListener(new CommsListener());
        sector.addTransientScript(new kete.convergence.campaign.WeaponLock());
        sector.addTransientListener(new kete.convergence.research.LatticeNodes.Loot());
        sector.addTransientScript(new kete.convergence.research.CaptainCargo());
        // Severed crew (only with Captains, Crews & Consciousness)
        if (kete.convergence.research.SeveredCrew.available()) {
            kete.convergence.research.SeveredCrew.register();
            sector.addTransientScript(new kete.convergence.research.SeveredCrew.Watcher());
        }

        // the Galatia Academy arc
        ResearchState.get().syncFlags();
        Academy.mark();
        sector.getListenerManager().addListener(new RecoveryListener(), true);
        // one instance under both listener types: whichever the game tells about a sale, it's undone once
        kete.convergence.campaign.NoSale noSale = new kete.convergence.campaign.NoSale();
        sector.getListenerManager().addListener(noSale, true);
        sector.addTransientListener(noSale);
        sector.addTransientScript(new kete.convergence.campaign.NoSale.Lifter());
        kete.convergence.campaign.NoSale.unrestrict();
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

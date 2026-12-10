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
        Guard.load("stage hulls", () -> { try { StageHullTable.load(); } catch (Exception e) { throw new RuntimeException(e); } });
        Guard.load("captain portraits", () -> { try { CaptainIdentityTable.load(); } catch (Exception e) { throw new RuntimeException(e); } });
        Guard.load("reskin list", () -> { try { ReskinTable.load(); } catch (Exception e) { throw new RuntimeException(e); } });
        Guard.load("spawning settings", () -> { try { SpawnConfig.load(); } catch (Exception e) { throw new RuntimeException(e); } });
        Guard.load("research settings", () -> { try { ResearchConfig.load(); } catch (Exception e) { throw new RuntimeException(e); } });
        Guard.load("lattice settings", () -> { try { LatticeConfig.load(); } catch (Exception e) { throw new RuntimeException(e); } });
        Guard.load("dialog text", () -> { try { Text.load(); } catch (Exception e) { throw new RuntimeException(e); } });
        Guard.run("loading the mod data", () -> LunaBridge.apply());
        Guard.run("loading the mod data", () -> kete.convergence.campaign.Blueprints.stripTags());
    }

    @Override
    public void onNewGame() {
        ConvergenceRegistry.get();
    }

    @Override
    public void onNewGameAfterEconomyLoad() {
        enforceHostility();
        Guard.run("setting up the campaign", () -> kete.convergence.campaign.Blueprints.forget());
    }

    @Override
    public void onGameLoad(boolean newGame) {
        Guard.run("setting up the campaign", () -> ConvergenceRegistry.get());
        // Re-applied on every load so factions from mods added mid-save are covered.
        Guard.run("setting up the campaign", () -> enforceHostility());

        // Convergence fleets in the world: the manager is saved with the game,
        // the listeners are transient and re-added on every load.
        // LunaLib may have loaded after us at startup; re-read its values
        Guard.run("setting up the campaign", () -> LunaBridge.apply());
        Guard.run("setting up the campaign", () -> SettledSpace.invalidate());
        Guard.run("setting up the campaign", () -> ConvergenceFleetManager.get().crewFleets());
        Guard.run("setting up the campaign", () -> kete.convergence.world.WarningBeacons.upgradeOld());
        SectorAPI sector = Global.getSector();
        sector.addTransientScript(new Guard.Notices());
        Guard.run("setting up the campaign", () -> sector.addTransientListener(new CommsListener()));
        Guard.run("setting up the campaign", () -> sector.addTransientScript(new kete.convergence.campaign.WeaponLock()));
        Guard.run("setting up the campaign", () -> sector.addTransientListener(new kete.convergence.research.LatticeNodes.Loot()));
        Guard.run("setting up the campaign", () -> sector.addTransientListener(new kete.convergence.research.BrokenWeapons.Loot()));
        Guard.run("setting up the campaign", () -> sector.addTransientScript(new kete.convergence.research.CaptainCargo()));
        // Severed crew (only with Captains, Crews & Consciousness)
        Guard.run("Severed crew", () -> {
            if (kete.convergence.research.SeveredCrew.available()) {
                kete.convergence.research.SeveredCrew.register();
                sector.addTransientScript(new kete.convergence.research.SeveredCrew.Watcher());
            }
        });

        // the Galatia Academy arc
        Guard.run("setting up the campaign", () -> ResearchState.get().syncFlags());
        Guard.run("setting up the campaign", () -> Academy.mark());
        Guard.run("the Unbroken Vigil", () -> kete.convergence.research.SeveredHero.upgradeOld());
        Guard.run("the lattice reserve", () -> kete.convergence.hullmods.LatticeReserve.prune());
        Guard.run("freed captains", () -> kete.convergence.research.FreedCaptains.repairSkills());
        Guard.run("freed captains", () -> kete.convergence.research.FreedCaptains.randomiseOld());
        Guard.run("setting up the campaign", () -> kete.convergence.campaign.Blueprints.forget());
        Guard.run("setting up the campaign", () -> sector.getListenerManager().addListener(new RecoveryListener(), true));
        // one instance under both listener types: whichever the game tells about a sale, it's undone once
        kete.convergence.campaign.NoSale noSale = new kete.convergence.campaign.NoSale();
        Guard.run("setting up the campaign", () -> sector.getListenerManager().addListener(noSale, true));
        Guard.run("setting up the campaign", () -> sector.addTransientListener(noSale));
        Guard.run("setting up the campaign", () -> sector.addTransientScript(new kete.convergence.campaign.NoSale.Lifter()));
        Guard.run("setting up the campaign", () -> kete.convergence.campaign.NoSale.unrestrict());
    }

    /** The Convergence negotiates with no one. */
    private static void enforceHostility() {
        SectorAPI sector = Global.getSector();
        FactionAPI conv = sector.getFaction(ConvIds.FACTION);
        if (conv == null) {
            log.error("Convergence: faction '" + ConvIds.FACTION + "' is missing");
            Guard.notice("no-faction", "The Convergence: its faction is missing, so Convergence fleets can't be hostile. "
                    + "Details are in starsector.log.");
            return;
        }
        for (FactionAPI other : sector.getAllFactions()) {
            if (other == conv) continue;
            conv.setRelationship(other.getId(), RepLevel.VENGEFUL);
        }
    }
}

package data.scripts.convergence;

import com.fs.starfarer.api.BaseModPlugin;
import com.thoughtworks.xstream.XStream;
import data.scripts.convergence.campaign.ConvergenceCampaign;
import data.scripts.convergence.campaign.ConvergenceData;
import data.scripts.convergence.campaign.ConvergenceLog;
import data.scripts.convergence.campaign.PortraitConfig;
import data.scripts.convergence.core.AssimilationState;
import data.scripts.convergence.core.CaptainIdentity;
import data.scripts.convergence.core.CaptainRecord;
import data.scripts.convergence.core.ShipRecord;

/**
 * Entry point declared in mod_info.json. Loose source: Starsector compiles
 * everything under data/scripts at launch, so no jar or build step is needed.
 */
public class ConvergenceModPlugin extends BaseModPlugin {

    public void onApplicationLoad() throws Exception {
        PortraitConfig.load();
        ConvergenceLog.info("The Convergence loaded.");
    }

    public void onGameLoad(boolean newGame) {
        try {
            ConvergenceCampaign.onGameLoad(newGame);
        } catch (Exception e) {
            // Never block a save from loading; the error and stack trace go to starsector.log.
            ConvergenceLog.error("Error during game load", e);
        }
    }

    /** Short, stable aliases keep save files readable and decoupled from package names. */
    public void configureXStream(XStream x) {
        x.alias("CVG_Data", ConvergenceData.class);
        x.alias("CVG_State", AssimilationState.class);
        x.alias("CVG_Captain", CaptainRecord.class);
        x.alias("CVG_Identity", CaptainIdentity.class);
        x.alias("CVG_Ship", ShipRecord.class);
    }
}

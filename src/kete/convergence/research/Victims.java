package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.impl.campaign.ids.Factions;
import kete.convergence.AssimilationStage;
import kete.convergence.CaptainIdentityTable;
import kete.convergence.ConvIds;
import kete.convergence.campaign.CaptainAssimilation;
import kete.convergence.campaign.CaptainIdentity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Makes a new victim: an ordinary person of the Sector, bound to a captain identity, at a stage. */
public final class Victims {
    private Victims() {}

    public static PersonAPI create(AssimilationStage stage) {
        Random rng = new Random();
        PersonAPI p = Global.getSector().getFaction(Factions.INDEPENDENT).createRandomPerson(rng);
        p.setFaction(ConvIds.FACTION);
        List<String> sets = new ArrayList<>(CaptainIdentityTable.all().keySet());
        String set = sets.isEmpty() ? null : sets.get(rng.nextInt(sets.size()));
        CaptainIdentity id = CaptainAssimilation.bind(p, set);
        if (stage != AssimilationStage.ORIGINAL) CaptainAssimilation.setStage(p, id, stage, "woven into a Convergence ship");
        return p;
    }
}

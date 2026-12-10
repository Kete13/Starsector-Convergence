package kete.convergence.research;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoStackAPI;
import com.fs.starfarer.api.campaign.CargoTransferHandlerAPI;
import com.fs.starfarer.api.campaign.impl.items.GenericSpecialItemPlugin;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.Text;

/**
 * The cargo item for one broken experimental weapon or wing (conv_broken_weapon, data: its experimental id). Named
 * after it, drawn with its turret (or the fighter) over the item's icon, and its tooltip says what the Academy can
 * make of it and for how many nodes.
 */
public class BrokenWeaponItem extends GenericSpecialItemPlugin {
    private transient String expId;

    @Override
    public void init(CargoStackAPI stack) {
        super.init(stack);
        expId = stack != null && stack.getSpecialDataIfSpecial() != null ? stack.getSpecialDataIfSpecial().getData() : null;
    }

    @Override
    public String getName() {
        return expId == null ? super.getName() : Text.get("broken_item_name", "weapon", BrokenWeapons.name(expId));
    }

    @Override
    public void render(float x, float y, float w, float h, float alphaMult, float glowMult, SpecialItemRendererAPI renderer) {
        if (expId == null) return;
        kete.convergence.Guard.run("drawing a broken experimental weapon", () -> {
            String path = sprite();
            if (path == null) return;
            SpriteAPI s = Global.getSettings().getSprite(path);
            if (s == null || s.getWidth() <= 0f) return;
            float scale = Math.min(w * 0.55f / s.getWidth(), h * 0.55f / s.getHeight());
            s.setSize(s.getWidth() * scale, s.getHeight() * scale);
            s.setAngle(-25f);
            s.setNormalBlend();
            s.setAlphaMult(alphaMult * 0.9f);
            s.renderAtCenter(x + w * 0.5f, y + h * 0.5f);
        });
    }

    /** The weapon's turret, or the fighter's hull sprite. */
    private String sprite() {
        try {
            if (BrokenWeapons.isWing(expId)) {
                String hull = Global.getSettings().getFighterWingSpec(expId).getVariant().getHullSpec().getSpriteName();
                return hull;
            }
            return Global.getSettings().getWeaponSpec(expId).getTurretSpriteName();
        } catch (RuntimeException ex) {
            return null;
        }
    }

    @Override
    public void createTooltip(TooltipMakerAPI tooltip, boolean expanded, CargoTransferHandlerAPI transferHandler, Object stackSource) {
        if (expId == null) {
            super.createTooltip(tooltip, expanded, transferHandler, stackSource);
            return;
        }
        tooltip.addTitle(getName());
        int nodes = BrokenWeapons.nodes(expId);
        tooltip.addPara(Text.get("broken_item_desc", "weapon", BrokenWeapons.name(expId)), 10f);
        tooltip.addPara(Text.get("broken_item_cost", "size", BrokenWeapons.sizeName(expId), "nodes", "" + nodes,
                "s", nodes == 1 ? "" : "s"), 10f, Misc.getHighlightColor(), "" + nodes);
    }
}

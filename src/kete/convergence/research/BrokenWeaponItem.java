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

    /**
     * The item's own icon in special_items.csv is a blank (the game draws it under this). A weapon with approved
     * broken art (settings graphics "conv_broken", <experimental id>) is drawn with it; any other gets the generic
     * snapped-bolt icon with its turret, or its fighter, drawn over it.
     */
    @Override
    public void render(float x, float y, float w, float h, float alphaMult, float glowMult, SpecialItemRendererAPI renderer) {
        kete.convergence.Guard.run("drawing a broken experimental weapon", () -> {
            String own = expId == null ? null : iconFor(expId);
            String generic = Global.getSettings().getSpriteName("conv_broken", "generic");
            boolean hasArt = own != null && !own.equals(generic);
            draw(Global.getSettings().getSprite(hasArt ? own : generic), ICON_PX, ICON_PX, x, y, w, h, 1f, 0f, alphaMult);
            if (hasArt || expId == null) return;
            String path = sprite();
            if (path == null) return;
            float[] px = pixels(path);
            draw(Global.getSettings().getSprite(path), px[0], px[1], x, y, w, h, 0.55f, -25f, alphaMult * 0.9f);
        });
    }

    /** Its registered icon, or null if the id isn't registered (an older or unknown id). */
    private static String iconFor(String id) {
        try {
            return Global.getSettings().getSpriteName("conv_broken", id);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    /** Broken icons (and the generic one) are ICON_PX square. */
    static final float ICON_PX = 128f;
    /** Pixel size of each overlay sprite, read once: sizing from a sprite's current size would compound if the
     *  game hands back the same sprite object every frame. */
    private static final java.util.Map<String, float[]> PIXELS = new java.util.HashMap<>();

    private static float[] pixels(String path) {
        float[] px = PIXELS.get(path);
        if (px == null) {
            SpriteAPI s = Global.getSettings().getSprite(path);
            px = new float[]{Math.max(1f, s.getWidth()), Math.max(1f, s.getHeight())};
            PIXELS.put(path, px);
        }
        return px;
    }

    /** Draws a sprite of the given pixel size fitted into the cell at a fraction of it, at an angle and alpha. */
    private static void draw(SpriteAPI s, float pw, float ph, float x, float y, float w, float h, float fill, float angle,
                             float alpha) {
        if (s == null || pw <= 0f || ph <= 0f) return;
        float scale = Math.min(w * fill / pw, h * fill / ph);
        s.setSize(pw * scale, ph * scale);
        s.setAngle(angle);
        s.setNormalBlend();
        s.setAlphaMult(alpha);
        s.renderAtCenter(x + w * 0.5f, y + h * 0.5f);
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

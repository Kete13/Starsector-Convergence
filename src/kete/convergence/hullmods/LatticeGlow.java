package kete.convergence.hullmods;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.BaseCombatLayeredRenderingPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEngineLayers;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ViewportAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;

import java.awt.Color;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

/**
 * The lattice's glow: the ship's lattice mask (sprite_glow.png, built by tools/make_lattice_glow.py) drawn over the
 * ship. Its light follows the reserve: bright and quickly pulsing when full, fading, slowing and losing colour as
 * it drains; a dark copy fades in at the same time so a spent lattice looks dead, not just unlit. Red for the
 * Convergence stages, green for Severed ships. Ships without a mask get a faint coloured outline instead.
 */
public final class LatticeGlow extends BaseCombatLayeredRenderingPlugin {
    private static final String KEY = "conv_lattice_glow";
    private static final Color RED = new Color(255, 95, 60), GREEN = new Color(110, 255, 150);
    /** Mask path -> whether it loaded; textures load the first time a hull appears in battle. */
    private static final Map<String, Boolean> loaded = new HashMap<>();

    private final ShipAPI ship;
    private final boolean severed;
    private final SpriteAPI mask;
    private final CombatEngineLayers layer;
    private float time = (float) Math.random() * 10f;

    /** Adds the glow to a ship once per battle. */
    static void attach(ShipAPI ship, boolean severed) {
        CombatEngineAPI engine = Global.getCombatEngine();
        if (engine == null || ship == null || ship.getCustomData().containsKey(KEY)) return;
        ship.setCustomData(KEY, Boolean.TRUE);
        engine.addLayeredRenderingPlugin(new LatticeGlow(ship, severed));
    }

    private LatticeGlow(ShipAPI ship, boolean severed) {
        super(layerAbove(ship.getLayer()));
        this.ship = ship;
        this.severed = severed;
        this.layer = layerAbove(ship.getLayer());
        this.mask = load(ship.getHullSpec().getSpriteName());
    }

    /** Ships are drawn by size; drawing in the next layer up puts the glow just over its own ship. */
    private static CombatEngineLayers layerAbove(CombatEngineLayers l) {
        if (l == CombatEngineLayers.CAPITAL_SHIPS_LAYER) return CombatEngineLayers.CRUISERS_LAYER;
        if (l == CombatEngineLayers.CRUISERS_LAYER) return CombatEngineLayers.DESTROYERS_LAYER;
        if (l == CombatEngineLayers.DESTROYERS_LAYER) return CombatEngineLayers.FRIGATES_LAYER;
        if (l == CombatEngineLayers.FRIGATES_LAYER) return CombatEngineLayers.BELOW_PHASED_SHIPS_LAYER;
        return CombatEngineLayers.ABOVE_SHIPS_LAYER;
    }

    private static SpriteAPI load(String sprite) {
        if (sprite == null || !sprite.endsWith(".png")) return null;
        String path = sprite.substring(0, sprite.length() - 4) + "_glow.png";
        Boolean ok = loaded.get(path);
        if (ok == null) {
            try {
                Global.getSettings().loadTexture(path);
                ok = Boolean.TRUE;
            } catch (Throwable t) {
                ok = Boolean.FALSE; // no lattice found in this sprite: outline instead
            }
            loaded.put(path, ok);
        }
        return ok ? Global.getSettings().getSprite(path) : null;
    }

    @Override
    public EnumSet<CombatEngineLayers> getActiveLayers() {
        return EnumSet.of(layer);
    }

    @Override
    public float getRenderRadius() {
        return ship.getCollisionRadius() * 1.5f + 100f;
    }

    @Override
    public boolean isExpired() {
        CombatEngineAPI engine = Global.getCombatEngine();
        boolean gone = engine == null || ship.isHulk() || !ship.isAlive() || !engine.isEntityInPlay(ship);
        if (gone) ship.getCustomData().remove(KEY); // a retreated ship gets its glow back if it's redeployed
        return gone;
    }

    private float level() {
        LatticeReserve.Live r = LatticeReserve.peek(ship);
        return r == null ? 1f : r.level();
    }

    @Override
    public void advance(float amount) {
        if (Global.getCombatEngine() == null || Global.getCombatEngine().isPaused()) return;
        float level = level();
        time += amount * (0.6f + 1.6f * level); // the pulse slows as the reserve drains
        if (entity != null) entity.getLocation().set(ship.getLocation());
        if (mask == null && level > 0f) {
            // no mask: a faint outline in the lattice's colour, fading with the reserve
            Color c = colour(level);
            ship.setJitterUnder(KEY, new Color(c.getRed(), c.getGreen(), c.getBlue(), 60), 0.5f * level * pulse(), 3, 0f, 6f);
        }
    }

    private float pulse() {
        return 0.75f + 0.25f * (float) Math.sin(time * 2.2f);
    }

    /** The lattice's colour, losing saturation toward a dull grey as the reserve drains. */
    private Color colour(float level) {
        Color base = severed ? GREEN : RED;
        float s = 0.25f + 0.75f * level;
        int grey = 140;
        return new Color(mix(grey, base.getRed(), s), mix(grey, base.getGreen(), s), mix(grey, base.getBlue(), s));
    }

    private static int mix(int a, int b, float t) {
        return Math.max(0, Math.min(255, Math.round(a + (b - a) * t)));
    }

    private static boolean logged;

    /** One line in starsector.log the first time a glow is drawn, to confirm it's working. */
    private void logOnce() {
        if (logged) return;
        logged = true;
        Global.getLogger(LatticeGlow.class).info("Convergence: lattice glow drawn on " + ship.getHullSpec().getHullId());
    }

    @Override
    public void render(CombatEngineLayers l, ViewportAPI viewport) {
        if (mask == null || l != layer) return;
        float alpha = ship.getCombinedAlphaMult() * viewport.getAlphaMult();
        if (ship.isPhased()) alpha *= 0.3f;
        if (alpha <= 0f) return;
        SpriteAPI hull = ship.getSpriteAPI();
        float level = level();

        mask.setSize(hull.getWidth(), hull.getHeight());
        mask.setCenter(hull.getCenterX(), hull.getCenterY());
        mask.setAngle(ship.getFacing() - 90f);

        // a spent lattice: darken it as the reserve drains
        float dead = (1f - level) * 0.7f;
        if (dead > 0.01f) {
            mask.setNormalBlend();
            mask.setColor(new Color(22, 18, 18));
            mask.setAlphaMult(alpha * dead);
            mask.renderAtCenter(ship.getLocation().x, ship.getLocation().y);
        }
        // the light of what's left
        float lit = (float) Math.pow(level, 0.8) * pulse();
        if (lit > 0.01f) {
            mask.setAdditiveBlend();
            mask.setColor(colour(level));
            mask.setAlphaMult(alpha * Math.min(1f, lit));
            logOnce();
            mask.renderAtCenter(ship.getLocation().x, ship.getLocation().y);
        }
    }
}

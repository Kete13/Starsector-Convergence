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
 * ship, following the reserve. Above half it glows (red for Convergence stages, green for Severed), brighter and
 * pulsing faster the fuller it is; at half the ship looks like its plain sprite; below half a grey copy of its
 * coloured parts (sprite_dead.png) fades in until, empty, the ship is grey and lifeless. Ships whose sprite has no
 * detectable lattice get a faint coloured outline above half instead.
 */
public final class LatticeGlow extends BaseCombatLayeredRenderingPlugin {
    private static final String KEY = "conv_lattice_glow";
    private static final Color RED = new Color(255, 95, 60), GREEN = new Color(110, 255, 150);
    /** Severed ships' green glow is this much stronger than the red. */
    private static final float SEVERED_BOOST = 1.5f;
    /** Mask path -> whether it loaded; textures load the first time a hull appears in battle. */
    private static final Map<String, Boolean> loaded = new HashMap<>();

    private final ShipAPI ship;
    private final boolean severed;
    private final SpriteAPI mask, drained;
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
        this.mask = load(ship.getHullSpec().getSpriteName(), "_glow.png");
        this.drained = load(ship.getHullSpec().getSpriteName(), "_dead.png");
    }

    /** Ships are drawn by size; drawing in the next layer up puts the glow just over its own ship. */
    private static CombatEngineLayers layerAbove(CombatEngineLayers l) {
        if (l == CombatEngineLayers.CAPITAL_SHIPS_LAYER) return CombatEngineLayers.CRUISERS_LAYER;
        if (l == CombatEngineLayers.CRUISERS_LAYER) return CombatEngineLayers.DESTROYERS_LAYER;
        if (l == CombatEngineLayers.DESTROYERS_LAYER) return CombatEngineLayers.FRIGATES_LAYER;
        if (l == CombatEngineLayers.FRIGATES_LAYER) return CombatEngineLayers.BELOW_PHASED_SHIPS_LAYER;
        return CombatEngineLayers.ABOVE_SHIPS_LAYER;
    }

    private static SpriteAPI load(String sprite, String suffix) {
        if (sprite == null || !sprite.endsWith(".png")) return null;
        String path = sprite.substring(0, sprite.length() - 4) + suffix;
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
        if (mask == null && level > 0.5f) {
            // no mask: a faint outline in the lattice's colour above half reserve
            Color c = severed ? GREEN : RED;
            ship.setJitterUnder(KEY, new Color(c.getRed(), c.getGreen(), c.getBlue(), 60), (level - 0.5f) * pulse(), 3, 0f, 6f);
        }
    }

    private float pulse() {
        return 0.75f + 0.25f * (float) Math.sin(time * 2.2f);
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
        if (l != layer || (mask == null && drained == null)) return;
        float alpha = ship.getCombinedAlphaMult() * viewport.getAlphaMult();
        if (ship.isPhased()) alpha *= 0.3f;
        if (alpha <= 0f) return;
        SpriteAPI hull = ship.getSpriteAPI();
        float level = level();
        float x = ship.getLocation().x, y = ship.getLocation().y;

        // Above half reserve the lattice glows, brighter the fuller it is; at half it looks like the plain sprite;
        // below half its colour drains until, empty, the ship is grey.
        if (level > 0.5f && mask != null) {
            float t = (level - 0.5f) * 2f;
            fit(mask, hull);
            mask.setAdditiveBlend();
            mask.setColor(severed ? GREEN : RED);
            // total light: the reserve's share, plus extra near full (a full lattice burns hotter); Severed nodes
            // are small, so their green is boosted. Drawn in passes of at most full strength each.
            float light = (Math.min(1f, t * pulse()) + Math.max(0f, (t - 0.4f) / 0.6f) * 0.7f * pulse())
                    * (severed ? SEVERED_BOOST : 1f);
            while (light > 0.01f) {
                mask.setAlphaMult(alpha * Math.min(1f, light));
                mask.renderAtCenter(x, y);
                light -= 1f;
            }
            logOnce();
        } else if (level < 0.5f && drained != null) {
            float u = (0.5f - level) * 2f;
            fit(drained, hull);
            drained.setNormalBlend();
            drained.setColor(Color.WHITE);
            drained.setAlphaMult(alpha * Math.min(1f, u));
            drained.renderAtCenter(x, y);
        }
    }

    private void fit(SpriteAPI s, SpriteAPI hull) {
        s.setSize(hull.getWidth(), hull.getHeight());
        s.setCenter(hull.getCenterX(), hull.getCenterY());
        s.setAngle(ship.getFacing() - 90f);
    }
}

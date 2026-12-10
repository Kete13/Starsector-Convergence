package kete.convergence.combat;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.combat.BaseCombatLayeredRenderingPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEngineLayers;
import com.fs.starfarer.api.combat.DamageType;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.ViewportAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.util.Misc;
import kete.convergence.Guard;
import org.lwjgl.util.vector.Vector2f;

import java.awt.Color;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;

/**
 * EXPERIMENTAL lattice nodes, shared by the Lattice Seeder, the Ganglion wing and the Inoculator's parasite
 * torpedo.
 *
 * A node clings to a point on a ship's hull for LIFETIME seconds, pulsing energy damage at that point every
 * TICK seconds (a shield raised over the point takes it). A ship holds at most PER_SHIP nodes: seeding the
 * last one sets them all off at once ("resonance"), each node bursting for BURST damage, and clears them.
 * Node damage is fixed when seeded, from the seeding ship's lattice reserve. At most MAX_NODES exist in a battle.
 *
 * Drawn from the effects sheet's three node sprites (node_1..3: attached, growing, mature): a node grows from one
 * to the next at GROW_2 and GROW_3 seconds, crossfading, sits at its own angle and turns with the hull, with its
 * core pulsing.
 */
public final class LatticeNodes extends BaseCombatLayeredRenderingPlugin {
    static final String KEY = "conv_exp_nodes";
    public static final int PER_SHIP = 5;
    static final int MAX_NODES = 150;
    static final float LIFETIME = 8f;
    static final float TICK = 0.5f;
    static final Color GLOW = new Color(255, 80, 100, 255);

    private static final class Node {
        final ShipAPI target, source;
        final Vector2f offset;      // relative to the target, unrotated
        final float facingAtSeed, perSecond, burst;
        final float spin = (float) Math.random() * 360f;  // each node sits at its own angle on the hull
        final boolean severed;   // green, from a Severed seeder
        float age, tick;

        Node(ShipAPI target, ShipAPI source, Vector2f point, float perSecond, float burst, boolean severed) {
            this.severed = severed;
            this.target = target;
            this.source = source;
            this.offset = Vector2f.sub(point, target.getLocation(), null);
            this.facingAtSeed = target.getFacing();
            this.perSecond = perSecond;
            this.burst = burst;
            this.tick = (float) Math.random() * TICK;
        }

        Vector2f point() {
            Vector2f o = Misc.rotateAroundOrigin(offset, target.getFacing() - facingAtSeed);
            return Vector2f.add(target.getLocation(), o, null);
        }
    }

    private final List<Node> nodes = new ArrayList<>();
    private CombatEngineAPI engine;
    private SpriteAPI glow;
    private final SpriteAPI[] stages = new SpriteAPI[3], stagesSev = new SpriteAPI[3];
    /** Ages (seconds) at which a node grows into stage 2 and stage 3, and the crossfade between stages. */
    static final float GROW_2 = 2.5f, GROW_3 = 5.5f, BLEND = 0.5f;
    /** Pixel size of each stage sprite (node_1..3.png, square) and the on-screen fraction they're drawn at. */
    static final float[] STAGE_PX = {48f, 63f, 73f};
    static final float STAGE_SCALE = 0.5f;

    static LatticeNodes get(CombatEngineAPI e) {
        Object o = e.getCustomData().get(KEY);
        if (o instanceof LatticeNodes && ((LatticeNodes) o).engine == e) return (LatticeNodes) o;
        LatticeNodes n = new LatticeNodes();
        n.engine = e;
        e.getCustomData().put(KEY, n);
        e.addLayeredRenderingPlugin(n);
        return n;
    }

    /**
     * Seeds a node on target at point. perSecond and burst are full-potency values; the seeding ship's reserve
     * scales them. Returns false if nothing was seeded (not a live hostile ship, or the battle cap).
     */
    public static boolean seed(CombatEngineAPI engine, ShipAPI target, ShipAPI source, Vector2f point,
                               float perSecond, float burst) {
        return seed(engine, target, source, point, perSecond, burst, false);
    }

    /** As above; a Severed seeder's nodes are green, and need a lattice reserve to be strong. */
    public static boolean seed(CombatEngineAPI engine, ShipAPI target, ShipAPI source, Vector2f point,
                               float perSecond, float burst, boolean severed) {
        if (engine == null || target == null || source == null || point == null) return false;
        if (!target.isAlive() || target.isHulk() || target.getOwner() == source.getOwner()) return false;
        LatticeNodes n = get(engine);
        if (n.nodes.size() >= MAX_NODES) return false;
        float p = ExperimentalShots.potency(source, severed);
        n.nodes.add(new Node(target, source, new Vector2f(point), perSecond * p, burst * p, severed));
        if (n.countOn(target) >= PER_SHIP) n.resonate(target);
        return true;
    }

    /** Number of live nodes on a ship. */
    public static int on(CombatEngineAPI engine, ShipAPI ship) {
        Object o = engine == null ? null : engine.getCustomData().get(KEY);
        return o instanceof LatticeNodes ? ((LatticeNodes) o).countOn(ship) : 0;
    }

    int countOn(ShipAPI ship) {
        int c = 0;
        for (Node node : nodes) if (node.target == ship) c++;
        return c;
    }

    /** Sets off every node on the ship at once and clears them. */
    void resonate(ShipAPI ship) {
        for (Iterator<Node> it = nodes.iterator(); it.hasNext(); ) {
            Node node = it.next();
            if (node.target != ship) continue;
            Vector2f at = node.point();
            if (!ship.isPhased()) {
                engine.applyDamage(ship, at, node.burst, DamageType.ENERGY, 0f, false, false, node.source);
            }
            engine.spawnExplosion(at, new Vector2f(ship.getVelocity()), ExperimentalShots.tint(GLOW, node.severed), 60f, 0.4f);
            it.remove();
        }
    }

    @Override
    public void advance(float amount) {
        if (engine == null || engine.isPaused()) return;
        Guard.run("Lattice nodes", () -> {
            for (Iterator<Node> it = nodes.iterator(); it.hasNext(); ) {
                Node node = it.next();
                node.age += amount;
                if (node.age >= LIFETIME || !engine.isEntityInPlay(node.target) || !node.target.isAlive()) {
                    it.remove();
                    continue;
                }
                node.tick -= amount;
                if (node.tick <= 0f) {
                    node.tick += TICK;
                    if (!node.target.isPhased()) {
                        engine.applyDamage(node.target, node.point(), node.perSecond * TICK, DamageType.ENERGY, 0f,
                                false, false, node.source);
                    }
                }
            }
        });
    }

    @Override
    public float getRenderRadius() {
        return Float.MAX_VALUE;
    }

    @Override
    public EnumSet<CombatEngineLayers> getActiveLayers() {
        return EnumSet.of(CombatEngineLayers.ABOVE_SHIPS_AND_MISSILES_LAYER);
    }

    @Override
    public void render(CombatEngineLayers layer, ViewportAPI viewport) {
        Guard.run("Lattice nodes", () -> {
            if (nodes.isEmpty()) return;
            if (glow == null) {
                glow = Global.getSettings().getSprite("conv_exp", "node");
                for (int i = 0; i < stages.length; i++) {
                    stages[i] = Global.getSettings().getSprite("conv_exp", "node_" + (i + 1));
                    stagesSev[i] = Global.getSettings().getSprite("conv_exp", "node_" + (i + 1) + "_sev");
                }
                if (glow == null || stages[0] == null || stages[1] == null || stages[2] == null
                        || stagesSev[0] == null || stagesSev[1] == null || stagesSev[2] == null) {
                    glow = null;
                    return;
                }
            }
            float t = engine.getTotalElapsedTime(false);
            for (Node node : nodes) {
                if (node.target.isPhased()) continue;
                Vector2f at = node.point();
                if (!viewport.isNearViewport(at, 60f)) continue;
                float fade = Math.min(1f, Math.min(node.age / 0.25f, (LIFETIME - node.age) / 1f));
                float pulse = 0.65f + 0.35f * (float) Math.sin(t * 6f + node.age * 3f);
                float angle = node.spin + node.target.getFacing() - node.facingAtSeed;

                // the node itself: grows through its three stages, crossfading, turning with the hull
                int stage = node.age < GROW_2 ? 0 : node.age < GROW_3 ? 1 : 2;
                float into = node.age - (stage == 0 ? 0f : stage == 1 ? GROW_2 : GROW_3);
                float blend = stage == 0 ? 1f : Math.min(1f, into / BLEND);
                SpriteAPI[] art = node.severed ? stagesSev : stages;
                if (blend < 1f) draw(art[stage - 1], STAGE_PX[stage - 1], at, angle, fade * (1f - blend));
                draw(art[stage], STAGE_PX[stage], at, angle, fade * blend);

                // its core's pulse, added over the top
                float g = (14f + 6f * stage) * pulse;
                glow.setAdditiveBlend();
                glow.setSize(g, g);
                glow.setColor(ExperimentalShots.tint(GLOW, node.severed));
                glow.setAlphaMult(fade * pulse * 0.8f);
                glow.renderAtCenter(at.x, at.y);
            }
        });
    }

    private static void draw(SpriteAPI sprite, float px, Vector2f at, float angle, float alpha) {
        if (alpha <= 0.01f) return;
        sprite.setNormalBlend();
        sprite.setSize(px * STAGE_SCALE, px * STAGE_SCALE);
        sprite.setAngle(angle);
        sprite.setAlphaMult(alpha);
        sprite.renderAtCenter(at.x, at.y);
    }
}

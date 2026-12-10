package kete.convergence.world;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignEngineLayers;
import com.fs.starfarer.api.campaign.SectorEntityToken;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.CampaignTerrainAPI;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.terrain.NebulaTerrainPlugin;
import com.fs.starfarer.api.util.Misc;
import com.fs.starfarer.api.combat.ViewportAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.impl.campaign.BaseCustomEntityPlugin;
import org.lwjgl.opengl.GL11;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Animated storm and orbital nebula effects, saved with its campaign entity. No combat damage or EMP. */
public class MistStorm extends BaseCustomEntityPlugin {
    private int image = 1;
    private float diameter = 3000f;
    private float angle;
    private float orbitRadius;
    private float opacity;
    private float wait = 1f;
    private float flash;
    private final Random rng = new Random();
    private final List<float[]> bolts = new ArrayList<>();
    private transient SpriteAPI sprite;
    /** The darker, blurred system-map version of the sprite (nebula_0N_map.png); falls back to the sprite. */
    private transient SpriteAPI mapSprite;
    /** The texture renderCloud is drawing with. */
    private transient SpriteAPI drawing;
    private SectorEntityToken mapTerrain;
    private transient boolean selectionFixed;
    private double waveTime;
    private int motion = 3;
    private boolean motionConfigured;
    private boolean mirrored;
    private boolean showBolts = true, showInternal = true;
    private boolean debugLighting;
    private float sheetWait;
    private float sheetFlash;
    private float sheetX, sheetY, sheetRadius;

    @Override public void init(SectorEntityToken entity, Object params) {
        super.init(entity, params);
        hideSelection();
    }

    /** Also applied on the first render after loading an older save, including while paused. */
    private void hideSelection() {
        if (selectionFixed || entity == null) return;
        entity.addTag(Tags.NON_CLICKABLE);
        entity.addTag(Tags.NO_ENTITY_TOOLTIP);
        selectionFixed = true;
    }

    /**
     * Makes sure this storm has the terrain that draws and animates it. Called by the entity's own update and by the
     * cloud managers, since a hidden entity's update may not run.
     */
    public void ensureMapTerrain() {
        if(entity==null || entity.getContainingLocation()==null)return;
        LocationAPI loc=entity.getContainingLocation();
        if(mapTerrain==null || !mapTerrain.isAlive() || mapTerrain.getContainingLocation()!=loc)
            mapTerrain=loc.addTerrain("conv_storm_map",entity);
    }

    public void renderOnSystemMap(float factor,float alpha) {
        kete.convergence.Guard.run("cloud map",()->{
            if(entity==null || opacity<=0f || factor<=0f)return;
            if(mapSprite==null)mapSprite=Global.getSettings().getSprite("conv_mist",String.format(java.util.Locale.ROOT,"map_%02d",image));
            if(mapSprite==null || mapSprite.getTextureWidth()<=0f){
                if(sprite==null)sprite=Global.getSettings().getSprite("conv_mist",String.format(java.util.Locale.ROOT,"cloud_%02d",image));
                mapSprite=sprite;
            }
            meshCols = image >= 7 ? ORBIT_COLS : ROUND;  // the map draws clouds small: the base grid is plenty
            meshRows = image >= 7 ? ORBIT_ROWS : ROUND;
            view = null;
            if(mapSprite!=null)renderCloud(entity.getLocation().x*factor,entity.getLocation().y*factor,opacity*alpha,factor,mapSprite);
        });
    }

    public void setup(float radius, Random random) {
        diameter = radius * 2.8f;
        waveTime = random.nextDouble() * 120;
        image = 1 + random.nextInt(6);
        angle = random.nextFloat() * 360f;
        mirrored = random.nextBoolean();
    }

    public void configure(int spriteIndex, int style) {
        if (spriteIndex > 0) image = Math.max(1, Math.min(10, spriteIndex));
        if (style >= 0) motion = Math.max(0, Math.min(3, style));
        motionConfigured = true;
        if (orbitRadius > 0f) diameter = OrbitalArc.width(orbitRadius, image);
        sprite = null;
        mapSprite = null;
    }
    public void setOrbitRadius(float radius) {
        orbitRadius = Math.max(1f, radius);
        diameter = OrbitalArc.width(orbitRadius, image);
    }
    public float getOrbitRadius() { return orbitRadius; }
    private float arcRadius() { return orbitRadius > 0f ? orbitRadius : diameter / (2f * (float)Math.sin(OrbitalArc.halfAngle(image))); }
    public int getSpriteIndex() { return image; }
    public void setAngle(float value) { angle = value; }
    public void lighting(int type) {
        debugLighting = true;
        showBolts = type == 0 || type == 1;
        showInternal = type == 0 || type == 2;
    }
    public void triggerFlash() { sheetWait = 0f; wait = 0f; }

    public void setOpacity(float value) { opacity = Math.max(0f, Math.min(1f, value)); }

    /** The storm plugin of an entity, or null if it has none (removed, or not a storm). */
    public static MistStorm of(com.fs.starfarer.api.campaign.SectorEntityToken e) {
        Object p = e == null ? null : e.getCustomPlugin();
        return p instanceof MistStorm ? (MistStorm) p : null;
    }

    @Override
    public float getRenderRange() { return diameter; }

    @Override
    public void advance(float amount) {
        // the storm's terrain (StormMapTerrain) animates it via tick(); here only bookkeeping
        kete.convergence.Guard.run("the Convergence mist", () -> { hideSelection(); ensureMapTerrain(); });
    }

    /** One frame of animation, driven by the storm's terrain. */
    public void tick(float amount) {
        kete.convergence.Guard.run("the Convergence mist", () -> advanceGuarded(amount));
    }

    private void advanceGuarded(float amount) {
        hideSelection();
        if (Global.getSector().isPaused()) return;
        if (!motionConfigured) { motion = 3; motionConfigured = true; }
        if (!debugLighting) { showBolts = true; showInternal = true; }
        waveTime += amount;
        applyOrbitalTerrain();
        sheetFlash = Math.max(0f, sheetFlash - amount / 0.9f);
        sheetWait -= amount;
        if (sheetWait <= 0f) {
            sheetWait = 0.7f + rng.nextFloat() * 2.8f;
            sheetFlash = 1f;
            // Texture-local coordinates keep the illumination attached to cloud detail.
            sheetX = 0.2f + rng.nextFloat() * 0.6f;
            sheetY = image >= 7 ? OrbitalArc.centre(sheetX, image) : 0.25f + rng.nextFloat() * 0.5f;
            sheetRadius = 0.12f + rng.nextFloat() * 0.12f;
        }
        flash = Math.max(0f, flash - amount / 0.65f);
        wait -= amount;
        if (wait > 0f) return;
        wait = 0.8f + rng.nextFloat() * 3f;
        flash = 1f;
        bolts.clear();
        int channels = rng.nextFloat() < 0.3f ? 2 : 1;
        for (int channel = 0; channel < channels; channel++) {
            float cx = (rng.nextFloat() - 0.5f) * diameter * (image >= 7 ? 0.65f : 0.2f);
            float cy = image >= 7 ? (OrbitalArc.centre(cx / diameter + 0.5f, image) - 0.5f) * diameter : (rng.nextFloat() - 0.5f) * diameter * 0.2f;
            float direction = image >= 7 ? (rng.nextBoolean() ? 0f : (float)Math.PI) : rng.nextFloat() * (float) (Math.PI * 2);
            float length = diameter * (image >= 7 ? 0.18f : (0.25f + rng.nextFloat() * 0.15f));
            float dx = (float) Math.cos(direction) * length;
            float dy = (float) Math.sin(direction) * length;
            float x = cx - dx * 0.5f, y = cy - dy * 0.5f;
            jagged(x, y, x + dx, y + dy, length * 0.15f, 5);
            for (int i = 1; i <= 3; i++) {
                float[] parent = bolts.get(rng.nextInt(bolts.size()));
                float branchAngle = direction + (rng.nextBoolean() ? 1f : -1f) * (0.6f + rng.nextFloat());
                float branchLength = length * (0.18f + rng.nextFloat() * 0.18f);
                jagged(parent[0], parent[1],
                        parent[0] + (float) Math.cos(branchAngle) * branchLength,
                        parent[1] + (float) Math.sin(branchAngle) * branchLength,
                        branchLength * 0.2f, 3, 0f, 1f, true);
            }
        }
    }

    /** Recursive midpoint displacement makes forks and sharp bends at several scales. */
    private void jagged(float x,float y,float nx,float ny,float spread,int depth) {
        jagged(x,y,nx,ny,spread,depth,0f,1f,false);
    }
    private void jagged(float x,float y,float nx,float ny,float spread,int depth,float from,float to,boolean fork) {
        if(depth==0){bolts.add(new float[]{x,y,nx,ny,LightningShape.width(from,fork),LightningShape.width(to,fork)});return;}
        float dx=nx-x,dy=ny-y,length=(float)Math.hypot(dx,dy);
        if(length<0.001f)return;
        float offset=(rng.nextFloat()*2f-1f)*spread;
        float mx=(x+nx)*0.5f-dy/length*offset,my=(y+ny)*0.5f+dx/length*offset;
        float middle=(from+to)*0.5f;
        jagged(x,y,mx,my,spread*0.55f,depth-1,from,middle,fork);
        jagged(mx,my,nx,ny,spread*0.55f,depth-1,middle,to,fork);
    }

    @Override
    public void render(CampaignEngineLayers layer, ViewportAPI viewport) {
        kete.convergence.Guard.run("drawing the Convergence mist", () -> renderGuarded(layer, viewport));
    }

    private void renderGuarded(CampaignEngineLayers layer, ViewportAPI viewport) {
        hideSelection();
        if (layer != CampaignEngineLayers.TERRAIN_8 || opacity <= 0f || entity == null || viewport == null) return;
        if (sprite == null) sprite = Global.getSettings().getSprite("conv_mist", String.format(java.util.Locale.ROOT,"cloud_%02d",image));
        if (sprite == null || sprite.getTextureWidth() <= 0f) return; // art missing: nothing to draw
        float alpha = opacity * viewport.getAlphaMult();
        float x = entity.getLocation().x, y = entity.getLocation().y;
        meshFor(viewport, x, y);
        renderCloud(x, y, alpha);
        view = null;
        renderInternalFlash(x, y, alpha);
        if (flash <= 0f || !showBolts) return;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            float pulse = flash * (0.6f + 0.4f * (float) Math.abs(Math.sin(flash * 24f)));
            drawBolts(x, y, diameter * 0.006f, 0.12f * alpha * pulse, false);
            drawBolts(x, y, diameter * 0.0025f, 0.5f * alpha * pulse, false);
            drawBolts(x, y, diameter * 0.0007f, alpha * pulse, true);
        } finally { GL11.glPopAttrib(); }
    }

    /**
     * The cloud is drawn as a grid bent by the arc and the wave motion, so the texture between grid points is bent in
     * straight pieces. Cells are kept about MESH_PX pixels across on screen however far the camera zooms in: a coarse
     * pass (the base grid: ORBIT_COLS x ORBIT_ROWS for arcs, ROUND x ROUND for round clouds) finds the part of the
     * cloud on screen, and only that part is drawn at the fine size, so the work follows the screen, not the zoom
     * (at most MAX_CELLS cells). Off-screen cells are skipped. The system map uses the base grid.
     */
    static final int ORBIT_COLS = 128, ORBIT_ROWS = 24, ROUND = 32;
    static final float MESH_PX = 14f;
    static final int MAX_CELLS = 16000;
    private transient int meshCols = ROUND, meshRows = ROUND;
    /** Screen pixels per world unit while drawing in the world. */
    private transient float meshPx;
    /** The visible area in the cloud's own frame (minX, minY, maxX, maxY) while drawing in the world, else null. */
    private transient float[] view;

    /** Notes this frame's zoom and works out the visible area in the cloud's frame. */
    private void meshFor(ViewportAPI viewport, float cx, float cy) {
        meshCols = image >= 7 ? ORBIT_COLS : ROUND;
        meshRows = image >= 7 ? ORBIT_ROWS : ROUND;
        meshPx = 1f / Math.max(0.05f, viewport.getViewMult());
        // the view's corners, taken into the cloud's frame (undo translate and rotate); a margin for the wave motion
        float a = (float) Math.toRadians(-angle), cos = (float) Math.cos(a), sin = (float) Math.sin(a);
        float[] xs = {viewport.getLLX(), viewport.getLLX() + viewport.getVisibleWidth()};
        float[] ys = {viewport.getLLY(), viewport.getLLY() + viewport.getVisibleHeight()};
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (float wx : xs) for (float wy : ys) {
            float dx = wx - cx, dy = wy - cy;
            float lx = dx * cos - dy * sin, ly = dx * sin + dy * cos;
            minX = Math.min(minX, lx); maxX = Math.max(maxX, lx);
            minY = Math.min(minY, ly); maxY = Math.max(maxY, ly);
        }
        float margin = 0.05f * Math.max(maxX - minX, maxY - minY);
        view = new float[]{minX - margin, minY - margin, maxX + margin, maxY + margin};
    }

    /** The cloud's length along u and across v, in world units. */
    private float extentU() {
        return image >= 7 ? arcRadius() * 2f * OrbitalArc.halfAngle(image) : diameter;
    }

    private float extentV() {
        return image >= 7 ? OrbitalArc.width(arcRadius(), image) * OrbitalArc.aspect(image) : diameter;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private void renderCloud(float x,float y,float alpha){renderCloud(x,y,alpha,1f,sprite);}
    private void renderCloud(float x, float y, float alpha,float scale,SpriteAPI tex) {
        if (tex == null) return;
        drawing = tex;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(x, y, 0f);
            GL11.glScalef(scale,scale,1f);
            GL11.glRotatef(angle, 0f, 0f, 1f);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            tex.bindTexture();
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1f, 1f, 1f, alpha);
            // 1. the base grid; in the world, also the window of it that is on screen
            float u0 = 0f, u1 = 1f, v0 = 0f, v1 = 1f;
            int cols = meshCols, rows = meshRows;
            if (view != null) {
                Grid base = grid(0f, 1f, 0f, 1f, cols, rows);
                int lo = cols, hi = -1, top = rows, bottom = -1;
                for (int iy = 0; iy < rows; iy++) for (int ix = 0; ix < cols; ix++) {
                    if (base.off(ix, iy)) continue;
                    lo = Math.min(lo, ix); hi = Math.max(hi, ix); top = Math.min(top, iy); bottom = Math.max(bottom, iy);
                }
                if (hi < 0) return;  // nothing of this cloud on screen
                u0 = Math.max(0, lo - 1) / (float) cols; u1 = Math.min(cols, hi + 2) / (float) cols;
                v0 = Math.max(0, top - 1) / (float) rows; v1 = Math.min(rows, bottom + 2) / (float) rows;
                // 2. that window at the fine size: about MESH_PX pixels a cell
                cols = Math.max(1, (int) Math.ceil((u1 - u0) * extentU() * meshPx / MESH_PX));
                rows = Math.max(1, (int) Math.ceil((v1 - v0) * extentV() * meshPx / MESH_PX));
                cols = Math.max(cols, Math.round(meshCols * (u1 - u0)));
                rows = Math.max(rows, Math.round(meshRows * (v1 - v0)));
                if ((long) cols * rows > MAX_CELLS) {
                    float k = (float) Math.sqrt(MAX_CELLS / (double) ((long) cols * rows));
                    cols = Math.max(1, (int) (cols * k)); rows = Math.max(1, (int) (rows * k));
                }
            }
            Grid g = grid(u0, u1, v0, v1, cols, rows);
            float tw = tex.getTextureWidth(), th = tex.getTextureHeight();
            GL11.glBegin(GL11.GL_QUADS);
            for (int iy = 0; iy < rows; iy++) for (int ix = 0; ix < cols; ix++) {
                if (view != null && g.off(ix, iy)) continue;
                int a = iy * (cols + 1) + ix, b = a + 1, c = a + cols + 2, d = a + cols + 1;
                float ua = u0 + (u1 - u0) * ix / cols, ub = u0 + (u1 - u0) * (ix + 1) / cols;
                float va = v0 + (v1 - v0) * iy / rows, vb = v0 + (v1 - v0) * (iy + 1) / rows;
                GL11.glTexCoord2f(ua * tw, va * th); GL11.glVertex2f(g.x[a], g.y[a]);
                GL11.glTexCoord2f(ub * tw, va * th); GL11.glVertex2f(g.x[b], g.y[b]);
                GL11.glTexCoord2f(ub * tw, vb * th); GL11.glVertex2f(g.x[c], g.y[c]);
                GL11.glTexCoord2f(ua * tw, vb * th); GL11.glVertex2f(g.x[d], g.y[d]);
            }
            GL11.glEnd();
        } finally { GL11.glPopMatrix(); GL11.glPopAttrib(); }
    }
    /** A patch of the mesh: vertex positions over u0..u1 x v0..v1, each worked out once. */
    private final class Grid {
        final int cols;
        final float[] x, y;

        Grid(int cols, int rows) {
            this.cols = cols;
            x = new float[(cols + 1) * (rows + 1)];
            y = new float[x.length];
        }

        /** True if cell (ix, iy) lies wholly outside the visible area (in the cloud's frame). */
        boolean off(int ix, int iy) {
            int a = iy * (cols + 1) + ix, b = a + 1, c = a + cols + 2, d = a + cols + 1;
            float minX = Math.min(Math.min(x[a], x[b]), Math.min(x[c], x[d]));
            float maxX = Math.max(Math.max(x[a], x[b]), Math.max(x[c], x[d]));
            float minY = Math.min(Math.min(y[a], y[b]), Math.min(y[c], y[d]));
            float maxY = Math.max(Math.max(y[a], y[b]), Math.max(y[c], y[d]));
            return maxX < view[0] || minX > view[2] || maxY < view[1] || minY > view[3];
        }
    }

    private Grid grid(float u0, float u1, float v0, float v1, int cols, int rows) {
        Grid g = new Grid(cols, rows);
        float[] p = new float[2];
        for (int iy = 0; iy <= rows; iy++) for (int ix = 0; ix <= cols; ix++) {
            local(u0 + (u1 - u0) * ix / cols, v0 + (v1 - v0) * iy / rows, p);
            g.x[iy * (cols + 1) + ix] = p[0];
            g.y[iy * (cols + 1) + ix] = p[1];
        }
        return g;
    }

    private void gasVertex(float u, float v) {
        SpriteAPI t = drawing != null ? drawing : sprite;
        GL11.glTexCoord2f(u * t.getTextureWidth(), v * t.getTextureHeight());
        cloudVertex(u, v);
    }
    private float localX(float u, float v) {
        float du = CloudMotion.x(u, v, waveTime, motion);
        float dv = CloudMotion.y(u, v, waveTime, motion);
        float x = image >= 7 ? OrbitalArc.x(u + du * 0.3f, v + dv * 0.3f, arcRadius(), image) : (u - 0.5f + du) * diameter;
        return mirrored ? -x : x;
    }
    private float localY(float u, float v) {
        float du = CloudMotion.x(u, v, waveTime, motion);
        float dv = CloudMotion.y(u, v, waveTime, motion);
        return image >= 7 ? OrbitalArc.y(u + du * 0.3f, v + dv * 0.3f, arcRadius(), image) : (v - 0.5f + dv) * diameter;
    }
    /** localX and localY together (the motion and the arc worked out once): the mesh's hot path. */
    private void local(float u, float v, float[] out) {
        float du = CloudMotion.x(u, v, waveTime, motion);
        float dv = CloudMotion.y(u, v, waveTime, motion);
        if (image >= 7) {
            OrbitalArc.xy(u + du * 0.3f, v + dv * 0.3f, arcRadius(), image, out);
        } else {
            out[0] = (u - 0.5f + du) * diameter;
            out[1] = (v - 0.5f + dv) * diameter;
        }
        if (mirrored) out[0] = -out[0];
    }
    private void cloudVertex(float u, float v) { GL11.glVertex2f(localX(u, v), localY(u, v)); }

    /** Re-light the actual cloud texture locally; its alpha masks transparent space. */
    private void renderInternalFlash(float x, float y, float alpha) {
        if (!showInternal || sheetFlash <= 0f || sheetRadius <= 0f) return;
        float pulse = sheetFlash * (0.55f + 0.45f * (float) Math.abs(Math.sin(sheetFlash * 18f)));
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(x, y, 0f);
            GL11.glRotatef(angle, 0f, 0f, 1f);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            sprite.bindTexture();
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            // Subdivide only the lit patch, with a smooth radial falloff at its edge.
            GL11.glBegin(GL11.GL_QUADS);
            for (int iy = 0; iy < 20; iy++) for (int ix = 0; ix < 20; ix++) {
                float u = sheetX - sheetRadius + ix * sheetRadius * 0.1f;
                float v = sheetY - sheetRadius + iy * sheetRadius * 0.1f;
                float step = sheetRadius * 0.1f;
                flashVertex(u, v, alpha * pulse);
                flashVertex(u + step, v, alpha * pulse);
                flashVertex(u + step, v + step, alpha * pulse);
                flashVertex(u, v + step, alpha * pulse);
            }
            GL11.glEnd();
        } finally { GL11.glPopMatrix(); GL11.glPopAttrib(); }
    }

    private void flashVertex(float u, float v, float brightness) {
        float dx = (u - sheetX) / sheetRadius, dy = (v - sheetY) / sheetRadius;
        float falloff = Math.max(0f, 1f - dx * dx - dy * dy);
        GL11.glColor4f(0.94f, 0.96f, 1f, brightness * falloff * falloff * 1.8f);
        GL11.glTexCoord2f(u * sprite.getTextureWidth(), v * sprite.getTextureHeight());
        cloudVertex(u, v);
    }

    /** Invert the rendered arc and its subtle waves before testing the sprite's dense gas. */
    public boolean containsGas(float worldX, float worldY) {
        if (entity == null || opacity < 0.05f) return false;
        double radians = Math.toRadians(angle);
        float dx = worldX - entity.getLocation().x, dy = worldY - entity.getLocation().y;
        float x = (float)(dx * Math.cos(radians) + dy * Math.sin(radians));
        float y = (float)(-dx * Math.sin(radians) + dy * Math.cos(radians));
        if (mirrored) x = -x;
        if (image < 7) return Math.hypot(x, y) <= diameter * 0.3f;
        float radius = arcRadius();
        float theta = (float)Math.atan2(x, y + radius);
        float rawU = 0.5f + theta / (2f * OrbitalArc.halfAngle(image));
        float radial = (float)Math.hypot(x, y + radius);
        float rawV = OrbitalArc.centre(rawU, image) + (radial - radius) / (OrbitalArc.width(radius, image) * OrbitalArc.aspect(image));
        float u = rawU, v = rawV;
        for (int i = 0; i < 4; i++) {
            float du = CloudMotion.x(u, v, waveTime, motion) * 0.3f;
            float dv = CloudMotion.y(u, v, waveTime, motion) * 0.3f;
            u = rawU - du; v = rawV - dv;
        }
        return OrbitalArc.hasGas(u, v, image);
    }

    public float proximityDistance(float worldX, float worldY) {
        if (entity == null) return Float.MAX_VALUE;
        if (image >= 7 && orbitRadius > 0f) {
            double a = Math.toRadians(angle);
            float starX = entity.getLocation().x + orbitRadius * (float)Math.sin(a);
            float starY = entity.getLocation().y - orbitRadius * (float)Math.cos(a);
            return OrbitalArc.distance(starX,starY,(float)(a+Math.PI/2),orbitRadius,worldX,worldY,image);
        }
        return Math.max(0f,(float)Math.hypot(worldX-entity.getLocation().x,worldY-entity.getLocation().y)-diameter*0.3f);
    }

    public float gasPhaseNear(float worldX, float worldY) {
        if (image < 7 || entity == null) return 0.5f;
        double a = Math.toRadians(angle);
        float dx = worldX - entity.getLocation().x, dy = worldY - entity.getLocation().y;
        float x = (float)(dx*Math.cos(a)+dy*Math.sin(a));
        float y = (float)(-dx*Math.sin(a)+dy*Math.cos(a));
        if (mirrored) x = -x;
        float u = 0.5f + (float)Math.atan2(x,y+arcRadius())/(2f*OrbitalArc.halfAngle(image));
        return Math.max(0f,Math.min(1f,(u-0.12f)/0.76f));
    }

    /** A moving waypoint within the gas; phase stays fixed to this cloud as it orbits. */
    public org.lwjgl.util.vector.Vector2f gasPoint(float phase) {
        if (entity == null) return new org.lwjgl.util.vector.Vector2f();
        float u = image >= 7 ? 0.12f + Math.max(0f, Math.min(1f, phase)) * 0.76f : 0.4f + phase * 0.2f;
        float v = image >= 7 ? OrbitalArc.centre(u, image) : 0.5f;
        double a = Math.toRadians(angle);
        float x = localX(u, v), y = localY(u, v);
        return new org.lwjgl.util.vector.Vector2f(entity.getLocation().x + (float)(x * Math.cos(a) - y * Math.sin(a)),
                entity.getLocation().y + (float)(x * Math.sin(a) + y * Math.cos(a)));
    }

    private void applyOrbitalTerrain() {
        if (image < 7 || orbitRadius <= 0f || entity == null || opacity < 0.05f) return;
        LocationAPI loc = entity.getContainingLocation();
        if (loc == null || loc != Global.getSector().getCurrentLocation()) return;
        for (CampaignFleetAPI fleet : loc.getFleets()) {
            if (!containsGas(fleet.getLocation().x, fleet.getLocation().y)) continue;
            if (CloudAffinity.isConverged(fleet)) CloudAffinity.ignoreCloudSensors(fleet);
            // Ordinary nebulae (including ambush terrain) already apply these effects; never stack them.
            boolean alreadyInNebula = false;
            for (CampaignTerrainAPI terrain : loc.getTerrainCopy()) {
                if (terrain.getPlugin() instanceof NebulaTerrainPlugin && terrain.getPlugin().containsEntity(fleet)) {
                    alreadyInNebula = true; break;
                }
            }
            if (alreadyInNebula) continue;
            if (!CloudAffinity.isConverged(fleet)) {
                fleet.getStats().addTemporaryModMult(0.1f, "nebula_stat_mod_1", "Inside nebula",
                        NebulaTerrainPlugin.VISIBLITY_MULT, fleet.getStats().getDetectedRangeMod());
            }
            fleet.getStats().addTemporaryModMult(0.1f, "nebula_stat_mod_2", "Inside nebula",
                    Misc.getBurnMultForTerrain(fleet), fleet.getStats().getFleetwideMaxBurnMod());
        }
    }

    private float boltX(float x, float y) {
        float u = x / diameter + 0.5f, v = y / diameter + 0.5f;
        double radians = Math.toRadians(angle);
        return (float)(localX(u, v) * Math.cos(radians) - localY(u, v) * Math.sin(radians));
    }
    private float boltY(float x, float y) {
        float u = x / diameter + 0.5f, v = y / diameter + 0.5f;
        double radians = Math.toRadians(angle);
        return (float)(localX(u, v) * Math.sin(radians) + localY(u, v) * Math.cos(radians));
    }

    /** World-space quads avoid driver-dependent GL line-width limits. */
    private void drawBolts(float x, float y, float width, float alpha, boolean core) {
        GL11.glColor4f(core ? 1f : 0.85f, core ? 0.98f : 0.88f, 1f, alpha);
        GL11.glBegin(GL11.GL_QUADS);
        for (float[] b : bolts) {
            float ax = boltX(b[0], b[1]), ay = boltY(b[0], b[1]);
            float bx = boltX(b[2], b[3]), by = boltY(b[2], b[3]);
            float dx = bx - ax, dy = by - ay;
            float length = (float) Math.hypot(dx, dy);
            if (length < 0.001f) continue;
            float px = -dy / length * width * 0.5f, py = dx / length * width * 0.5f;
            float start=b.length>=6?b[4]:1f,end=b.length>=6?b[5]:1f;
            GL11.glVertex2f(x + ax + px*start, y + ay + py*start);
            GL11.glVertex2f(x + bx + px*end, y + by + py*end);
            GL11.glVertex2f(x + bx - px*end, y + by - py*end);
            GL11.glVertex2f(x + ax - px*start, y + ay - py*start);
        }
        GL11.glEnd();
    }
}

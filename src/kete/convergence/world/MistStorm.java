package kete.convergence.world;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignEngineLayers;
import com.fs.starfarer.api.combat.ViewportAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.impl.campaign.BaseCustomEntityPlugin;
import org.lwjgl.opengl.GL11;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Visual-only storm, saved with its campaign entity. No combat damage or EMP. */
public class MistStorm extends BaseCustomEntityPlugin {
    private int image = 1;
    private float diameter = 3000f;
    private float angle;
    private float opacity;
    private float wait = 1f;
    private float flash;
    private final Random rng = new Random();
    private final List<float[]> bolts = new ArrayList<>();
    private transient SpriteAPI sprite;

    public void setup(float radius, Random random) {
        diameter = radius * 2.8f;
        image = 1 + random.nextInt(6);
        angle = random.nextFloat() * 360f;
    }

    public void setOpacity(float value) { opacity = Math.max(0f, Math.min(1f, value)); }

    @Override
    public float getRenderRange() { return diameter; }

    @Override
    public void advance(float amount) {
        if (Global.getSector().isPaused()) return;
        flash = Math.max(0f, flash - amount / 0.65f);
        wait -= amount;
        if (wait > 0f) return;
        wait = 0.8f + rng.nextFloat() * 3f;
        flash = 1f;
        bolts.clear();
        int channels = rng.nextFloat() < 0.3f ? 2 : 1;
        for (int channel = 0; channel < channels; channel++) {
            float cx = (rng.nextFloat() - 0.5f) * diameter * 0.2f;
            float cy = (rng.nextFloat() - 0.5f) * diameter * 0.2f;
            float direction = rng.nextFloat() * (float) (Math.PI * 2);
            float length = diameter * (0.25f + rng.nextFloat() * 0.15f);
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
                        branchLength * 0.2f, 3);
            }
        }
    }

    /** Recursive midpoint displacement makes forks and sharp bends at several scales. */
    private void jagged(float x, float y, float nx, float ny, float spread, int depth) {
        if (depth == 0) {
            bolts.add(new float[]{x, y, nx, ny});
            return;
        }
        float dx = nx - x, dy = ny - y;
        float length = (float) Math.hypot(dx, dy);
        if (length < 0.001f) return;
        float offset = (rng.nextFloat() * 2f - 1f) * spread;
        float mx = (x + nx) * 0.5f - dy / length * offset;
        float my = (y + ny) * 0.5f + dx / length * offset;
        jagged(x, y, mx, my, spread * 0.55f, depth - 1);
        jagged(mx, my, nx, ny, spread * 0.55f, depth - 1);
    }

    @Override
    public void render(CampaignEngineLayers layer, ViewportAPI viewport) {
        if (layer != CampaignEngineLayers.TERRAIN_8 || opacity <= 0f) return;
        if (sprite == null) sprite = Global.getSettings().getSprite("conv_mist", "cloud_0" + image);
        float alpha = opacity * viewport.getAlphaMult();
        float x = entity.getLocation().x, y = entity.getLocation().y;
        sprite.setSize(diameter, diameter);
        sprite.setAngle(angle);
        sprite.setNormalBlend();
        sprite.setColor(Color.WHITE);
        sprite.setAlphaMult(alpha);
        sprite.renderAtCenter(x, y);
        if (flash <= 0f) return;
        // The same alpha-masked cloud catches the light; no rectangular flash overlay.
        sprite.setAdditiveBlend();
        sprite.setColor(new Color(200, 35, 45));
        sprite.setAlphaMult(alpha * flash * 0.35f);
        sprite.renderAtCenter(x, y);
        sprite.setNormalBlend();
        sprite.setColor(Color.WHITE);
        sprite.setAlphaMult(1f);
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

    /** World-space quads avoid driver-dependent GL line-width limits. */
    private void drawBolts(float x, float y, float width, float alpha, boolean core) {
        GL11.glColor4f(1f, core ? 0.75f : 0.08f, core ? 0.7f : 0.12f, alpha);
        GL11.glBegin(GL11.GL_QUADS);
        for (float[] b : bolts) {
            float dx = b[2] - b[0], dy = b[3] - b[1];
            float length = (float) Math.hypot(dx, dy);
            if (length < 0.001f) continue;
            float px = -dy / length * width * 0.5f, py = dx / length * width * 0.5f;
            GL11.glVertex2f(x + b[0] + px, y + b[1] + py);
            GL11.glVertex2f(x + b[2] + px, y + b[3] + py);
            GL11.glVertex2f(x + b[2] - px, y + b[3] - py);
            GL11.glVertex2f(x + b[0] - px, y + b[1] - py);
        }
        GL11.glEnd();
    }
}

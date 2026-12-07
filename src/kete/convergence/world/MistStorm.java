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
        flash = Math.max(0f, flash - amount / 0.32f);
        wait -= amount;
        if (wait > 0f) return;
        wait = 2f + rng.nextFloat() * 7f;
        flash = 0.45f + rng.nextFloat() * 0.55f;
        bolts.clear();
        // Keep discharges within the dense central portion of every approved sprite.
        float x = (rng.nextFloat() - 0.5f) * diameter * 0.25f;
        float y = (rng.nextFloat() - 0.5f) * diameter * 0.25f;
        float direction = rng.nextFloat() * (float) (Math.PI * 2);
        float dx = (float) Math.cos(direction) * diameter * 0.025f;
        float dy = (float) Math.sin(direction) * diameter * 0.025f;
        for (int i = 0; i < 7; i++) {
            float nx = x + dx + (rng.nextFloat() - 0.5f) * diameter * 0.025f;
            float ny = y + dy + (rng.nextFloat() - 0.5f) * diameter * 0.025f;
            bolts.add(new float[]{x, y, nx, ny});
            if (i == 2 || i == 4) bolts.add(new float[]{x, y,
                    x - dy * 1.8f, y + dx * 1.8f});
            x = nx;
            y = ny;
        }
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
        sprite.setAlphaMult(alpha * flash * 0.18f);
        sprite.renderAtCenter(x, y);
        sprite.setNormalBlend();
        sprite.setColor(Color.WHITE);
        sprite.setAlphaMult(1f);
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            drawBolts(x, y, 5f, 0.18f * alpha * flash);
            drawBolts(x, y, 1.3f, 0.85f * alpha * flash);
        } finally { GL11.glPopAttrib(); }
    }

    private void drawBolts(float x, float y, float width, float alpha) {
        GL11.glLineWidth(width);
        GL11.glColor4f(1f, 0.16f, 0.2f, alpha);
        GL11.glBegin(GL11.GL_LINES);
        for (float[] b : bolts) {
            GL11.glVertex2f(x + b[0], y + b[1]);
            GL11.glVertex2f(x + b[2], y + b[3]);
        }
        GL11.glEnd();
    }
}

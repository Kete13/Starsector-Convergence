package kete.convergence.world;

import com.fs.starfarer.api.campaign.*;
import com.fs.starfarer.api.combat.ViewportAPI;
import com.fs.starfarer.api.impl.campaign.ids.Tags;
import com.fs.starfarer.api.impl.campaign.terrain.BaseTerrain;
import java.util.EnumSet;

/** Map-only renderer for the actual cloud mesh; no marker, clicking or duplicate terrain effects. */
public class StormMapTerrain extends BaseTerrain {
    private SectorEntityToken cloud;
    @Override public void init(String id,SectorEntityToken entity,Object params) {
        super.init(id,entity,params);cloud=(SectorEntityToken)params;name="Convergence cloud";
        entity.addTag(Tags.NON_CLICKABLE);
        if(cloud!=null)entity.getLocation().set(cloud.getLocation());
    }
    @Override public void advance(float amount) {
        if(cloud==null || !cloud.isAlive() || cloud.getContainingLocation()==null) {
            if(entity.getContainingLocation()!=null)entity.getContainingLocation().removeEntity(entity);
            return;
        }
        entity.getLocation().set(cloud.getLocation());
    }
    @Override public EnumSet<CampaignEngineLayers> getActiveLayers(){return EnumSet.noneOf(CampaignEngineLayers.class);}
    @Override public float getRenderRange(){MistStorm p=MistStorm.of(cloud);return p==null?0:p.getRenderRange();}
    @Override public String getEffectCategory(){return null;}
    @Override public boolean hasTooltip(){return false;}
    @Override public boolean containsEntity(SectorEntityToken other){return false;}
    @Override public void render(CampaignEngineLayers layer,ViewportAPI viewport){}
    @Override public void renderOnMap(float factor,float alphaMult) {
        MistStorm p=MistStorm.of(cloud);
        if(p!=null && cloud.isAlive())p.renderOnSystemMap(factor,alphaMult);
    }
}

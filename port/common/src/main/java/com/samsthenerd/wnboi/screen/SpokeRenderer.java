package com.samsthenerd.wnboi.screen;

import com.samsthenerd.wnboi.utils.RenderUtils;
import com.samsthenerd.wnboi.utils.WheelMesh;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/*
 * A modular renderer for a single spoke of a wheel.
 * Can extend and override to customize.
 */
public class SpokeRenderer{
    protected double outerRadius; // radius of the wheel
    protected double innerRadius = 0; // distance from center to the inner edge of the spoke
    protected double gap=10; // distance between adjacent spokes before adding outline. fine to edit for changing on select but otherwise should probably change with the ContextWheelScreen
    protected double angleOffset = Math.PI * 0.5; // should edit this from 

    protected double outerOutlineWeight = 0; // how thick the outline should be
    protected double innerOutlineWeight = 0; // how thick the outline should be

    protected double originX; // center of the wheel
    protected double originY;
    
    protected int sections; // number of sections, so we know arc radius
    protected int sectionIndex; // so we know which one we're actually trying to render
    
    protected int numDivisions = 4; // how many triangles to use to render the arc
    
    public double pullOutDistance = 0; // if you want to expand it like a pie chart kinda

    // these just get calculated once and then stored
    protected double startAngle;
    protected double endAngle;
    protected double midAngle;
    double gapHypot; // distance from center needed to make the gaps
    protected double offsetX; // based on gap
    protected double offsetY;

    protected boolean isSelected;

    public int curveOptions = RenderUtils.buildCurveOptions(0, 0, false, false); // controls some options about how the curves are rendered see RenderUtils#buildCurveOptions()

    protected double currentTime = 0; // updated on each render call

    protected double lastStateChange = 0; // set when selected or deselected
    protected double percentThroughAtLastChange = 1; // 0-1 used while animating to smooth out interrupted transitions. 1 is fully selected, 0 is fully deselected
    
    protected double selectTransitionDuration = 10; // how many ticks to take to transition to selected state (for the animation)
    protected double deselectTransitionDuration = 10; // how many ticks to take to transition to deselected state (for the animation)

    public ItemStack labelItemStack = ItemStack.EMPTY;
    public Entity labelEntity = null; 
    public int labelEntitySize = 16; // how big to render the entity - probably pixels
    public Component labelText = null;
    public Integer labelDist = null; // if null it will default to half the outer radius



    public SpokeRenderer(double orX, double orY, double rad, int numSecs, int secIndex){
        this.originX = orX;
        this.originY = orY;
        this.outerRadius = rad;
        this.sections = numSecs;
        this.sectionIndex = secIndex;

        initConsts();
        // WNBOI.logPrint("made a new wheel section renderer with radius " + rad + " and " + numSecs + " sections");
    }

    // make sure this gets called at some point before rendering and after changing any relevant values
    public void initConsts(){
        startAngle = 2*Math.PI *sectionIndex / sections - angleOffset;
        endAngle = 2*Math.PI *(sectionIndex+1) / sections - angleOffset;
        midAngle = 2*Math.PI * (sectionIndex + 0.5) / sections - angleOffset;
        
        gapHypot = (gap/2) * Math.sin(Math.PI / sections);
        
        offsetX = (gapHypot+pullOutDistance) * Math.cos(midAngle)/2;
        offsetY = (gapHypot+pullOutDistance) * Math.sin(midAngle)/2;
    }

    public SpokeRenderer setGap(double gap){
        this.gap = gap;
        initConsts();
        return this;
    }

    public SpokeRenderer setInnerRadius(double rad){
        this.innerRadius = rad;
        return this;
    }

    public SpokeRenderer setAngleOffset(double theta){
        this.angleOffset = theta;
        initConsts();
        return this;
    }

    public void select(){
        isSelected = true;
        updateTimeStates();
        innerOutlineWeight = 0.5;
        pullOutDistance = 10;


        initConsts();
    }

    public void unselect(){
        isSelected = false;
        updateTimeStates();
        innerOutlineWeight = 0;
        pullOutDistance = 0;

        initConsts();
    }

    private void updateTimeStates(){
        // relying on currentTime being up to date. should be since render gets called so often
        if(isSelected){ // now selecting, see how far deselecting got
            if(deselectTransitionDuration <= 0){
                percentThroughAtLastChange = 0;
            } else {
                percentThroughAtLastChange = Math.max(-(currentTime-lastStateChange) / deselectTransitionDuration + percentThroughAtLastChange, 0);
            }
        } else { // now deselecting, see how far selecting got
            if(selectTransitionDuration <= 0){
                percentThroughAtLastChange = 1;
            } else {
                percentThroughAtLastChange = Math.min((currentTime-lastStateChange) / selectTransitionDuration + percentThroughAtLastChange, 1);
            }
        }
        lastStateChange = currentTime;
    }

    public List<Vec3> getOuterCurvePoints(){
        List<Vec3> curvePointsRaw;
        if(outerRadius <= 0){
            curvePointsRaw = new ArrayList<Vec3>();
            curvePointsRaw.add(new Vec3(0,0,0)); 
        } else {
            int curveType = RenderUtils.getOuterCurve(curveOptions);
            if(curveType == 1){ // polygon
                curvePointsRaw = RenderUtils.calcPolyPoints(numDivisions, outerRadius-gapHypot, startAngle, endAngle, RenderUtils.getInvertOuter(curveOptions));
            } else { // arc / default
                curvePointsRaw = RenderUtils.calcArcPoints(numDivisions, outerRadius-gapHypot, startAngle, endAngle, RenderUtils.getInvertOuter(curveOptions));
            }
        }
        ArrayList<Vec3> curvePoints = new ArrayList<Vec3>();
        for(Vec3 point : curvePointsRaw){
            curvePoints.add(point.add(new Vec3(originX+offsetX, originY+offsetY, 0)));
        }
        return curvePoints;
    }

    public List<Vec3> getInnerCurvePoints(){
        List<Vec3> curvePointsRaw;
        if(innerRadius <= 0){
            curvePointsRaw = new ArrayList<Vec3>();
            curvePointsRaw.add(new Vec3(0,0,0)); 
        } else {
            int curveType = RenderUtils.getInnerCurve(curveOptions);
            if(curveType == 1){ // polygon
                curvePointsRaw = RenderUtils.calcPolyPoints(numDivisions, innerRadius-gapHypot, startAngle, endAngle, RenderUtils.getInvertInner(curveOptions));
            } else { // arc / default
                curvePointsRaw = RenderUtils.calcArcPoints(numDivisions, innerRadius-gapHypot, startAngle, endAngle, RenderUtils.getInvertInner(curveOptions));
            }
        }
        ArrayList<Vec3> curvePoints = new ArrayList<Vec3>();
        for(Vec3 point : curvePointsRaw){
            curvePoints.add(point.add(new Vec3(originX+offsetX, originY+offsetY, 0)));
        }
        return curvePoints;
    }

    public void drawFill(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        var outer = getOuterCurvePoints();
        var inner = getInnerCurvePoints();
        int count = Math.max(outer.size(), inner.size());
        var strip = new ArrayList<WheelMesh.Point>(count * 2);
        for (int i = 0; i < count; i++) {
            strip.add(new WheelMesh.Point(inner.get(i * inner.size() / count),
                getColorFill(i, outer.size(), inner.size(), true)));
            strip.add(new WheelMesh.Point(outer.get(i * outer.size() / count),
                getColorFill(i, outer.size(), inner.size(), false)));
        }
        WheelMesh.submitStrip(graphics, strip);
    }

    public List<Vec3> getOutlinePoints(){
        List<Vec3> outerCurvePoints = getOuterCurvePoints();
        List<Vec3> innerCurvePoints = getInnerCurvePoints();
        Collections.reverse(outerCurvePoints); // so that we go backwards around the arc
        List<Vec3> rawOutline = new ArrayList<Vec3>();
        rawOutline.addAll(innerCurvePoints);
        rawOutline.addAll(outerCurvePoints);
        rawOutline.add(innerCurvePoints.get(0)); // so that we end up back at the start
        return rawOutline;
    }

    // need to clean this up
    public void drawOutline(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (outerOutlineWeight == 0 && innerOutlineWeight == 0) return;
        var outline = RenderUtils.calcStroke(getOutlinePoints(), outerOutlineWeight, innerOutlineWeight);
        var strip = new ArrayList<WheelMesh.Point>(outline.size());
        for (int vertex = 0; vertex < outline.size(); vertex++)
            strip.add(new WheelMesh.Point(outline.get(vertex), getColorOutline(vertex)));
        WheelMesh.submitStrip(graphics, strip);
    }

    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        currentTime = level.getGameTime() + delta;
        drawFill(graphics, mouseX, mouseY, delta);
        drawOutline(graphics, mouseX, mouseY, delta);
        renderLabel(graphics, mouseX, mouseY, delta);
    }

    public void renderLabel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {}

    private int labelX() {
        double distance = labelDist == null ? outerRadius / 2 : labelDist;
        return (int)(originX + offsetX + Math.cos(midAngle) * distance);
    }

    private int labelY() {
        double distance = labelDist == null ? outerRadius / 2 : labelDist;
        return (int)(originY + offsetY + Math.sin(midAngle) * distance);
    }

    protected void renderItemLabel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (labelItemStack != null && !labelItemStack.isEmpty())
            graphics.item(labelItemStack, labelX() - 8, labelY() - 8);
    }

    public void renderEntityLabel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (labelEntity == null) return;
        var state = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(labelEntity, delta);
        state.shadowPieces.clear();
        float height = Math.max(state.boundingBoxHeight, 0.1f);
        int half = Math.max(1, labelEntitySize / 2);
        var pose = new Quaternionf().rotateZ((float)Math.PI).rotateY((float)Math.toRadians(15));
        graphics.entity(state, labelEntitySize / height, new Vector3f(0, height / 2, 0),
            pose, new Quaternionf(), labelX() - half, labelY() - half, labelX() + half, labelY() + half);
    }

    public void renderTextLabel(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (labelText == null) return;
        var font = Minecraft.getInstance().font;
        graphics.text(font, labelText, labelX() - font.width(labelText) / 2, labelY(), 0xffffffff);
    }

    // gets the color for a specific vertex. returns argb value
    public int getColorFill(int vI, int numOuter, int numInner, boolean isInner){
        return ARGB.color(150, 150, 150, 150); // solid gray
        // sample for how to have a gradient when selected:
        // if(isInner || !isSelected){
        //     return ARGB.color(96, 153, 102, 204);
        // } else {
        //     return ARGB.color(150, 38, 97, 156);
        // }
    }

    // gets the color for a specific point on the outline. returns argb value
    public int getColorOutline(int vI){
        return ARGB.color(128, 255,255,255);
        // need to add functions to determine where on outline it is - come back to this at some point
    }





}

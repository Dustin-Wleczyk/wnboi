package com.samsthenerd.wnboi.screen;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/*
 * Any wheel context screen should be extended from here and customized to fit yours needs.
 * 
 * Defaults to an 8 sectioned wheel with standard minecraft-ish colors.
 * 
 */
public class AbstractContextWheelScreen extends Screen{
    protected int numSections;

    // these are passed to the spoke renderers by default.
    protected double centerX;
    protected double centerY;
    protected double outerRadius;
    protected double innerRadius = 0;
    protected double gap = 10;
    protected double angleOffset = Math.PI * 0.5; // measured in radians off of x axis. default puts first section at 12 o'clock and goes clockwise

    protected int selectedSection = -1; // -1 means none selected
    // these determine when the mouse is considered to be in the section
    protected double lowerBoundRadius = 0;
    protected double upperBoundRadius = 0;

    protected double currentTime = 0; // updated on each render call
    protected double lastStateChange = 0; // set when selected or deselected
    protected int tooltipTickDelay = 30; // how many ticks to wait before showing the tooltip

    // use these to have the screen close when the key is released
    public KeyMapping keyBinding = null;
    public boolean requireKeydown = false;




    protected List<SpokeRenderer> spokeRenderers; // list so that we can reference them. 

    public AbstractContextWheelScreen(Component title, int numSecs){
        super(title);
        this.numSections = numSecs;
        spokeRenderers = new ArrayList<SpokeRenderer>();
    }

    public AbstractContextWheelScreen(){
        this(Component.literal("Abstract Context Wheel"), 8);
    }

    public AbstractContextWheelScreen(Component title){
        this(title, 8);
    }

    @Override
    protected void init(){
        // WNBOI.logPrint("made a new wheel screen with " + this.numSections + " sections called \"" + title.toString() + "\" | [width="+this.width+", height="+this.height+"]");
        addAllSections();
    }

    protected void initConsts(){
        this.centerX = this.width / 2.0;
        this.centerY = this.height / 2.0;

        this.outerRadius = this.height / 4.0;
        upperBoundRadius = outerRadius*1.1;
        lowerBoundRadius = outerRadius*0.1 > innerRadius ? outerRadius*0.1 : innerRadius;

        angleOffset = Math.PI * 0.5 + Math.PI / this.numSections; // so that the first spoke is centered at the top
    }

    public boolean closeWheel(boolean requireSelection) {
        if (selectedSection < 0 && requireSelection) return false;
        int section = selectedSection;
        selectedSection = -1;
        if (section >= 0) triggerSpoke(section);
        onClose();
        return true;
    }

    // something thinks that this screen shouldn't be open, but it could be wrong so override this if it needs to ignore that close request.
    // e.g. if this wheel is handled by something other than a KeyboundItem it should override this to return false with reason == 0
    // reason:
    //   0: there is no KeyboundItem in the player's hands
    public void askToClose(int reason){
        this.closeWheel(true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            updateSelectedSection((int)event.x(), (int)event.y());
            if (closeWheel(true)) return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        int section = key == InputConstants.KEY_0 ? 9 : key - InputConstants.KEY_1;
        if ((key == InputConstants.KEY_0 ||
            (key >= InputConstants.KEY_1 && key <= InputConstants.KEY_9)) && section < numSections) {
            selectedSection = section;
            return closeWheel(true);
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (keyBinding != null && keyBinding.matches(event) && requireKeydown) return closeWheel(false);
        return super.keyReleased(event);
    }

    public void triggerSpoke(int index) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendSystemMessage(Component.literal("triggered spoke " + index));
    }

    protected void addAllSections(){
        initConsts();
        spokeRenderers = new ArrayList<SpokeRenderer>(); // just to clear it
        for(int i = 0; i < this.numSections; i++){
            spokeRenderers.add(modifySpokeRenderer(genSpokeRenderer(centerX, centerY, outerRadius, numSections, i)));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        currentTime = level.getGameTime() + delta;
        updateSelectedSection(mouseX, mouseY);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        for(SpokeRenderer sr : spokeRenderers){
            sr.render(graphics, mouseX, mouseY, delta);
        }
        tryRenderTooltip(graphics, mouseX, mouseY);
    }

    public void tryRenderTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY){
        if(selectedSection != -1 && (currentTime - lastStateChange) >= tooltipTickDelay){
            doRenderTooltip(graphics, mouseX, mouseY);
        }
    }

    // override this to change the tooltip
    protected void doRenderTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY){
        graphics.setTooltipForNextFrame( Component.literal("tooltip for section " + selectedSection), mouseX, mouseY);
    }

    public boolean isPauseScreen() {
        return false;
    }

    protected SpokeRenderer genSpokeRenderer(double orX, double orY, double rad, int numSecs, int secIndex){
        return new SpokeRenderer(orX, orY, rad, numSecs, secIndex).setGap(gap).setInnerRadius(innerRadius).setAngleOffset(angleOffset);
    }

    // called on generated spoke renderers. override if you want to modify it.
    protected SpokeRenderer modifySpokeRenderer(SpokeRenderer sr){
        return sr;
    }

    protected void updateSelectedSection(int mouseX, int mouseY){
        int oldSelected = selectedSection;
        selectedSection = getSectionIndexFromMouse(mouseX, mouseY);
        if(oldSelected == selectedSection){
            return;
        }
        if(oldSelected != -1){
            spokeRenderers.get(oldSelected).unselect();;
        }
        if(selectedSection != -1){
            spokeRenderers.get(selectedSection).select();
        }
        lastStateChange = currentTime;
    }

    protected int getSectionIndexFromMouse(int mouseX, int mouseY){
        double diffX = mouseX - centerX;
        double diffY = mouseY - centerY;
        if(diffX == 0 && diffY == 0){
            // center
            return -1;
        }
        double dist = Math.sqrt(diffX * diffX + diffY * diffY);
        if(dist < lowerBoundRadius || dist > upperBoundRadius){
            // outside of the wheel
            return -1;
        }
        // otherwise inside the wheel
        double theta;
        if(diffX == 0){
            if(diffY > 0){
                theta = Math.PI * 0.5;
            }else{
                theta = Math.PI * 1.5;
            }
        } else {
            theta = Math.atan(diffY / diffX);
            if(diffX < 0){
                theta += Math.PI;
            }
        }
        return getSectionIndexFromAngle(theta);
    }

    protected int getSectionIndexFromAngle(double theta){
        theta += angleOffset;
        theta += Math.PI * 8; // make sure it's positive
        if (numSections <= 0) return -1;
        theta %= Math.PI * 2; // make sure it's less than 2pi
        return (int) Math.floor(theta / (2 * Math.PI) * numSections) ;
    }
}

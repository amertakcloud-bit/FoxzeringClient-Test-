package com.foxzeringc.client.ui.widget;

import com.foxzeringc.client.ui.render.AnimationUtil;
import com.foxzeringc.client.ui.render.UiRenderer;

public abstract class FoxzeringWidget {

    protected float x;
    protected float y;
    protected float width;
    protected float height;
    protected boolean hovered;
    protected boolean visible = true;
    protected boolean enabled = true;
    protected String tooltip;

    protected final AnimationUtil.SmoothValue hoverProgress = new AnimationUtil.SmoothValue(0f, 120f);

    protected FoxzeringWidget(float x, float y, float width, float height) {
        this(x, y, width, height, null);
    }

    protected FoxzeringWidget(float x, float y, float width, float height, String tooltip) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.tooltip = tooltip;
    }

    public void render(UiRenderer ui, double mouseX, double mouseY, float dt) {
        if (!visible) {
            hovered = false;
            return;
        }
        hovered = enabled && isMouseOver(mouseX, mouseY);
        hoverProgress.setTarget(hovered ? 1f : 0f);
        hoverProgress.update(dt);
        onRender(ui, mouseX, mouseY, dt);
    }

    protected abstract void onRender(UiRenderer ui, double mouseX, double mouseY, float dt);

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return false;
    }

    public boolean charTyped(char codePoint, int modifiers) {
        return false;
    }

    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    protected float getHoverProgress() {
        return hoverProgress.get();
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public void setPosition(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void setSize(float width, float height) {
        this.width = width;
        this.height = height;
    }

    public void setBounds(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public boolean isHovered() {
        return hovered;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getTooltip() {
        return tooltip;
    }

    public void setTooltip(String tooltip) {
        this.tooltip = tooltip;
    }
}

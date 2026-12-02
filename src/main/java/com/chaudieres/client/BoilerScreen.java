package com.chaudieres.client;

import com.chaudieres.ChaudieresMod;
import com.chaudieres.block.entity.BoilerBlockEntity;
import com.chaudieres.menu.BoilerMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Interface de la chaudière : fond texturé (textures/gui/boiler.png), manomètre à aiguille,
 * tubes thermomètre / niveau d'eau / usure de la soupape et flamme de combustion.
 */
public class BoilerScreen extends AbstractContainerScreen<BoilerMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChaudieresMod.MODID, "textures/gui/boiler.png");

    // Position des éléments (ces valeurs correspondent au dessin de la texture)
    private static final int TUBE_Y = 28;
    private static final int TUBE_W = 8;
    private static final int TUBE_H = 30;
    private static final int TEMP_X = 58;
    private static final int WATER_X = 84;
    private static final int WEAR_X = 150;
    private static final int DIAL_CX = 125;
    private static final int DIAL_CY = 43;
    private static final int DIAL_R = 18;
    private static final int FLAME_X = 22;
    private static final int FLAME_Y = 20;
    private static final int COLUMN_CX = 29;

    private static final int HEADER_Y = 16;
    private static final int VALUE_Y = 62;

    private static final float TEMP_MAX_DISPLAY = 120f;

    public BoilerScreen(BoilerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.titleLabelY = 4;
        this.inventoryLabelY = 73;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("-"), button -> sendButton(BoilerMenu.BUTTON_LOWER))
                .bounds(leftPos + 9, topPos + 42, 18, 14).build());
        addRenderableWidget(Button.builder(Component.literal("+"), button -> sendButton(BoilerMenu.BUTTON_RAISE))
                .bounds(leftPos + 31, topPos + 42, 18, 14).build());
    }

    private void sendButton(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderGaugeTooltips(g, mouseX, mouseY);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        drawFlame(g);
        drawTube(g, TEMP_X, menu.getTemperature() / TEMP_MAX_DISPLAY, temperatureColor(menu.getTemperature()));
        drawTube(g, WATER_X, menu.getWater() / (float) menu.getCapacity(), 0xFF3F76E4);
        drawTube(g, WEAR_X, menu.getValveWear() / 100f, wearColor(menu.getValveWear()));
        drawDial(g);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xFFE8EAEE, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFB8BCC4, false);

        String radiators = Component.translatable("gui.chaudieres.radiators", menu.getRadiators()).getString();
        g.drawString(font, radiators, imageWidth - 8 - font.width(radiators), titleLabelY, 0xFFB8BCC4, false);

        drawCentered(g, Component.translatable("gui.chaudieres.header.setpoint").getString(),
                COLUMN_CX, HEADER_Y, 0xFFB8BCC4);
        drawCentered(g, menu.getSetpoint() + "°C", COLUMN_CX, VALUE_Y, 0xFFF2B233);

        boolean alert = menu.getPressure() >= BoilerBlockEntity.VALVE_OPEN_BAR;
        int headerColor = 0xFFB8BCC4;
        int valueColor = 0xFFE0E2E6;

        drawCentered(g, Component.translatable("gui.chaudieres.header.temperature").getString(),
                TEMP_X + TUBE_W / 2, HEADER_Y, headerColor);
        drawCentered(g, Component.translatable("gui.chaudieres.header.water").getString(),
                WATER_X + TUBE_W / 2, HEADER_Y, headerColor);
        drawCentered(g, Component.translatable("gui.chaudieres.header.pressure").getString(),
                DIAL_CX, HEADER_Y, headerColor);
        drawCentered(g, Component.translatable("gui.chaudieres.header.valve").getString(),
                WEAR_X + TUBE_W / 2, HEADER_Y, headerColor);

        drawCentered(g, menu.getTemperature() + "°C", TEMP_X + TUBE_W / 2, VALUE_Y, valueColor);
        drawCentered(g, Math.min(100, menu.getWater() * 100 / menu.getCapacity()) + "%",
                WATER_X + TUBE_W / 2, VALUE_Y, valueColor);
        drawCentered(g, String.format(Locale.ROOT, "%.1f", menu.getPressure()) + " bar",
                DIAL_CX, VALUE_Y, alert ? 0xFFFF6A5A : valueColor);
        drawCentered(g, menu.getValveWear() + "%", WEAR_X + TUBE_W / 2, VALUE_Y,
                menu.getValveWear() >= 75 ? 0xFFFF6A5A : valueColor);
    }

    // ------------------------------------------------------------------ éléments dynamiques

    private void drawFlame(GuiGraphics g) {
        int x = leftPos + FLAME_X;
        int y = topPos + FLAME_Y;
        g.blit(TEXTURE, x, y, 176, 0, 14, 14); // flamme éteinte
        if (menu.isBurnerFiring()) {
            g.blit(TEXTURE, x, y, 190, 0, 14, 14); // flamme allumée
        }
    }

    private void drawTube(GuiGraphics g, int innerX, float fraction, int color) {
        int x0 = leftPos + innerX;
        int bottom = topPos + TUBE_Y + TUBE_H;
        int filled = Math.round(TUBE_H * Mth.clamp(fraction, 0f, 1f));
        if (filled <= 0) {
            return;
        }
        int top = bottom - filled;
        int light = brighten(color);
        g.fill(x0, top, x0 + TUBE_W, bottom, color);
        g.fill(x0 + 1, top, x0 + 3, bottom, light); // reflet sur le verre
        g.fill(x0, top, x0 + TUBE_W, top + 1, light); // surface du liquide
    }

    private void drawDial(GuiGraphics g) {
        float pressure = menu.getPressure();
        float fraction = Mth.clamp(pressure / 5f, 0f, 1f);
        double angle = Math.toRadians(225.0 - 270.0 * fraction);
        int cx = leftPos + DIAL_CX;
        int cy = topPos + DIAL_CY;
        int ex = cx + (int) Math.round(12 * Math.cos(angle));
        int ey = cy - (int) Math.round(12 * Math.sin(angle));

        drawLine(g, cx, cy, ex, ey, 0xFFFF5A48);
        boolean alert = pressure >= BoilerBlockEntity.VALVE_OPEN_BAR;
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, alert ? 0xFFFF2020 : 0xFFD0D4DA);
    }

    private static void drawLine(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0);
        int dy = -Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        while (true) {
            g.fill(x0, y0, x0 + 1, y0 + 1, color);
            if (x0 == x1 && y0 == y1) {
                break;
            }
            int e2 = 2 * err;
            if (e2 >= dy) {
                err += dy;
                x0 += sx;
            }
            if (e2 <= dx) {
                err += dx;
                y0 += sy;
            }
        }
    }

    private static int temperatureColor(int temperature) {
        if (temperature < 60) {
            return 0xFF4DB6E8;
        }
        return temperature < 90 ? 0xFFF2B233 : 0xFFE5472B;
    }

    private static int wearColor(int wear) {
        if (wear < 40) {
            return 0xFF4CB04C;
        }
        return wear < 75 ? 0xFFE0B030 : 0xFFD03030;
    }

    private static int brighten(int argb) {
        int r = Math.min(255, ((argb >> 16) & 0xFF) + 45);
        int gr = Math.min(255, ((argb >> 8) & 0xFF) + 45);
        int b = Math.min(255, (argb & 0xFF) + 45);
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }

    private void drawCentered(GuiGraphics g, String text, int centerX, int y, int color) {
        g.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    // ------------------------------------------------------------------ infobulles

    private boolean hover(int mouseX, int mouseY, int x, int y, int w, int h) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + w
                && mouseY >= topPos + y && mouseY < topPos + y + h;
    }

    private void renderGaugeTooltips(GuiGraphics g, int mouseX, int mouseY) {
        Component tooltip = null;
        if (hover(mouseX, mouseY, TEMP_X - 2, TUBE_Y - 2, TUBE_W + 4, TUBE_H + 4)) {
            tooltip = Component.translatable("gui.chaudieres.temperature", menu.getTemperature());
        } else if (hover(mouseX, mouseY, WATER_X - 2, TUBE_Y - 2, TUBE_W + 4, TUBE_H + 4)) {
            tooltip = Component.translatable("gui.chaudieres.water", menu.getWater(), menu.getCapacity());
        } else if (hover(mouseX, mouseY, WEAR_X - 2, TUBE_Y - 2, TUBE_W + 4, TUBE_H + 4)) {
            tooltip = Component.translatable("gui.chaudieres.valve", menu.getValveWear() + " %");
        } else if (hover(mouseX, mouseY, DIAL_CX - DIAL_R, DIAL_CY - DIAL_R, DIAL_R * 2, DIAL_R * 2)) {
            tooltip = Component.translatable("gui.chaudieres.pressure",
                    String.format(Locale.ROOT, "%.2f", menu.getPressure()));
        }
        if (tooltip != null) {
            g.renderTooltip(font, tooltip, mouseX, mouseY);
        } else if (hover(mouseX, mouseY, 8, 16, 44, 24) || hover(mouseX, mouseY, 0, 0, imageWidth, 14)) {
            g.renderComponentTooltip(font, circuitLines(), mouseX, mouseY);
        }
    }

    private List<Component> circuitLines() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.chaudieres.circuit", menu.getTier()));
        lines.add(Component.translatable(menu.isBurnerFiring() ? "gui.chaudieres.burner_on" : "gui.chaudieres.burner_off"));
        lines.add(Component.translatable(menu.isCalling() ? "gui.chaudieres.calling" : "gui.chaudieres.satisfied"));
        lines.add(Component.translatable(menu.isPumpRunning() ? "gui.chaudieres.pump_on"
                : (menu.getPumps() > 0 ? "gui.chaudieres.pump_stopped" : "gui.chaudieres.pump_none")));
        lines.add(Component.translatable(menu.isValveOpen() ? "gui.chaudieres.valve_open" : "gui.chaudieres.valve_closed"));
        lines.add(Component.translatable("gui.chaudieres.equipment", menu.getRadiators(), menu.getBalloons(),
                menu.getVessels()));
        lines.add(Component.translatable("gui.chaudieres.air", menu.getAirPercent()));
        if (menu.hasOutdoor()) {
            lines.add(Component.translatable("gui.chaudieres.outdoor", menu.getOutdoor(), menu.getEffectiveSetpoint()));
        } else {
            lines.add(Component.translatable("gui.chaudieres.no_sensor"));
        }
        return lines;
    }
}

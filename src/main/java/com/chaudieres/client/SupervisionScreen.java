package com.chaudieres.client;

import com.chaudieres.menu.SupervisionMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Tableau de bord de supervision, dessiné entièrement par code : barres, générateurs, ballons ECS, historique
 * (température, consigne, pression) sur ~3 minutes, état des brûleurs et bandeau d'alarmes.
 */
public class SupervisionScreen extends AbstractContainerScreen<SupervisionMenu> {
    private static final int W = 256;
    private static final int H = 214;

    private static final int HISTORY = 96;       // nombre d'échantillons conservés
    private static final int SAMPLE_TICKS = 40;  // 1 échantillon toutes les 2 s

    private static final int BG = 0xFF2A2E35;
    private static final int PANEL = 0xFF20242A;
    private static final int BAR_BG = 0xFF14171B;
    private static final int TITLE_BG = 0xFF1A1D22;
    private static final int TEXT = 0xFFE0E2E6;
    private static final int DIM = 0xFF9AA0A9;
    private static final int GREEN = 0xFF58C46A;
    private static final int AMBER = 0xFFF2B233;
    private static final int RED = 0xFFE5472B;
    private static final int BLUE = 0xFF4DA3E8;
    private static final int GRID = 0xFF343941;

    private final float[] temps = new float[HISTORY];
    private final float[] targets = new float[HISTORY];
    private final float[] pressures = new float[HISTORY];
    private int samples = 0;
    private int lastIndex = -1;
    private int ticks = 0;

    public SupervisionScreen(SupervisionMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = W;
        this.imageHeight = H;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("<"), b -> send(SupervisionMenu.BUTTON_PREV))
                .bounds(leftPos + 8, topPos + 20, 16, 14).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> send(SupervisionMenu.BUTTON_NEXT))
                .bounds(leftPos + 134, topPos + 20, 16, 14).build());
        addRenderableWidget(Button.builder(Component.literal("-"), b -> send(SupervisionMenu.BUTTON_LOWER))
                .bounds(leftPos + 196, topPos + 20, 16, 14).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> send(SupervisionMenu.BUTTON_RAISE))
                .bounds(leftPos + 232, topPos + 20, 16, 14).build());
    }

    private void send(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (menu.count() == 0) {
            return;
        }
        if (menu.index() != lastIndex) {
            // autre chaudière : on repart d'un historique vide
            lastIndex = menu.index();
            samples = 0;
            ticks = 0;
        }
        if (ticks++ % SAMPLE_TICKS == 0) {
            if (samples == HISTORY) {
                System.arraycopy(temps, 1, temps, 0, HISTORY - 1);
                System.arraycopy(targets, 1, targets, 0, HISTORY - 1);
                System.arraycopy(pressures, 1, pressures, 0, HISTORY - 1);
                samples--;
            }
            temps[samples] = menu.temperature();
            targets[samples] = menu.target();
            pressures[samples] = menu.pressure();
            samples++;
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF0E1013);
        g.fill(x, y, x + W, y + H, BG);
        g.fill(x, y, x + W, y + 16, TITLE_BG);
        if (menu.count() == 0) {
            return;
        }
        // barres : température, pression, eau, ballons
        bar(g, 8, 47, 122, Mth.clamp(menu.temperature() / 100f, 0f, 1f), tempColor(menu.temperature()),
                Mth.clamp(menu.target() / 100f, 0f, 1f));
        bar(g, 8, 71, 122, Mth.clamp(menu.pressure() / 5f, 0f, 1f), pressureColor(menu.pressure()), 3f / 5f);
        bar(g, 8, 95, 122, menu.waterPercent() / 100f, BLUE, -1f);
        if (menu.balloons() > 0) {
            bar(g, 8, 119, 122, Mth.clamp((menu.balloonTemp() - 20) / 50f, 0f, 1f),
                    menu.balloonTemp() >= 45 ? GREEN : AMBER, 25f / 50f);
        } else {
            bar(g, 8, 119, 122, 0f, BLUE, -1f);
        }
        // générateurs : un carré par brûleur / résistance
        for (int i = 0; i < Math.min(12, menu.sources()); i++) {
            int sx = x + 140 + i * 9;
            int sy = y + 47;
            g.fill(sx, sy, sx + 8, sy + 8, 0xFF0E1013);
            g.fill(sx + 1, sy + 1, sx + 7, sy + 7, i < menu.stagesOn() ? (menu.firing() ? GREEN : AMBER) : 0xFF3A3F47);
        }
        drawHistory(g, x + 8, y + 146, W - 16, 40);
    }

    private void drawHistory(GuiGraphics g, int gx, int gy, int gw, int gh) {
        g.fill(gx - 1, gy - 1, gx + gw + 1, gy + gh + 1, 0xFF0E1013);
        g.fill(gx, gy, gx + gw, gy + gh, PANEL);
        for (int i = 1; i < 4; i++) {
            g.fill(gx, gy + gh * i / 4, gx + gw, gy + gh * i / 4 + 1, GRID);
        }
        if (samples < 2) {
            return;
        }
        // échelle : 0 à 100 °C en haut, pression 0 à 5 bar (même hauteur)
        for (int i = 0; i < samples; i++) {
            int px = gx + Math.round((float) i * (gw - 1) / (HISTORY - 1));
            int pyTemp = gy + gh - 1 - Math.round(Mth.clamp(temps[i] / 100f, 0f, 1f) * (gh - 1));
            int pyTarget = gy + gh - 1 - Math.round(Mth.clamp(targets[i] / 100f, 0f, 1f) * (gh - 1));
            int pyPressure = gy + gh - 1 - Math.round(Mth.clamp(pressures[i] / 5f, 0f, 1f) * (gh - 1));
            if (i % 2 == 0) {
                g.fill(px, pyTarget, px + 1, pyTarget + 1, 0xFF8A8F98);        // consigne (pointillés)
            }
            g.fill(px, pyPressure, px + 1, pyPressure + 1, GREEN);                // pression
            int previous = gy + gh - 1 - Math.round(Mth.clamp(temps[Math.max(0, i - 1)] / 100f, 0f, 1f) * (gh - 1));
            g.fill(px, Math.min(pyTemp, previous), px + 1, Math.max(pyTemp, previous) + 1, AMBER); // température
        }
    }

    private void bar(GuiGraphics g, int rx, int ry, int width, float fraction, int color, float marker) {
        int x = leftPos + rx;
        int y = topPos + ry;
        g.fill(x - 1, y - 1, x + width + 1, y + 9, 0xFF0E1013);
        g.fill(x, y, x + width, y + 8, BAR_BG);
        int filled = Math.round(width * Mth.clamp(fraction, 0f, 1f));
        if (filled > 0) {
            g.fill(x, y, x + filled, y + 8, color);
            g.fill(x, y, x + filled, y + 2, brighten(color));
        }
        if (marker >= 0f) {
            int mx = x + Math.round(width * Mth.clamp(marker, 0f, 1f));
            g.fill(mx, y - 2, mx + 1, y + 10, 0xFFFFFFFF);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, tr("gui.chaudieres.sup.title"), 8, 4, TEXT, false);
        String outdoor = menu.hasOutdoor() ? tr("gui.chaudieres.sup.outdoor", menu.outdoor())
                : tr("gui.chaudieres.sup.no_sensor");
        g.drawString(font, outdoor, W - 8 - font.width(outdoor), 4, menu.hasOutdoor() ? BLUE : DIM, false);

        if (menu.count() == 0) {
            String none = tr("gui.chaudieres.sup.none");
            g.drawString(font, none, (W - font.width(none)) / 2, H / 2 - 4, AMBER, false);
            return;
        }

        // sélection de la chaudière et consigne
        g.drawString(font, tr("gui.chaudieres.sup.boiler", menu.index(), menu.count(), menu.tier()), 28, 24, TEXT, false);
        g.drawString(font, tr("gui.chaudieres.sup.setpoint", menu.baseSetpoint()), 154, 24, AMBER, false);

        // colonne de gauche : barres
        g.drawString(font, tr("gui.chaudieres.sup.temp", menu.temperature(), menu.target()), 8, 36, DIM, false);
        g.drawString(font, tr("gui.chaudieres.sup.pressure", String.format(Locale.ROOT, "%.2f", menu.pressure())),
                8, 60, DIM, false);
        g.drawString(font, tr("gui.chaudieres.sup.water", menu.waterLiters(), menu.waterPercent()), 8, 84, DIM, false);
        g.drawString(font, menu.balloons() > 0
                ? tr("gui.chaudieres.sup.tanks", menu.balloonTemp(), menu.balloonStock())
                : tr("gui.chaudieres.sup.no_tank"), 8, 108, DIM, false);

        // colonne de droite : générateurs, puissance, énergie, brûleurs
        g.drawString(font, tr("gui.chaudieres.sup.generators", menu.stagesOn(), menu.sources()), 140, 36, DIM, false);
        g.drawString(font, tr("gui.chaudieres.sup.power", String.format(Locale.ROOT, "%.1f", menu.powerKw())),
                140, 60, TEXT, false);
        g.drawString(font, tr("gui.chaudieres.sup.energy", String.format(Locale.ROOT, "%.2f", menu.energyKwh())),
                140, 71, TEXT, false);
        g.drawString(font, tr(menu.calling() ? "gui.chaudieres.sup.calling" : "gui.chaudieres.sup.satisfied"),
                140, 82, menu.calling() ? AMBER : GREEN, false);
        g.drawString(font, tr("gui.chaudieres.sup.cascade", menu.cascadeSize()), 140, 93, TEXT, false);
        g.drawString(font, tr("gui.chaudieres.sup.radiators", menu.radiators(), menu.radiatorSetting()),
                140, 104, TEXT, false);
        g.drawString(font, tr("gui.chaudieres.sup.burners", menu.soot(), menu.fuelItems()), 140, 115,
                menu.soot() >= 70 ? AMBER : TEXT, false);

        if (menu.solarPanels() > 0) {
            g.drawString(font, tr("gui.chaudieres.sup.solar", menu.solarPanels(),
                    String.format(Locale.ROOT, "%.1f", menu.solarTenthsKw() / 10f)), 140, 124, BLUE, false);
        }

        // historique : légende
        g.drawString(font, tr("gui.chaudieres.sup.history"), 8, 133, DIM, false);
        legend(g, 120, 133, AMBER, tr("gui.chaudieres.sup.legend.temp"));
        legend(g, 170, 133, 0xFF8A8F98, tr("gui.chaudieres.sup.legend.target"));
        legend(g, 214, 133, GREEN, tr("gui.chaudieres.sup.legend.pressure"));

        // pastilles d'état
        chip(g, 8, 190, tr("gui.chaudieres.sup.pump"), menu.pump());
        chip(g, 70, 190, tr("gui.chaudieres.sup.dhw"), menu.dhwPriority());
        chip(g, 132, 190, tr("gui.chaudieres.sup.valve"), !menu.valveOpen());
        chip(g, 194, 190, tr("gui.chaudieres.sup.draft"), menu.burnersNoDraft() == 0);

        // alarme principale
        int color = GREEN;
        String message = tr("gui.chaudieres.sup.ok");
        if (menu.pressure() >= 3f || menu.valveOpen()) {
            color = RED;
            message = tr("gui.chaudieres.sup.alarm.pressure");
        } else if (menu.temperature() >= 95) {
            color = RED;
            message = tr("gui.chaudieres.sup.alarm.hot");
        } else if (menu.waterPercent() < 30) {
            color = RED;
            message = tr("gui.chaudieres.sup.alarm.water");
        } else if (menu.burnersNoDraft() > 0) {
            color = RED;
            message = tr("gui.chaudieres.sup.alarm.draft", menu.burnersNoDraft());
        } else if (menu.radiators() > 0 && !menu.pump()) {
            color = AMBER;
            message = tr("gui.chaudieres.sup.alarm.pump");
        } else if (menu.burnersNoFuel() > 0) {
            color = AMBER;
            message = tr("gui.chaudieres.sup.alarm.fuel", menu.burnersNoFuel());
        } else if (menu.airPercent() >= 10) {
            color = AMBER;
            message = tr("gui.chaudieres.sup.alarm.air", menu.airPercent());
        } else if (menu.soot() >= 70) {
            color = AMBER;
            message = tr("gui.chaudieres.sup.alarm.soot", menu.soot());
        } else if (menu.valveWear() >= 75) {
            color = AMBER;
            message = tr("gui.chaudieres.sup.alarm.wear");
        }
        g.fill(8, 200, W - 8, 212, 0xFF14171B);
        g.fill(8, 200, 11, 212, color);
        g.drawString(font, message, 16, 202, color, false);
    }

    private void legend(GuiGraphics g, int x, int y, int color, String text) {
        g.fill(x, y + 3, x + 6, y + 5, color);
        g.drawString(font, text, x + 9, y, DIM, false);
    }

    private void chip(GuiGraphics g, int x, int y, String text, boolean on) {
        g.fill(x, y + 1, x + 6, y + 7, on ? GREEN : 0xFF5A5F68);
        g.drawString(font, text, x + 10, y, on ? TEXT : DIM, false);
    }

    private static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    private static int tempColor(int temperature) {
        if (temperature < 60) {
            return BLUE;
        }
        return temperature < 90 ? AMBER : RED;
    }

    private static int pressureColor(float pressure) {
        if (pressure < 2.5f) {
            return GREEN;
        }
        return pressure < 3f ? AMBER : RED;
    }

    private static int brighten(int argb) {
        int r = Math.min(255, ((argb >> 16) & 0xFF) + 40);
        int gr = Math.min(255, ((argb >> 8) & 0xFF) + 40);
        int b = Math.min(255, (argb & 0xFF) + 40);
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }
}

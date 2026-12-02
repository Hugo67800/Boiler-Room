package com.chaudieres.client;

import com.chaudieres.ChaudieresMod;
import com.chaudieres.menu.BurnerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** Interface du brûleur (textures/gui/burner.png) : flamme, encrassement (tube) et rendement. */
public class BurnerScreen extends AbstractContainerScreen<BurnerMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChaudieresMod.MODID, "textures/gui/burner.png");

    private static final int TUBE_X = 96;
    private static final int TUBE_Y = 28;
    private static final int TUBE_W = 8;
    private static final int TUBE_H = 30;
    private static final int FLAME_X = 45;
    private static final int FLAME_Y = 18;

    public BurnerScreen(BurnerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.titleLabelY = 4;
        this.inventoryLabelY = 73;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (mouseX >= leftPos + TUBE_X - 2 && mouseX < leftPos + TUBE_X + TUBE_W + 2
                && mouseY >= topPos + TUBE_Y - 2 && mouseY < topPos + TUBE_Y + TUBE_H + 2) {
            g.renderTooltip(font, Component.translatable("gui.chaudieres.soot", menu.getSoot()), mouseX, mouseY);
        } else if (menu.getDraft() != 0 && mouseX >= leftPos + 112 && mouseX < leftPos + 172
                && mouseY >= topPos + 42 && mouseY < topPos + 54) {
            g.renderTooltip(font, Component.translatable("gui.chaudieres.draft." + menu.getDraft()), mouseX, mouseY);
        } else {
            renderTooltip(g, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        int fx = leftPos + FLAME_X;
        int fy = topPos + FLAME_Y;
        g.blit(TEXTURE, fx, fy, 176, 0, 14, 14);
        if (menu.getBurnTime() > 0 && menu.getBurnTotal() > 0) {
            int h = Mth.clamp(Math.round(14f * menu.getBurnTime() / menu.getBurnTotal()), 1, 14);
            g.blit(TEXTURE, fx, fy + 14 - h, 190, 14 - h, 14, h);
        }

        // tube d'encrassement
        int soot = Mth.clamp(menu.getSoot(), 0, 100);
        int filled = Math.round(TUBE_H * soot / 100f);
        if (filled > 0) {
            int x0 = leftPos + TUBE_X;
            int bottom = topPos + TUBE_Y + TUBE_H;
            int color = soot < 40 ? 0xFF8A8F98 : (soot < 75 ? 0xFF5A5E66 : 0xFF2C2E33);
            g.fill(x0, bottom - filled, x0 + TUBE_W, bottom, color);
            g.fill(x0 + 1, bottom - filled, x0 + 3, bottom, 0xFFA0A5AE);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xFFE8EAEE, false);
        String tier = Component.translatable("gui.chaudieres.tier", menu.getTier()).getString();
        g.drawString(font, tier, imageWidth - 8 - font.width(tier), titleLabelY, 0xFFB8BCC4, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFB8BCC4, false);

        drawCentered(g, Component.translatable("gui.chaudieres.header.soot").getString(),
                TUBE_X + TUBE_W / 2, 16, 0xFFB8BCC4);
        drawCentered(g, menu.getSoot() + "%", TUBE_X + TUBE_W / 2, 62, 0xFFE0E2E6);

        String efficiency = Component.translatable("gui.chaudieres.efficiency", menu.getEfficiency()).getString();
        g.drawString(font, efficiency, 114, 30, 0xFFE0E2E6, false);

        String key = switch (menu.getState()) {
            case 1 -> "gui.chaudieres.burner.on";
            case 2 -> "gui.chaudieres.burner.cut";
            case 3 -> "gui.chaudieres.burner.nodraft";
            default -> "gui.chaudieres.burner.off";
        };
        int color = menu.getState() == 1 ? 0xFF7CE07C : (menu.getState() >= 2 ? 0xFFFF6A5A : 0xFFB8BCC4);
        g.drawString(font, Component.translatable(key).getString(), 114, 44, color, false);
    }

    private void drawCentered(GuiGraphics g, String text, int centerX, int y, int color) {
        g.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }
}

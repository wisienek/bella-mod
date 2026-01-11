package net.wisienek.bellamod.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.data.RaceAttribute;
import net.wisienek.bellamod.data.RaceSpecialization;
import net.wisienek.bellamod.data.RaceTemplate;

import java.util.List;
import java.util.Set;

/**
 * Renders race details (base stats, specializations, attributes) in a reusable
 * way.
 * Used in both read mode and edit mode, with consistent spacing matching
 * RaceSelectionStepContent.
 * 
 * This class ensures that race information is displayed identically across:
 * - Character creation (RaceSelectionStepContent)
 * - Profile view (read mode)
 * - Profile editing (edit mode, admin only)
 */
public class RaceDetailsRenderer {

    private RaceSpecialization hoveredSpecialization = null;
    private RaceAttribute hoveredAttribute = null;

    /**
     * Renders race details (base stats, specializations, attributes).
     * 
     * @param g                 Graphics context
     * @param raceTemplate      The race template to render
     * @param data              Player data for checking selections
     * @param x                 Starting X position
     * @param startY            Starting Y position (will be modified to return the
     *                          end Y)
     * @param contentAreaTop    Top of visible area
     * @param contentAreaBottom Bottom of visible area
     * @param availableWidth    Available width for rendering
     * @param mouseX            Mouse X position for hover detection
     * @param mouseY            Mouse Y position for hover detection
     * @param isEditMode        Whether we're in edit mode (affects spacing)
     * @return The Y position after rendering all details
     */
    public int renderRaceDetails(GuiGraphics g, RaceTemplate raceTemplate, PlayerCharacterData data,
            int x, int startY, int contentAreaTop, int contentAreaBottom,
            int availableWidth, int mouseX, int mouseY, boolean isEditMode) {
        Font font = Minecraft.getInstance().font;
        int renderY = startY;

        // Reset hover state
        hoveredSpecialization = null;
        hoveredAttribute = null;

        // Spacing before base stats (matching both modes)
        renderY += 2;

        // Base Stats Header
        if (isVisible(renderY, font.lineHeight, contentAreaTop, contentAreaBottom)) {
            g.drawString(font, Component.translatable("bellamod.character.creation.base_stats"),
                    x, renderY, 0xAAAAAA, false);
        }
        renderY += isEditMode ? 12 : font.lineHeight + 2;

        // Base Stats Values
        if (isVisible(renderY, font.lineHeight, contentAreaTop, contentAreaBottom)) {
            g.drawString(font,
                    Component.translatable("bellamod.character.creation.strength").getString() + ": "
                            + raceTemplate.getBaseStrength(),
                    x + 10, renderY, 0xFFFFFF, false);
            g.drawString(font,
                    Component.translatable("bellamod.character.creation.agility").getString() + ": "
                            + raceTemplate.getBaseAgility(),
                    x + 100, renderY, 0xFFFFFF, false);
            g.drawString(font,
                    Component.translatable("bellamod.character.creation.intelligence").getString() + ": "
                            + raceTemplate.getBaseIntelligence(),
                    x + 190, renderY, 0xFFFFFF, false);
        }
        renderY += isEditMode ? 20 : font.lineHeight + 8;

        // Specializations
        List<RaceSpecialization> specs = raceTemplate.getSpecializations();
        if (!specs.isEmpty()) {
            if (isVisible(renderY, font.lineHeight, contentAreaTop, contentAreaBottom)) {
                g.drawString(font, Component.translatable("bellamod.character.creation.specializations"),
                        x, renderY, 0xAAAAAA, false);
            }
            renderY += isEditMode ? 12 : font.lineHeight + 2;

            for (RaceSpecialization spec : specs) {
                boolean isSelected = spec.getId().equals(data != null ? data.getRaceSpecialization() : "");
                int lineHeight = isEditMode ? 14 : font.lineHeight + 2;
                boolean isVisibleLine = isVisible(renderY, lineHeight, contentAreaTop, contentAreaBottom);
                boolean isHovered = isVisibleLine && mouseX >= x && mouseX < x + availableWidth
                        && mouseY >= renderY && mouseY < renderY + lineHeight;

                if (isHovered) {
                    hoveredSpecialization = spec;
                    if (isVisible(renderY, isEditMode ? 12 : font.lineHeight, contentAreaTop, contentAreaBottom)) {
                        g.fill(x, renderY - 2, x + availableWidth, renderY + (isEditMode ? 12 : font.lineHeight),
                                0x33FFFFFF);
                    }
                }

                if (isVisible(renderY, isEditMode ? 14 : font.lineHeight, contentAreaTop, contentAreaBottom)) {
                    int specColor = isSelected ? 0xFF55FF55 : 0xFFFFFF;
                    String indicator = isSelected
                            ? Component.translatable("bellamod.character.creation.indicator.selected").getString()
                            : Component.translatable("bellamod.character.creation.indicator.unselected").getString();
                    String specText = indicator + TextSanitizer.stripLegacyFormatting(spec.getName());
                    g.drawString(font, specText, x + 10, renderY, specColor, false);
                }
                renderY += lineHeight;
            }
        }

        // Positive Attributes
        List<RaceAttribute> posAttrs = raceTemplate.getPositiveAttributes();
        if (!posAttrs.isEmpty()) {
            renderY += 5;
            if (isVisible(renderY, font.lineHeight, contentAreaTop, contentAreaBottom)) {
                g.drawString(font, Component.translatable("bellamod.character.creation.positive_attributes"),
                        x, renderY, 0x55FF55, false);
            }
            renderY += isEditMode ? 12 : font.lineHeight + 2;

            Set<String> selectedAttributeIds = data != null ? Set.copyOf(data.getSelectedAttributeIds()) : Set.of();

            for (RaceAttribute attr : posAttrs) {
                boolean isSelected = selectedAttributeIds.contains(attr.getId());
                int lineHeight = isEditMode ? 14 : font.lineHeight + 2;
                boolean isVisibleLine = isVisible(renderY, lineHeight, contentAreaTop, contentAreaBottom);
                boolean isHovered = isVisibleLine && mouseX >= x && mouseX < x + availableWidth
                        && mouseY >= renderY && mouseY < renderY + lineHeight;

                if (isHovered && hoveredSpecialization == null) {
                    hoveredAttribute = attr;
                    if (isVisible(renderY, isEditMode ? 12 : font.lineHeight, contentAreaTop, contentAreaBottom)) {
                        g.fill(x, renderY - 2, x + availableWidth, renderY + (isEditMode ? 12 : font.lineHeight),
                                0x33FFFFFF);
                    }
                }

                if (isVisible(renderY, isEditMode ? 14 : font.lineHeight, contentAreaTop, contentAreaBottom)) {
                    int attrColor = isSelected ? 0xFF55FF55 : 0xFFFFFF;
                    String indicator = isSelected
                            ? Component.translatable("bellamod.character.creation.indicator.selected").getString()
                            : Component.translatable("bellamod.character.creation.indicator.unselected").getString();
                    String attrText = indicator + TextSanitizer.stripLegacyFormatting(attr.getName());
                    g.drawString(font, attrText, x + 10, renderY, attrColor, false);
                }
                renderY += lineHeight;
            }
        }

        // Negative Attributes
        List<RaceAttribute> negAttrs = raceTemplate.getNegativeAttributes();
        if (!negAttrs.isEmpty()) {
            renderY += 5;
            if (isVisible(renderY, font.lineHeight, contentAreaTop, contentAreaBottom)) {
                g.drawString(font, Component.translatable("bellamod.character.creation.negative_attributes"),
                        x, renderY, 0xFF5555, false);
            }
            renderY += isEditMode ? 12 : font.lineHeight + 2;

            for (RaceAttribute attr : negAttrs) {
                int lineHeight = isEditMode ? 14 : font.lineHeight + 2;
                boolean isVisibleLine = isVisible(renderY, lineHeight, contentAreaTop, contentAreaBottom);
                boolean isHovered = isVisibleLine && mouseX >= x && mouseX < x + availableWidth
                        && mouseY >= renderY && mouseY < renderY + lineHeight;

                if (isHovered && hoveredSpecialization == null) {
                    hoveredAttribute = attr;
                    if (isVisible(renderY, isEditMode ? 12 : font.lineHeight, contentAreaTop, contentAreaBottom)) {
                        g.fill(x, renderY - 2, x + availableWidth, renderY + (isEditMode ? 12 : font.lineHeight),
                                0x33FFFFFF);
                    }
                }

                if (isVisible(renderY, isEditMode ? 14 : font.lineHeight, contentAreaTop, contentAreaBottom)) {
                    String indicator = Component.translatable("bellamod.character.creation.indicator.selected")
                            .getString();
                    String attrText = indicator + TextSanitizer.stripLegacyFormatting(attr.getName())
                            + " " + Component.translatable("bellamod.character.creation.mandatory_label").getString();
                    g.drawString(font, attrText, x + 10, renderY, 0xFF5555, false);
                }
                renderY += lineHeight;
            }
        }

        return renderY;
    }

    /**
     * Calculates the total height needed for race details.
     * Used for scroll calculations and space reservation.
     * 
     * @param raceTemplate The race template to calculate height for
     * @param isEditMode   Whether we're calculating for edit mode (affects spacing)
     * @return Total height in pixels
     */
    public int calculateRaceDetailsHeight(RaceTemplate raceTemplate, boolean isEditMode) {
        Font font = Minecraft.getInstance().font;
        int height = 0;

        // Spacing + Base Stats
        height += 2; // Spacing before base stats
        height += isEditMode ? 12 : font.lineHeight + 2; // "Base Stats" label
        height += isEditMode ? 20 : font.lineHeight + 8; // Stats line

        // Specializations
        if (!raceTemplate.getSpecializations().isEmpty()) {
            height += isEditMode ? 12 : font.lineHeight + 2; // Label
            height += raceTemplate.getSpecializations().size() * (isEditMode ? 14 : font.lineHeight + 2);
        }

        // Positive Attributes
        if (!raceTemplate.getPositiveAttributes().isEmpty()) {
            height += 5; // Spacing
            height += isEditMode ? 12 : font.lineHeight + 2; // Label
            height += raceTemplate.getPositiveAttributes().size() * (isEditMode ? 14 : font.lineHeight + 2);
        }

        // Negative Attributes
        if (!raceTemplate.getNegativeAttributes().isEmpty()) {
            height += 5; // Spacing
            height += isEditMode ? 12 : font.lineHeight + 2; // Label
            height += raceTemplate.getNegativeAttributes().size() * (isEditMode ? 14 : font.lineHeight + 2);
        }

        return height;
    }

    /**
     * Check if a UI element at given Y position is visible within the content area.
     * Used for visibility culling to improve performance.
     * 
     * @param y                 Y position of the element
     * @param height            Height of the element
     * @param contentAreaTop    Top boundary of visible area
     * @param contentAreaBottom Bottom boundary of visible area
     * @return true if any part of the element is visible
     */
    private boolean isVisible(int y, int height, int contentAreaTop, int contentAreaBottom) {
        return y + height > contentAreaTop && y < contentAreaBottom;
    }

    /**
     * Get the currently hovered specialization (if any).
     * Used by parent class to show tooltips.
     * 
     * @return The hovered specialization, or null if none
     */
    public RaceSpecialization getHoveredSpecialization() {
        return hoveredSpecialization;
    }

    /**
     * Get the currently hovered attribute (if any).
     * Used by parent class to show tooltips.
     * 
     * @return The hovered attribute, or null if none
     */
    public RaceAttribute getHoveredAttribute() {
        return hoveredAttribute;
    }
}
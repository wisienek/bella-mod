package net.wisienek.bellamod.client.gui.components;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Simple multiline text box with wrapping and vertical scroll.
 * This is a lightweight replacement for EditBox when wrapped input is needed.
 */
public class MultilineEditBox extends AbstractWidget {
    private static final int PADDING = 4;

    private final Font font;
    private String value = "";
    private int maxLength = 256;
    private int cursorPos = 0;
    private int lineScroll = 0;
    private final List<String> lines = new ArrayList<>();
    private final List<Integer> lineStarts = new ArrayList<>();
    private int desiredCursorX = -1; // pixel offset within line to preserve column on up/down
    private Consumer<String> responder;

    public MultilineEditBox(Font font, int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
        this.font = font;
        setValue("");
    }

    // ----- public API -----
    public void setValue(String text) {
        if (text == null) {
            text = "";
        }
        if (text.length() > maxLength) {
            text = text.substring(0, maxLength);
        }
        this.value = text;
        if (cursorPos > value.length()) {
            cursorPos = value.length();
        }
        recomputeLines();
        ensureCursorVisible();
        if (responder != null) {
            responder.accept(value);
        }
    }

    public String getValue() {
        return value;
    }

    public void setMaxLength(int maxLength) {
        this.maxLength = maxLength;
        if (value.length() > maxLength) {
            setValue(value.substring(0, maxLength));
        }
    }

    public void setResponder(Consumer<String> responder) {
        this.responder = responder;
    }

    // ----- rendering -----
    @Override
    public void renderWidget(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Background and border similar to EditBox
        int borderColor = isFocused() ? 0xFFAAAAAA : 0xFF666666;
        int fillColor = isFocused() ? 0xFF000000 : 0xFF101010;

        g.fill(getX() - 1, getY() - 1, getX() + width + 1, getY() + height + 1, borderColor);
        g.fill(getX(), getY(), getX() + width, getY() + height, fillColor);

        int visibleLines = Math.max(1, (height - 2 * PADDING) / getLineHeight());
        int start = Math.min(lineScroll, Math.max(0, lines.size() - visibleLines));
        int end = Math.min(lines.size(), start + visibleLines);

        int textX = getX() + PADDING;
        int textY = getY() + PADDING;

        for (int i = start; i < end; i++) {
            String line = lines.get(i);
            g.drawString(font, line, textX, textY + (i - start) * getLineHeight(), 0xE0E0E0, false);
        }

        if (isFocused()) {
            drawCursor(g, textX, textY, start);
        }
    }

    private void drawCursor(GuiGraphics g, int textX, int textY, int startLine) {
        int cursorLine = getCursorLine();
        int lineForCursor = cursorLine - startLine;
        int visibleLines = Math.max(1, (height - 2 * PADDING) / getLineHeight());
        if (lineForCursor < 0 || lineForCursor >= visibleLines) {
            return;
        }

        int lineStartIndex = lineStarts.get(cursorLine);
        int nextLineStart = cursorLine + 1 < lineStarts.size() ? lineStarts.get(cursorLine + 1) : value.length();
        int column = Math.max(0, cursorPos - lineStartIndex);
        int cursorX = textX
                + font.width(value.substring(lineStartIndex, Math.min(lineStartIndex + column, nextLineStart)));
        int cursorY = textY + lineForCursor * getLineHeight();

        // Solid cursor
        g.fill(cursorX, cursorY - 1, cursorX + 1, cursorY + font.lineHeight + 1, 0xFFE0E0E0);
    }

    // ----- input handling -----
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean inside = mouseX >= getX() && mouseX <= getX() + width && mouseY >= getY() && mouseY <= getY() + height;
        setFocused(inside);
        if (!inside) {
            return false;
        }

        int textY = getY() + PADDING;
        int lineIndex = (int) ((mouseY - textY) / getLineHeight()) + lineScroll;
        lineIndex = Math.max(0, Math.min(lineIndex, lines.size() - 1));

        int lineStart = lineStarts.get(lineIndex);
        int lineEnd = (lineIndex + 1 < lineStarts.size()) ? lineStarts.get(lineIndex + 1) : value.length();
        int clickX = (int) mouseX - (getX() + PADDING);
        cursorPos = lineStart + findCharIndexForX(value.substring(lineStart, lineEnd), clickX);
        desiredCursorX = clickX;
        ensureCursorVisible();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        int visibleLines = Math.max(1, (height - 2 * PADDING) / getLineHeight());
        int maxScroll = Math.max(0, lines.size() - visibleLines);
        lineScroll = Math.max(0, Math.min(maxScroll, lineScroll - (int) Math.signum(delta)));
        return true;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (!isFocused() || !isActive()) {
            return false;
        }
        if (codePoint == '\r') {
            return false; // ignore carriage return
        }
        if (value.length() >= maxLength) {
            return false;
        }
        insertText(Character.toString(codePoint));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!isFocused() || !isActive()) {
            return false;
        }
        switch (keyCode) {
            case 259: // GLFW_KEY_BACKSPACE
                backspace();
                return true;
            case 261: // GLFW_KEY_DELETE
                delete();
                return true;
            case 262: // RIGHT
                moveCursor(1);
                return true;
            case 263: // LEFT
                moveCursor(-1);
                return true;
            case 265: // UP
                moveCursorVertical(-1);
                return true;
            case 264: // DOWN
                moveCursorVertical(1);
                return true;
            case 268: // HOME
                moveCursorToLineStart();
                return true;
            case 269: // END
                moveCursorToLineEnd();
                return true;
            case 257: // ENTER
            case 335: // KP_ENTER
                if (value.length() < maxLength) {
                    insertText("\n");
                }
                return true;
            default:
                return false;
        }
    }

    private void insertText(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        int allowed = Math.min(text.length(), maxLength - value.length());
        if (allowed <= 0) {
            return;
        }
        String insert = text.substring(0, allowed);
        value = value.substring(0, cursorPos) + insert + value.substring(cursorPos);
        cursorPos += insert.length();
        recomputeLines();
        ensureCursorVisible();
        if (responder != null) {
            responder.accept(value);
        }
    }

    private void backspace() {
        if (cursorPos <= 0) {
            return;
        }
        value = value.substring(0, cursorPos - 1) + value.substring(cursorPos);
        cursorPos--;
        recomputeLines();
        ensureCursorVisible();
        if (responder != null) {
            responder.accept(value);
        }
    }

    private void delete() {
        if (cursorPos >= value.length()) {
            return;
        }
        value = value.substring(0, cursorPos) + value.substring(cursorPos + 1);
        recomputeLines();
        ensureCursorVisible();
        if (responder != null) {
            responder.accept(value);
        }
    }

    private void moveCursor(int delta) {
        cursorPos = Math.max(0, Math.min(value.length(), cursorPos + delta));
        desiredCursorX = -1;
        ensureCursorVisible();
    }

    private void moveCursorVertical(int direction) {
        int cursorLine = getCursorLine();
        int targetLine = cursorLine + direction;
        if (targetLine < 0 || targetLine >= lines.size()) {
            return;
        }
        int lineStart = lineStarts.get(cursorLine);
        int columnX;
        if (desiredCursorX >= 0) {
            columnX = desiredCursorX;
        } else {
            columnX = font.width(value.substring(lineStart, cursorPos));
        }

        int targetLineStart = lineStarts.get(targetLine);
        int targetLineEnd = (targetLine + 1 < lineStarts.size()) ? lineStarts.get(targetLine + 1) : value.length();
        int column = findCharIndexForX(value.substring(targetLineStart, targetLineEnd), columnX);
        cursorPos = targetLineStart + column;
        desiredCursorX = columnX;
        ensureCursorVisible();
    }

    private void moveCursorToLineStart() {
        int cursorLine = getCursorLine();
        cursorPos = lineStarts.get(cursorLine);
        desiredCursorX = -1;
        ensureCursorVisible();
    }

    private void moveCursorToLineEnd() {
        int cursorLine = getCursorLine();
        int lineEnd = (cursorLine + 1 < lineStarts.size()) ? lineStarts.get(cursorLine + 1) : value.length();
        cursorPos = lineEnd;
        desiredCursorX = -1;
        ensureCursorVisible();
    }

    @Override
    protected void updateWidgetNarration(@Nonnull NarrationElementOutput narrationElementOutput) {
        // No-op narration
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseX >= getX() && mouseX <= getX() + width && mouseY >= getY() && mouseY <= getY() + height;
    }

    // ----- helpers -----
    private int getLineHeight() {
        return font.lineHeight + 2;
    }

    private void ensureCursorVisible() {
        int cursorLine = getCursorLine();
        int visibleLines = Math.max(1, (height - 2 * PADDING) / getLineHeight());
        int maxScroll = Math.max(0, lines.size() - visibleLines);
        if (cursorLine < lineScroll) {
            lineScroll = cursorLine;
        } else if (cursorLine >= lineScroll + visibleLines) {
            lineScroll = cursorLine - visibleLines + 1;
        }
        lineScroll = Math.max(0, Math.min(maxScroll, lineScroll));
    }

    private int getCursorLine() {
        if (lines.isEmpty()) {
            return 0;
        }
        for (int i = 0; i < lineStarts.size(); i++) {
            int start = lineStarts.get(i);
            int next = (i + 1 < lineStarts.size()) ? lineStarts.get(i + 1) : value.length();
            if (cursorPos >= start && cursorPos <= next) {
                return i;
            }
        }
        return lineStarts.size() - 1;
    }

    private void recomputeLines() {
        lines.clear();
        lineStarts.clear();

        int maxWidth = Math.max(1, width - 2 * PADDING);
        String text = value;
        int len = text.length();
        int index = 0;
        if (len == 0) {
            lines.add("");
            lineStarts.add(0);
            return;
        }

        while (index < len) {
            int lineStart = index;
            int lastSpace = -1;
            int currentWidth = 0;
            while (index < len) {
                char c = text.charAt(index);
                if (c == '\n') {
                    break;
                }
                int charW = font.width(Character.toString(c));
                if (currentWidth + charW > maxWidth) {
                    break;
                }
                currentWidth += charW;
                if (Character.isWhitespace(c)) {
                    lastSpace = index;
                }
                index++;
            }

            // If we stopped because of width overflow, prefer to break at last space
            int lineEnd = index;
            if (lineEnd < len && text.charAt(lineEnd) != '\n' && currentWidth > maxWidth) {
                if (lastSpace > lineStart) {
                    lineEnd = lastSpace + 1;
                    index = lineEnd;
                }
            }

            String line = text.substring(lineStart, lineEnd);
            lines.add(line);
            lineStarts.add(lineStart);

            if (index < len && text.charAt(index) == '\n') {
                index++; // consume newline
            }
        }
    }

    private int findCharIndexForX(String line, int targetX) {
        int acc = 0;
        for (int i = 0; i < line.length(); i++) {
            int w = font.width(line.substring(i, i + 1));
            if (acc + w / 2 >= targetX) {
                return i;
            }
            acc += w;
        }
        return line.length();
    }
}

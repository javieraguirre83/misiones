package misiones.cliente;

import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

/** Text that does not fit is cut with "…", so it shows there is more (the full text goes in a tooltip). */
public final class Texto {
    public static boolean cabe(Font font, Component t, int ancho) {
        return font.width(t) <= ancho;
    }

    public static FormattedCharSequence cortar(Font font, Component t, int ancho) {
        if (cabe(font, t, ancho)) return t.getVisualOrderText();
        FormattedText corte = font.substrByWidth(t, Math.max(0, ancho - font.width("…")));
        return Language.getInstance().getVisualOrder(FormattedText.composite(corte, Component.literal("…")));
    }

    private Texto() {}
}

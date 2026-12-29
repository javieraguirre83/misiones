package misiones.cliente;

import misiones.core.Cosas;
import misiones.core.Progreso;
import misiones.modelo.Mision;
import misiones.modelo.Objetivo;
import misiones.modelo.Tipo;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * For "equip" and "get" missions that ask for one item with enchantments: how many of those enchantments
 * the best matching item you carry (inventory, hands or worn) already has, and which ones are missing.
 * Only for showing progress: the mission is still completed by the usual rules (armor must be worn).
 */
public final class AvanceEncantos {

    /** tiene = requirements met, total = requirements, faltan = names of the missing ones. */
    public record Avance(int tiene, int total, List<Component> faltan) {}

    private static boolean aplica(Mision m, Objetivo o) {
        if (m.tipo != Tipo.EQUIPAR && m.tipo != Tipo.CONSEGUIR) return false;
        if (o.cantidad != 1 || o.cumplido()) return false;
        Cosas.Cosa c = Cosas.leer(o.objetivo);
        if (c.cualquiera()) return false;
        for (String k : c.detalles().keySet()) if (!k.equals("pocion") && !k.equals("potion")) return true;
        return false;
    }

    /** null if this objective does not ask for enchantments (or there is no player). */
    public static Avance de(Mision m, Objetivo o) {
        if (!aplica(m, o)) return null;
        var player = Minecraft.getInstance().player;
        if (player == null) return null;
        Cosas.Cosa c = Cosas.leer(o.objetivo);
        List<Map.Entry<String, String>> pide = new ArrayList<>();
        for (Map.Entry<String, String> d : c.detalles().entrySet()) {
            if (!d.getKey().equals("pocion") && !d.getKey().equals("potion")) pide.add(d);
        }
        Inventory inv = player.getInventory();
        int mejor = 0;
        List<Map.Entry<String, String>> faltanMejor = pide;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty() || !Cosas.objeto(c.id(), s)) continue;
            List<Map.Entry<String, String>> faltan = new ArrayList<>();
            for (Map.Entry<String, String> d : pide) {
                if (!Cosas.detalles(s, Map.of(d.getKey(), d.getValue()))) faltan.add(d);
            }
            int tiene = pide.size() - faltan.size();
            if (tiene > mejor || faltanMejor == pide && tiene == mejor) {
                mejor = tiene;
                faltanMejor = faltan;
            }
        }
        List<Component> nombres = new ArrayList<>();
        for (Map.Entry<String, String> d : faltanMejor) nombres.add(nombre(d.getKey(), d.getValue()));
        return new Avance(mejor, pide.size(), nombres);
    }

    private static Component nombre(String clave, String valor) {
        if (clave.equals("adorno") || clave.equals("trim")) return Component.translatable("misiones.adorno");
        Identifier e = Cosas.id(Cosas.normalizar(clave));
        return Component.translatableWithFallback("enchantment." + e.getNamespace() + "." + e.getPath(), Cosas.bonito(e.getPath()))
                .copy().append(" ").append(Component.translatableWithFallback("enchantment.level." + valor, valor));
    }

    /** The mission text for the screens, with "3/5 encantamientos (te faltan: ...)" where it applies. */
    public static MutableComponent descripcion(Mision m) {
        boolean alguno = false;
        for (Objetivo o : m.objetivos) if (aplica(m, o)) alguno = true;
        if (!alguno || m.completada) return Progreso.descripcion(m, false);
        MutableComponent texto = Component.translatable(m.tipo.clave()).append(": ");
        boolean primero = true;
        for (Objetivo o : m.objetivos) {
            if (!primero) texto.append(", ");
            primero = false;
            Avance a = de(m, o);
            MutableComponent parte;
            if (a == null) {
                String cuenta = o.progreso + "/" + (o.rango.isEmpty() ? String.valueOf(o.cantidad) : o.rango) + " ";
                parte = (m.tipo == Tipo.EQUIPAR && o.cantidad == 1 ? Component.literal(o.cumplido() ? "✔ " : "✘ ") : Component.literal(cuenta))
                        .append(Cosas.nombreObjeto(o.objetivo));
                parte.withStyle(o.cumplido() ? ChatFormatting.GREEN : ChatFormatting.WHITE);
            } else {
                parte = Component.literal("✘ ").append(Cosas.nombreObjeto(o.objetivo)).withStyle(ChatFormatting.WHITE);
                parte.append(Component.literal(" — ").withStyle(ChatFormatting.GRAY))
                        .append(Component.translatable("misiones.encantos.avance", a.tiene(), a.total()).withStyle(ChatFormatting.YELLOW));
                if (!a.faltan().isEmpty()) {
                    MutableComponent lista = Component.empty();
                    for (int i = 0; i < a.faltan().size(); i++) {
                        if (i > 0) lista.append(", ");
                        lista.append(a.faltan().get(i));
                    }
                    parte.append(Component.literal(" ")).append(Component.translatable("misiones.encantos.faltan", lista).withStyle(ChatFormatting.GRAY));
                }
            }
            texto.append(parte);
        }
        if (!m.texto.isEmpty()) texto.append(Component.literal(" — " + m.texto).withStyle(ChatFormatting.GRAY));
        return texto;
    }

    /** 0..1 of the mission, counting enchantments for the objectives that ask for them. */
    public static float avance(Mision m) {
        if (m.completada) return 1F;
        double hecho = 0, total = 0;
        for (Objetivo o : m.objetivos) {
            Avance a = de(m, o);
            if (a != null && a.total() > 0) {
                hecho += (double) a.tiene() / a.total();
                total += 1;
            } else {
                hecho += Math.min(o.progreso, o.cantidad);
                total += o.cantidad;
            }
        }
        return total == 0 ? 0F : (float) (hecho / total);
    }

    private AvanceEncantos() {}
}

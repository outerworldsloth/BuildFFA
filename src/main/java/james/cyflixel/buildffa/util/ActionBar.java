package james.cyflixel.buildffa.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Sends an action-bar message on Spigot 1.8.x, which has no public API for it,
 * by building a type-2 {@code PacketPlayOutChat} through reflection. Lookups are
 * cached; if the server is not a 1.8 craftbukkit the sender disables itself.
 */
public final class ActionBar {

    private static boolean ready;
    private static boolean failed;
    private static Method serialize;
    private static Constructor<?> packetConstructor;
    private static Method getHandle;
    private static java.lang.reflect.Field connectionField;
    private static Method sendPacket;

    private ActionBar() {
    }

    public static void send(Player player, String message) {
        if (failed) {
            return;
        }
        try {
            if (!ready) {
                init();
            }
            Object component = serialize.invoke(null, "{\"text\":\"" + escape(message) + "\"}");
            Object packet = packetConstructor.newInstance(component, (byte) 2);
            Object handle = getHandle.invoke(player);
            Object connection = connectionField.get(handle);
            sendPacket.invoke(connection, packet);
        } catch (Exception | LinkageError e) {
            failed = true;
            Bukkit.getLogger().warning("[BuildFFA] Action bar is not supported on this server version: " + e);
        }
    }

    private static void init() throws Exception {
        String version = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
        String nms = "net.minecraft.server." + version + ".";
        Class<?> craftPlayer = Class.forName("org.bukkit.craftbukkit." + version + ".entity.CraftPlayer");
        Class<?> component = Class.forName(nms + "IChatBaseComponent");
        Class<?> serializer = Class.forName(nms + "IChatBaseComponent$ChatSerializer");
        Class<?> packetClass = Class.forName(nms + "PacketPlayOutChat");
        Class<?> packetInterface = Class.forName(nms + "Packet");
        serialize = serializer.getMethod("a", String.class);
        packetConstructor = packetClass.getConstructor(component, byte.class);
        getHandle = craftPlayer.getMethod("getHandle");
        Class<?> entityPlayer = Class.forName(nms + "EntityPlayer");
        connectionField = entityPlayer.getField("playerConnection");
        sendPacket = Class.forName(nms + "PlayerConnection").getMethod("sendPacket", packetInterface);
        ready = true;
    }

    private static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length() + 8);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' || c == '"') {
                out.append('\\');
            }
            out.append(c);
        }
        return out.toString();
    }
}

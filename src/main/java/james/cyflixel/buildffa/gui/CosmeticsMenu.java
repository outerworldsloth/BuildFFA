package james.cyflixel.buildffa.gui;

import james.cyflixel.buildffa.BuildFFAPlugin;
import james.cyflixel.buildffa.cosmetic.Cosmetic;
import james.cyflixel.buildffa.cosmetic.CosmeticType;
import james.cyflixel.buildffa.data.PlayerProfile;
import james.cyflixel.buildffa.shop.PurchaseResult;
import james.cyflixel.buildffa.util.ItemBuilder;
import james.cyflixel.buildffa.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Kill effects fill the top rows and trails the next; click to buy, equip or unequip. */
public final class CosmeticsMenu extends Gui {

    private static final int ROW_SIZE = 9;
    private static final int SLOT_UNEQUIP_KILL = 46;
    private static final int SLOT_UNEQUIP_TRAIL = 52;

    public CosmeticsMenu(BuildFFAPlugin plugin, Player viewer) {
        super(plugin, viewer, plugin.messages().get("gui.cosmetics.title"), 6);
    }

    @Override
    protected void render() {
        PlayerProfile profile = plugin.profiles().require(viewer);
        place(CosmeticType.KILL_EFFECT, 0, profile);
        place(CosmeticType.TRAIL, 2 * ROW_SIZE, profile);

        set(SLOT_UNEQUIP_KILL, new ItemBuilder(Material.BARRIER)
                .name(msg("gui.cosmetics.unequip", "type", CosmeticType.KILL_EFFECT.title())).build(),
                unequip(CosmeticType.KILL_EFFECT));
        set(SLOT_UNEQUIP_TRAIL, new ItemBuilder(Material.BARRIER)
                .name(msg("gui.cosmetics.unequip", "type", CosmeticType.TRAIL.title())).build(),
                unequip(CosmeticType.TRAIL));
        fillEmpty(15);
    }

    private void place(CosmeticType type, int firstSlot, PlayerProfile profile) {
        int slot = firstSlot;
        for (final Cosmetic cosmetic : plugin.cosmetics().ofType(type)) {
            if (slot >= firstSlot + 2 * ROW_SIZE) {
                break;
            }
            set(slot++, describe(cosmetic, profile), new Consumer<InventoryClickEvent>() {
                @Override
                public void accept(InventoryClickEvent event) {
                    interact(cosmetic);
                }
            });
        }
    }

    private ItemStack describe(Cosmetic cosmetic, PlayerProfile profile) {
        boolean unlocked = plugin.cosmetics().isUnlocked(viewer, profile, cosmetic);
        boolean equipped = cosmetic.id().equals(profile.equipped(cosmetic.type()));

        List<String> lore = new ArrayList<>();
        lore.add(msg("gui.cosmetics.type", "type", cosmetic.type().title()));
        lore.add("");
        if (equipped) {
            lore.add(msg("gui.cosmetics.state-equipped"));
        } else if (unlocked) {
            lore.add(msg("gui.cosmetics.state-unlocked"));
        } else if (cosmetic.price() > 0) {
            lore.add(msg("gui.cosmetics.state-buy", "price", Text.number(cosmetic.price())));
        } else {
            lore.add(msg("gui.cosmetics.state-locked"));
        }

        ItemBuilder builder = new ItemBuilder(cosmetic.icon()).name(cosmetic.display()).lore(lore);
        if (equipped) {
            builder.glow();
        }
        return builder.build();
    }

    private void interact(Cosmetic cosmetic) {
        PlayerProfile profile = plugin.profiles().require(viewer);
        if (!plugin.cosmetics().isUnlocked(viewer, profile, cosmetic)) {
            PurchaseResult result = plugin.cosmetics().buy(viewer, profile, cosmetic);
            if (result == PurchaseResult.SUCCESS) {
                plugin.messages().send(viewer, "cosmetic.bought", "cosmetic", cosmetic.display(),
                        "price", Text.number(cosmetic.price()));
                success();
            } else if (result == PurchaseResult.NOT_ENOUGH_COINS) {
                plugin.messages().send(viewer, "shop.not-enough-coins", "price", Text.number(cosmetic.price()),
                        "coins", Text.number(profile.coins()));
                failure();
            } else {
                plugin.messages().send(viewer, "cosmetic.locked", "cosmetic", cosmetic.display());
                failure();
            }
            refresh();
            return;
        }

        if (cosmetic.id().equals(profile.equipped(cosmetic.type()))) {
            profile.unequip(cosmetic.type());
            plugin.messages().send(viewer, "cosmetic.unequipped", "cosmetic", cosmetic.display());
        } else {
            profile.equip(cosmetic.type(), cosmetic.id());
            plugin.messages().send(viewer, "cosmetic.equipped", "cosmetic", cosmetic.display());
        }
        success();
        refresh();
    }

    private Consumer<InventoryClickEvent> unequip(final CosmeticType type) {
        return new Consumer<InventoryClickEvent>() {
            @Override
            public void accept(InventoryClickEvent event) {
                plugin.profiles().require(viewer).unequip(type);
                plugin.messages().send(viewer, "cosmetic.cleared", "type", type.title());
                refresh();
            }
        };
    }
}

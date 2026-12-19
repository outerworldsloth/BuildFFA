package james.cyflixel.buildffa.placeholder;

import james.cyflixel.buildffa.BuildFFAPlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/** Exposes {@link PlaceholderService} to PlaceholderAPI as {@code %buildffa_<key>%}. */
public final class BuildFFAExpansion extends PlaceholderExpansion {

    private final BuildFFAPlugin plugin;
    private final PlaceholderService service;

    public BuildFFAExpansion(BuildFFAPlugin plugin, PlaceholderService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @Override
    public String getIdentifier() {
        return "buildffa";
    }

    @Override
    public String getAuthor() {
        return String.join(", ", plugin.getDescription().getAuthors());
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public boolean canRegister() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        return service.resolve(player, params);
    }
}

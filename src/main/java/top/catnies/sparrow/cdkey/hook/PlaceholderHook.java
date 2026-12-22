package top.catnies.sparrow.cdkey.hook;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ApiStatus.Internal
public final class PlaceholderHook {
    private static final Pattern PLACEHOLDER = Pattern.compile("%[^%\\s][^%]*%");

    private PlaceholderHook() {
    }

    public static boolean available() {
        return Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");
    }

    // 有变量没能解析时返回 null, 只能在 available() 为 true 时调用
    @Nullable
    public static String resolve(@NotNull Player player, @NotNull String text) {
        String resolved = PlaceholderAPI.setPlaceholders(player, text);
        // PAPI 会把缺少扩展或没有值的变量原样留在结果里
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            if (resolved.contains(matcher.group())) return null;
        }
        return resolved;
    }
}
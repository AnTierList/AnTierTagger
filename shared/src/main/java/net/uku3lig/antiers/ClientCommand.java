package net.uku3lig.antiers;

import java.util.Locale;
import java.util.Set;

public record ClientCommand(String action, String argument) {
    public static final String HELP = "Antiers  使用 antiers 或 at\n玩家名或 UUID  查询段位\nmode list  模式列表    mode Sword  切换模式\ntoggle  总开关    tab  玩家列表    name  头顶段位\nretired  退役    icons  图标    highest  最高段位\nreload  重载配置    refresh  刷新段位    settings  打开设置";
    private static final Set<String> ACTIONS = Set.of("help", "settings", "mode", "toggle", "tab", "name", "retired", "icons", "highest", "reload", "refresh", "player");

    public static ClientCommand parse(String input) {
        String[] parts = input.strip().split("\\s+", 3);
        if (!parts[0].equalsIgnoreCase("/antiers") && !parts[0].equalsIgnoreCase("/at")) return null;
        if (parts.length == 1) return new ClientCommand("settings", "");
        String action = parts[1].toLowerCase(Locale.ROOT);
        if (!ACTIONS.contains(action)) return new ClientCommand("player", input.strip().split("\\s+", 2)[1]);
        if (parts.length == 3 && !action.equals("player") && !action.equals("mode")) return new ClientCommand("help", "");
        return new ClientCommand(action, parts.length == 3 ? parts[2] : "");
    }
}

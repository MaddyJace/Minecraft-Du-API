package com.mc.du.api;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@SuppressWarnings({"ALL"})
public class Language {

    public final Map<String, Map<String, String>> languages = new ConcurrentHashMap<>();

    private final Plugin plugin;
    private final String defaultLanguage;
    private final String langConfigFolderName;
    private String[] languageResourceFiles;

    /**
     * 语言模块构造器 <p>
     * 用法: 这个构造器不会从插件内部的resources释放语言配置文件，
     * 在new对象之前请确保语言配置文件已释放在插件目录下的某个文件夹中，并将这个文件夹名写到languageConfigFolderName形参中。
     *
     * @param plugin                   插件主类
     * @param defaultLanguage          默认语言(例如: zh_CN)，当找不到翻译语言时强制使用默认语言，如果都没有会抛出异常
     * @param languageConfigFolderName 存放语言的文件夹名称
     */
    public Language(Plugin plugin, String defaultLanguage, String languageConfigFolderName) {
        this.plugin = plugin;
        this.defaultLanguage = defaultLanguage;
        this.langConfigFolderName = languageConfigFolderName;
        onEnable();
    }

    /**
     * 语言模块构造器 <p>
     * 用法: 这个构造器在初始化阶段时会从插件内部的resources释放语言配置文件，
     * 需要在插件项目中的resources文件夹创建于languageConfigFolderName相同名称的文件夹，
     * 并在这个文件夹下创建有效的{@code 语言_国家.YAML}文件，最后在languageResourceFiles数组中写上真正要释放的配置文件名称，
     * 注意：这里只需要写上完整的配置文件名 如{@code 语言_国家.YAML} 不需要写相对路径，因为在languageConfigFolderName形参中已经写过了，
     * 构造器会自动处，除非你的语言文件存放在languageConfigFolderName文件夹中的子文件夹。
     *
     * @param plugin                   插件主类
     * @param defaultLanguage          默认语言(例如: zh_CN)，当找不到翻译语言时强制使用默认语言，如果都没有会抛出异常
     * @param languageConfigFolderName 存放语言的文件夹名称
     * @param languageResourceFiles    要从resources释放的语言文件
     */
    public Language(Plugin plugin, String defaultLanguage, String languageConfigFolderName, String[] languageResourceFiles) {
        this.plugin = plugin;
        this.defaultLanguage = defaultLanguage;
        this.langConfigFolderName = languageConfigFolderName;
        this.languageResourceFiles = languageResourceFiles;
        onEnable();
    }

    private void onEnable() {
        languages.clear();
        File folder = getLanguageFolder();
        getLanguageFiles(folder, (noExtension, file) -> {
            parseYAMLData(file.getName(), noExtension, YamlConfiguration.loadConfiguration(file));
        });
    }

    private void onDisable() {
        languages.clear();
    }

    /** 重新释放语言文件的加载 */
    public void reload() {
        onEnable();
    }

    /** 翻译 */
    public String translate(String language, String key, String... args) {
        Map<String, String> langMap = languages.get(language);
        if (langMap == null) {
            langMap = languages.get(defaultLanguage.toLowerCase());
        }
        String result = langMap.get(key);
        if (result == null) {
            return null;
        }
        return replacePlaceholders(result, args);
    }

    /**
     * 格式化带数字占位符的字符串模板
     * <pre>
     * 示例: format("用户{0}购买了{1}件商品", "杰克", "5")
     *       返回: "用户杰克购买了5件商品"
     * </pre>
     */
    private static String replacePlaceholders(String template, String... args) {
        Pattern PLACEHOLDER = Pattern.compile("\\{(\\d+)}");
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String indexStr = matcher.group(1);
            String replacement = matcher.group();
            try {
                int index = Integer.parseInt(indexStr);
                if (index >= 0 && index < args.length) {
                    replacement = args[index];
                }
            } catch (NumberFormatException ignored) {}
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString().replace("&", "§");
    }

    // ==================== 解析配置 ====================

    public void parseYAMLData(String haveFileExtension, String noFileExtension, ConfigurationSection YAML) {
        if (YAML == null || YAML.getKeys(false).isEmpty()) {
            plugin.getLogger().warning(
                    "Unable to parse the '" + haveFileExtension + "' language file, please check the configuration!");
            return;
        }
        Map<String, String> map = new ConcurrentHashMap<>();
        for (String key : YAML.getKeys(false)) {
            map.put(key, YAML.getString(key));
        }
        languages.put(noFileExtension, map);
    }

    // ==================== 文件操作 ====================

    /** 检查 {@code ./plugins/language} 目录中是否有language文件夹没有就创建并初始化！ */
    @SuppressWarnings({"ResultOfMethodCallIgnored"})
    public File getLanguageFolder() {
        File pluginFolder = plugin.getDataFolder();
        if (!pluginFolder.isDirectory()) {
            throw new IllegalStateException();
        }
        File taskFolder = new File(pluginFolder, langConfigFolderName);
        if (!taskFolder.exists()) {
            taskFolder.mkdirs();
            for (String path : languageResourceFiles) {
                plugin.saveResource(langConfigFolderName + "/" + path, false);
            }
        }
        return taskFolder;
    }

    /** 读取全部有效的{@code 语言_国家.YAML}文件，并单独执行逻辑。 */
    private void getLanguageFiles(File folder, BiConsumer<String, File> runnable) {
        File[] files = folder.listFiles();
        if (files == null) return;
        Set<String> nameSet = new HashSet<>();
        for (File file : files) {
            if (!file.isFile()) continue;
            if (!isYamlFile(file.getName())) continue;
            String noFileExtension = removeSuffix(file.getName());
            if (noFileExtension == null) continue;
            // 分割语言和国家
            String[] parts = noFileExtension.split("_");
            if (parts.length != 2) {
                plugin.getLogger().warning(
                        "Invalid country/region language file, please correct or delete '" + file.getName() + "'.");
                continue;
            }
            if(!isAvailableLocale(parts)) {
                plugin.getLogger().warning(
                        "Invalid country/region language file, please correct or delete '" + file.getName() + "'.");
                continue;
            }
            // 判断文件重名但不同大小写
            if (nameSet.contains(noFileExtension.toLowerCase())) {
                plugin.getLogger().warning(
                        "There are multiple files with the same language and region, '" + file.getName() + "' will not be loaded.");
                continue;
            }
            nameSet.add(noFileExtension.toLowerCase());
            runnable.accept(noFileExtension.toLowerCase(), file);
        }
    }

    /** 检查地区与国家是否有效 */
    private boolean isAvailableLocale(String[] str) {
        Locale locale = new Locale(str[0].toLowerCase(), str[1].toLowerCase());
        return Arrays.asList(Locale.getAvailableLocales()).contains(locale);
    }

    /** 忽略大小写判断文件名后缀是否为 .YAML */
    public static boolean isYamlFile(String name) {
        if (name == null) return false;
        if (name.toLowerCase(Locale.ROOT).endsWith(".yml")) {
            return true;
        } else return name.toLowerCase(Locale.ROOT).endsWith(".yaml");
    }

    /** 删除文件后缀保留文件名 */
    public static String removeSuffix(String name) {
        if (name.toLowerCase(Locale.ROOT).endsWith(".yml")) {
            return name.substring(0, name.length() - 4);
        } else if (name.toLowerCase(Locale.ROOT).endsWith(".yaml")) {
            return name.substring(0, name.length() - 5);
        } return null;
    }

    // ==================== 获取国家和语言 ====================

    /** 系统语言和国家 */
    public static String getServerLanguage() {
        Locale locale = Locale.getDefault();
        String result = locale.getLanguage() + "_" + locale.getCountry();
        return result.toLowerCase();
    }

    /** 玩家语言和国家 */
    public static String getPlayerLanguage(Player player) {
        return player.getLocale().toLowerCase();   // 例如 "zh_cn"
    }

}

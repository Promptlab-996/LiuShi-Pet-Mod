package liu;

/**
 * Application identity, links and credits.
 * Every value can be overridden in mod.properties (see MODDING.md).
 * When adapting this project, keep the original author/character credits:
 * the original usage terms require attribution to Sovane and 柳老丝.
 */
final class Brand {
   static final String DEFAULT_TITLE = "攒劲阴阳柳师·桌宠版";
   static final String DEFAULT_VERSION = "1.6.6";
   static final String DEFAULT_SITE = "https://liushi.amoe.cc";

   static final String DEFAULT_ABOUT =
      "★ 官方更新入口：官网查看更新 liushi.amoe.cc\n\n"
      + "永久免费，仅供个人非商业娱乐。转发或制作教程须注明作者（抖音 @Sovane），禁止盈利或收费转卖。\n"
      + "软件作者：Sovane（抖音 42859116501） · 形象来源：柳老丝（抖音 Lxf961112），权利归各自权利人。\n"
      + "操作玩法：点头部听语录 · 点肚子喂油饼 · 三连击大笑 · 右键菜单";

   static final String DEFAULT_AUTHOR_URL =
      "https://www.douyin.com/user/MS4wLjABAAAAJXb87bVdP1huFye0tasnMP2RoO_EuGyDTz_Mw2q-gDu9jNR4jGvPR8PXbExtKAzA";
   static final String DEFAULT_CHARACTER_URL =
      "https://www.douyin.com/user/MS4wLjABAAAA1LYn9_WYaKFrA2pSpHfnpXP0GCHPlBPaJBZ1kEB7YyY";
   static final String DEFAULT_FEEDBACK_URL = "https://www.wenjuan.com/s/UZBZJvOMxQZ/";

   static final String DEFAULT_SKIN_NAMES = "简洁 · 原版,简洁 · 石头眼镜,炕上 · 原版,炕上 · 石头眼镜";
   static final String DEFAULT_MENU_GROUPS =
      "1-9:动作;11-15:完整语录;16-21:吃油饼与说唱;22-27:分段语录;28-43:短句一;44-59:短句二;60-61:@style";

   private Brand() {
   }

   static String title() { return Mod.str("app.title", DEFAULT_TITLE); }
   static String version() { return Mod.str("app.version", DEFAULT_VERSION); }
   static String site() { return Mod.str("app.site", DEFAULT_SITE); }
   static String prefsNode() { return Mod.str("app.prefsNode", "com/sovane/liushi"); }
   static String about() { return Mod.str("app.about", DEFAULT_ABOUT); }
   static String authorName() { return Mod.str("app.authorName", "作者 @Sovane"); }
   static String characterName() { return Mod.str("app.characterName", "柳师 @柳老丝"); }
   static String authorUrl() { return Mod.str("link.author", DEFAULT_AUTHOR_URL); }
   static String characterUrl() { return Mod.str("link.character", DEFAULT_CHARACTER_URL); }
   static String feedbackUrl() { return Mod.str("link.feedback", DEFAULT_FEEDBACK_URL); }
   static String skinNames() { return Mod.str("skins.names", DEFAULT_SKIN_NAMES); }
   static String menuGroups() { return Mod.str("menu.groups", DEFAULT_MENU_GROUPS); }
}

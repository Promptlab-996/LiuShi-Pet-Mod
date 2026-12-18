package liu;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** macOS LaunchAgent based login autostart. No-op on other platforms. */
final class AutoStart {
   private AutoStart() {
   }

   static boolean supported() {
      return System.getProperty("os.name", "").toLowerCase().contains("mac");
   }

   static Path plistPath(String label) {
      return Path.of(System.getProperty("user.home"), "Library", "LaunchAgents", label + ".plist");
   }

   static boolean isEnabled(String label) {
      return supported() && Files.exists(plistPath(label));
   }

   static boolean setEnabled(boolean enabled, List<String> command, String label) {
      if (!supported()) return false;
      Path path = plistPath(label);
      try {
         if (!enabled) {
            return !Files.exists(path) || Files.deleteIfExists(path);
         }
         Files.createDirectories(path.getParent());
         StringBuilder xml = new StringBuilder();
         xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
         xml.append("<!DOCTYPE plist PUBLIC \"-//Apple//DTD PLIST 1.0//EN\" \"http://www.apple.com/DTDs/PropertyList-1.0.dtd\">\n");
         xml.append("<plist version=\"1.0\"><dict>\n");
         xml.append("  <key>Label</key><string>").append(escape(label)).append("</string>\n");
         xml.append("  <key>ProgramArguments</key><array>\n");
         for (String c : command) {
            xml.append("    <string>").append(escape(c)).append("</string>\n");
         }
         xml.append("  </array>\n");
         xml.append("  <key>RunAtLoad</key><true/>\n");
         xml.append("  <key>KeepAlive</key><false/>\n");
         xml.append("</dict></plist>\n");
         Files.writeString(path, xml.toString(), StandardCharsets.UTF_8);
         return true;
      } catch (Exception e) {
         return false;
      }
   }

   private static String escape(String s) {
      return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
   }
}

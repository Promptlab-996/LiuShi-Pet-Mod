package liu;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Optional mod.properties overrides. The file lives next to assets/index
 * (plaintext assets dir during development, or encrypted in the jar for release).
 * If absent, all defaults reproduce the original v1.6.6 behaviour.
 */
final class Mod {
   static final Properties P = new Properties();

   private Mod() {
   }

   static void load(byte[] data) {
      if (data == null) return;
      try {
         P.load(new StringReader(new String(data, StandardCharsets.UTF_8)));
      } catch (IOException ignored) {
      }
   }

   static String str(String key, String def) {
      String v = P.getProperty(key);
      return v == null || v.isEmpty() ? def : v;
   }

   static int num(String key, int def) {
      try {
         return Integer.parseInt(str(key, Integer.toString(def)).trim());
      } catch (Exception e) {
         return def;
      }
   }

   static double dbl(String key, double def) {
      try {
         return Double.parseDouble(str(key, Double.toString(def)).trim());
      } catch (Exception e) {
         return def;
      }
   }

   /** Parses "1,2,3" or "28-59" or "1-9,12,20-25" into an int array. */
   static int[] ints(String key, int[] def) {
      String s = str(key, "");
      if (s.isEmpty()) return def;
      List<Integer> out = new ArrayList<>();
      for (String part : s.split(",")) {
         part = part.trim();
         if (part.isEmpty()) continue;
         int dash = part.indexOf('-');
         try {
            if (dash > 0) {
               int a = Integer.parseInt(part.substring(0, dash).trim());
               int b = Integer.parseInt(part.substring(dash + 1).trim());
               for (int i = a; i <= b; i++) out.add(i);
            } else {
               out.add(Integer.parseInt(part));
            }
         } catch (NumberFormatException ignored) {
         }
      }
      if (out.isEmpty()) return def;
      int[] arr = new int[out.size()];
      for (int i = 0; i < arr.length; i++) arr[i] = out.get(i);
      return arr;
   }
}

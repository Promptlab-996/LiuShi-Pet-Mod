package liu;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Animation/action state machine. Pet supplies the platform layer
 * (asset storage, audio playback, window lifecycle).
 */
abstract class Core {
   static final String notice =
      "永久免费，仅供个人非商业娱乐。转发或制作教程须注明作者（抖音 @Sovane），禁止盈利或收费转卖。\n"
      + "软件作者：Sovane（抖音 42859116501） · 形象来源：柳老丝（抖音 Lxf961112），权利归各自权利人。";

   /** Raw asset payload; plaintext files (dev dir / mod pack) are not encrypted. */
   static final class Raw {
      final byte[] data;
      final boolean encrypted;

      Raw(byte[] data, boolean encrypted) {
         this.data = data;
         this.encrypted = encrypted;
      }
   }

   String[][] rows;
   int id;
   int slot;
   int food;
   long start;
   boolean silent;
   boolean exit;
   String caption = "";
   int style;

   abstract Raw read(String name) throws Exception;

   abstract void play(byte[] wav);

   abstract void close();

   /** Reads and decrypts an asset; plaintext assets are returned as-is. */
   byte[] get(String name) {
      try {
         Raw raw = read(name);
         if (raw == null) throw new IOException("asset not found: " + name);
         if (!raw.encrypted) return raw.data;

         Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
         c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(Secret.KEY, "AES"), new GCMParameterSpec(128, raw.data, 0, 12));
         c.updateAAD(name.getBytes(StandardCharsets.UTF_8));
         return c.doFinal(raw.data, 12, raw.data.length - 12);
      } catch (Exception e) {
         throw new IllegalStateException("资源校验失败 " + name, e);
      }
   }

   void init() throws Exception {
      try {
         Mod.load(get("mod.properties"));
      } catch (IllegalStateException missing) {
         // mod.properties is optional
      }

      String[] lines = new String(get("index"), StandardCharsets.UTF_8).split("\n");
      this.rows = new String[lines.length][];
      for (int i = 0; i < lines.length; i++) {
         this.rows[i] = lines[i].split("\t");
      }

      int startId = Mod.num("start.id", 1);
      if (startId < 0 || startId >= this.rows.length) startId = 1;
      this.go(startId);
   }

   void go(int next) {
      if (!this.exit) {
         this.id = next;
         this.exit = next == 10;
         this.caption = "";
         this.play(!this.silent && this.rows[next][3].equals("1") ? this.get("v" + next) : null);
         this.start = System.nanoTime();
      }
   }

   void tap(int taps, boolean belly) {
      if (taps >= 3) {
         this.go(Mod.num("tap.triple.id", 9));
         return;
      }
      if (belly) {
         int[] seq = Mod.ints("tap.belly.sequence", new int[]{16, 17, 18});
         this.go(seq[this.food++ % seq.length]);
         return;
      }
      if (Math.random() < Mod.dbl("tap.kang.chance", 0.18)) {
         this.go(Mod.num("tap.kang.id", 8));
      } else {
         int[] pool = Mod.ints("tap.short.pool", range(28, 59));
         this.go(pool[(int)(Math.random() * pool.length)]);
      }
   }

   static int[] range(int from, int to) {
      int[] arr = new int[to - from + 1];
      for (int i = 0; i < arr.length; i++) arr[i] = from + i;
      return arr;
   }

   /**
    * Some animations only ship two variants (s0/s1) and are shared by both skin
    * families (简洁 0/1, 炕上 2/3), so their style index is masked to 0/1.
    */
   static String frameKey(int style, String name) {
      switch (name) {
         case "entry":
         case "tea":
         case "oil":
         case "combo":
         case "eat1":
         case "eat6":
         case "eat7":
         case "kang":
         case "exit":
            style &= 1;
         default:
            return "s" + style + name + "_";
      }
   }

   String tick() {
      long elapsed = (System.nanoTime() - this.start) / 1000000L;
      if (elapsed >= Integer.parseInt(this.rows[this.id][2])) {
         if (this.exit) {
            this.close();
            return null;
         }
         if (this.id == 0) {
            int[] idle = Mod.ints("idle.sequence", new int[]{60, 3, 2, 4, 5, 6, 7});
            this.go(idle[this.slot++ % idle.length]);
         } else {
            this.go(0);
         }
         elapsed = 0L;
      }

      String[] row = this.rows[this.id];
      for (int i = 5; i < row.length; i++) {
         int colon = row[i].indexOf(58);
         if (elapsed < Integer.parseInt(row[i].substring(0, colon))) {
            break;
         }
         this.caption = row[i].substring(colon + 1);
      }

      return frameKey(this.style, row[0]) + elapsed / 100L % Integer.parseInt(row[1]);
   }
}

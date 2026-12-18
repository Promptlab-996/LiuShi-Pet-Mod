package liu;

/**
 * Built-in AES-256-GCM key used by the original liu.jar asset container.
 * Assets in the jar are stored as: 12-byte nonce || ciphertext+tag,
 * with the asset name (e.g. "s0rest_0") as GCM additional authenticated data.
 */
final class Secret {
   static final byte[] KEY = new byte[]{
      -4, 24, 58, -128, -101, 83, -113, -81, 61, 19, 94, 62, -50, -8, 104, -11,
      -94, 23, 96, 38, -41, 108, 19, 72, 26, -44, 90, 19, 66, -115, 119, 58
   };

   private Secret() {
   }
}

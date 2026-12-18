package liu;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tiny dependency-free JSON reader/writer for talking to the local Go backend. */
final class Json {
   private final String s;
   private int i;

   private Json(String s) {
      this.s = s;
   }

   static Object parse(String text) {
      if (text == null) return null;
      Json p = new Json(text);
      p.ws();
      Object v = p.value();
      return v;
   }

   @SuppressWarnings("unchecked")
   static Map<String, Object> obj(Object o) {
      return o instanceof Map ? (Map<String, Object>) o : null;
   }

   @SuppressWarnings("unchecked")
   static List<Object> arr(Object o) {
      return o instanceof List ? (List<Object>) o : null;
   }

   static String str(Object o, String key) {
      Map<String, Object> m = obj(o);
      Object v = m == null ? null : m.get(key);
      return v == null ? null : String.valueOf(v);
   }

   static long num(Object o, String key, long def) {
      Map<String, Object> m = obj(o);
      Object v = m == null ? null : m.get(key);
      if (v instanceof Number) return ((Number) v).longValue();
      try {
         return v == null ? def : Long.parseLong(String.valueOf(v));
      } catch (Exception e) {
         return def;
      }
   }

   static String quote(String s) {
      if (s == null) return "null";
      StringBuilder b = new StringBuilder("\"");
      for (int k = 0; k < s.length(); k++) {
         char c = s.charAt(k);
         switch (c) {
            case '"': b.append("\\\""); break;
            case '\\': b.append("\\\\"); break;
            case '\n': b.append("\\n"); break;
            case '\r': b.append("\\r"); break;
            case '\t': b.append("\\t"); break;
            default:
               if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
               else b.append(c);
         }
      }
      return b.append('"').toString();
   }

   private void ws() {
      while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
   }

   private Object value() {
      ws();
      if (i >= s.length()) return null;
      char c = s.charAt(i);
      if (c == '{') return object();
      if (c == '[') return array();
      if (c == '"') return string();
      if (c == 't' && s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
      if (c == 'f' && s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
      if (c == 'n' && s.startsWith("null", i)) { i += 4; return null; }
      return number();
   }

   private Map<String, Object> object() {
      Map<String, Object> m = new LinkedHashMap<>();
      i++;
      ws();
      if (i < s.length() && s.charAt(i) == '}') { i++; return m; }
      while (i < s.length()) {
         ws();
         String k = string();
         ws();
         if (i < s.length() && s.charAt(i) == ':') i++;
         m.put(k, value());
         ws();
         if (i < s.length() && s.charAt(i) == ',') { i++; continue; }
         if (i < s.length() && s.charAt(i) == '}') i++;
         break;
      }
      return m;
   }

   private List<Object> array() {
      List<Object> list = new ArrayList<>();
      i++;
      ws();
      if (i < s.length() && s.charAt(i) == ']') { i++; return list; }
      while (i < s.length()) {
         list.add(value());
         ws();
         if (i < s.length() && s.charAt(i) == ',') { i++; continue; }
         if (i < s.length() && s.charAt(i) == ']') i++;
         break;
      }
      return list;
   }

   private String string() {
      if (i >= s.length() || s.charAt(i) != '"') return "";
      i++;
      StringBuilder b = new StringBuilder();
      while (i < s.length()) {
         char c = s.charAt(i++);
         if (c == '"') break;
         if (c != '\\') { b.append(c); continue; }
         if (i >= s.length()) break;
         char e = s.charAt(i++);
         switch (e) {
            case 'n': b.append('\n'); break;
            case 'r': b.append('\r'); break;
            case 't': b.append('\t'); break;
            case 'b': b.append('\b'); break;
            case 'f': b.append('\f'); break;
            case 'u':
               if (i + 4 <= s.length()) {
                  try {
                     b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                  } catch (NumberFormatException ignored) {
                  }
                  i += 4;
               }
               break;
            default: b.append(e);
         }
      }
      return b.toString();
   }

   private Object number() {
      int start = i;
      while (i < s.length()) {
         char c = s.charAt(i);
         if ((c >= '0' && c <= '9') || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') i++;
         else break;
      }
      String n = s.substring(start, i);
      if (n.isEmpty()) return null;
      try {
         if (n.contains(".") || n.contains("e") || n.contains("E")) return Double.parseDouble(n);
         return Long.parseLong(n);
      } catch (NumberFormatException e) {
         return null;
      }
   }
}

package liu;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Client for the local Go backend (backend/). All calls are blocking; invoke off the EDT. */
final class Backend {
   static final class Event {
      long id;
      String type;
      String text;

      Event(long id, String type, String text) {
         this.id = id;
         this.type = type;
         this.text = text;
      }
   }

   static final class PollResult {
      final List<Event> events;
      final long last;

      PollResult(List<Event> events, long last) {
         this.events = events;
         this.last = last;
      }
   }

   private final String base;
   private final HttpClient http;

   Backend() {
      String url = Mod.str("backend.url", "http://127.0.0.1:8765");
      this.base = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
      this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
   }

   private String request(String method, String path, String json, int timeoutSeconds) throws Exception {
      HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(this.base + path))
         .timeout(Duration.ofSeconds(timeoutSeconds));
      if (json != null) {
         b.header("Content-Type", "application/json");
         b.method(method, HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
      } else {
         b.method(method, HttpRequest.BodyPublishers.noBody());
      }
      HttpResponse<String> r = this.http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      if (r.statusCode() < 200 || r.statusCode() >= 300) {
         throw new IllegalStateException("HTTP " + r.statusCode() + ": " + r.body());
      }
      return r.body();
   }

   boolean health() {
      try {
         Object o = Json.parse(request("GET", "/health", null, 2));
         return Boolean.TRUE.equals(Json.obj(o).get("ok"));
      } catch (Exception e) {
         return false;
      }
   }

   String[] chat(String message, List<String[]> history) {
      try {
         StringBuilder body = new StringBuilder();
         body.append("{\"message\":").append(Json.quote(message)).append(",\"history\":[");
         for (int i = 0; i < history.size(); i++) {
            String[] h = history.get(i);
            if (i > 0) body.append(',');
            body.append("{\"role\":").append(Json.quote(h[0])).append(",\"content\":").append(Json.quote(h[1])).append('}');
         }
         body.append("]}");
         Object o = Json.parse(request("POST", "/api/chat", body.toString(), 45));
         String reply = Json.str(o, "reply");
         String source = Json.str(o, "source");
         return new String[]{reply == null ? "……" : reply, source == null ? "fallback" : source};
      } catch (Exception e) {
         return null;
      }
   }

   byte[] tts(String text) {
      try {
         HttpRequest req = HttpRequest.newBuilder(URI.create(this.base + "/api/tts"))
            .timeout(Duration.ofSeconds(20))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString("{\"text\":" + Json.quote(text) + "}", StandardCharsets.UTF_8))
            .build();
         HttpResponse<byte[]> r = this.http.send(req, HttpResponse.BodyHandlers.ofByteArray());
         if (r.statusCode() == 200 && r.body().length > 0) return r.body();
      } catch (Exception ignored) {
      }
      return null;
   }

   boolean addReminder(String time, String text, String repeat) {
      try {
         String body = "{\"time\":" + Json.quote(time) + ",\"text\":" + Json.quote(text)
            + ",\"repeat\":" + Json.quote(repeat) + "}";
         request("POST", "/api/reminders", body, 4);
         return true;
      } catch (Exception e) {
         return false;
      }
   }

   boolean addTimer(int minutes, String label) {
      try {
         String body = "{\"minutes\":" + minutes + ",\"label\":" + Json.quote(label) + "}";
         request("POST", "/api/timers", body, 4);
         return true;
      } catch (Exception e) {
         return false;
      }
   }

   PollResult poll(long since) {
      try {
         Object o = Json.parse(request("GET", "/api/events?since=" + since, null, 3));
         List<Object> raw = Json.arr(Json.obj(o).get("events"));
         List<Event> events = new ArrayList<>();
         if (raw != null) {
            for (Object item : raw) {
               events.add(new Event(Json.num(item, "id", 0), Json.str(item, "type"), Json.str(item, "text")));
            }
         }
         return new PollResult(events, Json.num(o, "last", since));
      } catch (Exception e) {
         return new PollResult(Collections.emptyList(), since);
      }
   }

   public static void main(String[] args) {
      Backend b = new Backend();
      System.out.println("health=" + b.health());
      if (args.length > 0 && args[0].equals("chat")) {
         String[] r = b.chat(String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)), Collections.emptyList());
         System.out.println(r == null ? "chat=FAILED" : "chat=" + r[0] + " (" + r[1] + ")");
      }
      if (args.length > 0 && args[0].equals("tts")) {
         byte[] wav = b.tts(String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
         System.out.println("tts=" + (wav == null ? "FAILED" : wav.length + " bytes"));
      }
   }
}

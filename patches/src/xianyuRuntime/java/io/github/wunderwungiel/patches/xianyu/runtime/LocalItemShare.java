package io.github.wunderwungiel.patches.xianyu.runtime;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.JsonReader;
import android.util.JsonToken;
import android.util.Log;
import java.io.IOException;
import java.io.StringReader;
import java.net.URLDecoder;
import java.util.LinkedHashMap;
import java.util.Map;

/** Handles only recognized item shares; unrelated routes retain the publisher's behavior. */
public final class LocalItemShare {
    private LocalItemShare() {}

    public static boolean open(Context context, String route, Bundle extras) {
        if (context == null || route == null || !route.startsWith("fleamarket://FunShare?")) return false;
        try {
            String info = extras == null ? null : extras.getString("shareInfo");
            if (empty(info) && extras != null) {
                Object custom = extras.get("__cstm_url_params__");
                Object value = custom instanceof Map ? ((Map<?, ?>) custom).get("shareInfo") : null;
                if (value instanceof String) info = (String) value;
            }
            if (empty(info)) info = Uri.parse(route).getQueryParameter("shareInfo");
            if (empty(info) || info.length() > 262144) return false;
            Map<String, Object> data;
            try {
                data = parse(info);
            } catch (IOException | IllegalStateException e) {
                data = parse(URLDecoder.decode(info, "UTF-8"));
            }
            String id = itemId(data);
            if (id == null) {
                // No payload values (tokens, user data, etc.) are logged.
                Log.i("XianyuLocalShare", "Unrecognized item share; fields=" + data.keySet());
                return false;
            }
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, "https://www.goofish.com/item?id=" + id);
            Intent chooser = Intent.createChooser(send, null);
            if (!(context instanceof Activity)) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(chooser);
            return true;
        } catch (Exception e) {
            Log.w("XianyuLocalShare", "Local sharing unavailable: " + e.getClass().getSimpleName());
            return false;
        }
    }

    private static boolean empty(String value) { return value == null || value.length() == 0; }

    private static Map<String, Object> parse(String value) throws IOException {
        try (JsonReader reader = new JsonReader(new StringReader(value))) {
            Map<String, Object> result = readObject(reader, 0);
            if (reader.peek() != JsonToken.END_DOCUMENT) throw new IOException("Trailing JSON");
            return result;
        }
    }

    private static Map<String, Object> readObject(JsonReader reader, int depth) throws IOException {
        if (depth > 8) throw new IOException("Nested share data");
        Map<String, Object> result = new LinkedHashMap<>();
        reader.beginObject();
        while (reader.hasNext()) {
            String key = reader.nextName();
            JsonToken type = reader.peek();
            if (type == JsonToken.BEGIN_OBJECT) result.put(key, readObject(reader, depth + 1));
            else if (type == JsonToken.STRING || type == JsonToken.NUMBER) result.put(key, reader.nextString());
            else reader.skipValue();
        }
        reader.endObject();
        return result;
    }

    private static String itemId(Map<?, ?> data) {
        String id = digits(data.get("itemId"));
        if (id != null) return id;
        if ("detail".equals(data.get("sceneType"))) {
            id = digits(data.get("sceneId"));
            if (id != null) return id;
        }
        for (String key : new String[] {"oriUrl", "url", "link", "shareUrl"}) {
            Object value = data.get(key);
            if (!(value instanceof String)) continue;
            Uri uri = Uri.parse((String) value);
            String host = uri.getHost();
            boolean item = "fleamarket".equals(uri.getScheme()) && "item".equals(host);
            boolean web = ("https".equals(uri.getScheme()) || "http".equals(uri.getScheme()))
                && ("www.goofish.com".equals(host) || "h5.m.goofish.com".equals(host))
                && ("/item".equals(uri.getPath()) || "/item/".equals(uri.getPath()));
            if (item || web) {
                id = digits(uri.getQueryParameter("id"));
                if (id != null) return id;
            }
        }
        // Only inspect share parameter containers, never arbitrary custom actions/images.
        for (String key : new String[] {"shareInfo", "shareParams", "params"}) {
            Object value = data.get(key);
            if (value instanceof Map) {
                id = itemId((Map<?, ?>) value);
                if (id != null) return id;
            }
        }
        return null;
    }

    private static String digits(Object value) {
        if (!(value instanceof String)) return null;
        String id = (String) value;
        if (id.length() == 0 || id.length() > 20 || id.charAt(0) == '0') return null;
        for (int i = 0; i < id.length(); i++) if (id.charAt(i) < '0' || id.charAt(i) > '9') return null;
        return id;
    }
}

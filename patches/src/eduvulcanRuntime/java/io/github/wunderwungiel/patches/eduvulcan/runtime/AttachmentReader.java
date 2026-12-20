package io.github.wunderwungiel.patches.eduvulcan.runtime;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.net.URI;

/** Maps the links returned in authorized message details for the app's existing external URL launcher. */
public final class AttachmentReader {
    private AttachmentReader() { }

    public static JsonArray links(JsonArray rows) {
        JsonArray answer = new JsonArray();
        for (JsonElement item : rows) {
            JsonObject row = item.getAsJsonObject();
            String name = MessageMapper.text(row, "nazwaPliku");
            String link = MessageMapper.text(row, "url");
            if (name.trim().isEmpty()) throw new IllegalStateException("Missing attachment name");
            // An attachment is an external web link in both clients. Never pass a local file, intent or embedded
            // credentials to the launcher. No portal cookies or verification headers accompany these links.
            URI uri = URI.create(link);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getRawUserInfo() != null ||
                (uri.getPort() != -1 && uri.getPort() != 443)) throw new IllegalStateException("Invalid attachment URL");
            JsonObject attachment = new JsonObject();
            attachment.addProperty("Name", name);
            attachment.addProperty("Link", link);
            answer.add(attachment);
        }
        return answer;
    }
}

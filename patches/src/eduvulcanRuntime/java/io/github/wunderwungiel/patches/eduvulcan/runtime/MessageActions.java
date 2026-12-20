package io.github.wunderwungiel.patches.eduvulcan.runtime;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.github.wunderwungiel.patches.eduvulcan.runtime.SessionException.Reason;
import java.util.List;

/**
 * Changes messages on the web. Each change first finds the message, writes only what differs and succeeds only once the
 * web shows the wanted state, because the app replaces its own row from a later sync.
 */
final class MessageActions {
    private MessageActions() { }

    static void markRead(WebSession session, String box, String key) throws Exception {
        setFlag(session, box, key, WebFolder.RECEIVED, "przeczytana", true, "api/WiadomoscSzczegoly");
    }

    static void setImportance(WebSession session, String box, String key, boolean wanted) throws Exception {
        setFlag(session, box, key, WebFolder.RECEIVED, "wazna", wanted, "api/WiadomoscWazna");
    }

    static void withdraw(WebSession session, String box, String key) throws Exception {
        setFlag(session, box, key, WebFolder.SENT, "wycofana", true, "api/WiadomoscWycofaj");
    }

    /** Status 2 moves to the trash, 3 removes from it. A batch must hold one status. */
    static void remove(WebSession session, String box, List<JsonObject> items, List<String> keys) throws Exception {
        int status = items.get(0).get("Status").getAsInt();
        if (status != 2 && status != 3) throw new UnsupportedOperationException();
        for (JsonObject item : items) if (item.get("Status").getAsInt() != status) throw new SessionException(Reason.UNAVAILABLE);
        boolean toTrash = status == 2;
        JsonArray body = new JsonArray();
        for (String key : keys) body.add(key);
        requireInTrash(session, box, keys, !toTrash);
        session.write("POST", toTrash ? "api/MoveTrash" : "api/Delete", body);
        requireInTrash(session, box, keys, toTrash);
    }

    /** The web only toggles importance, so the current value must decide whether to write. */
    private static void setFlag(WebSession session, String box, String key, WebFolder folder, String flag, boolean wanted,
        String path) throws Exception {
        if (flag(session, box, key, folder, flag) == wanted) return;
        JsonObject body = new JsonObject();
        body.addProperty("apiGlobalKey", key);
        session.write("PUT", path, body);
        if (flag(session, box, key, folder, flag) != wanted) throw new SessionException(Reason.UNAVAILABLE);
    }

    private static boolean flag(WebSession session, String box, String key, WebFolder folder, String flag) throws Exception {
        JsonObject row = folder.find(session, box, key);
        if (row == null) throw new SessionException(Reason.UNAVAILABLE);
        return MessageMapper.flag(row, flag);
    }

    private static void requireInTrash(WebSession session, String box, List<String> keys, boolean expected) throws Exception {
        for (String key : keys) {
            if ((WebFolder.DELETED.find(session, box, key) != null) != expected) throw new SessionException(Reason.UNAVAILABLE);
        }
    }
}

package io.github.wunderwungiel.patches.eduvulcan.runtime;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.wunderwungiel.patches.eduvulcan.runtime.SessionException.Reason;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.LongSupplier;

/**
 * Compares a whole web folder with the messages stored in the app and returns only the missing and changed ones. The app
 * keeps everything that an answer does not mention, so a short answer never removes a message. What is left out because
 * the time is over is still missing in the app at the next sync, which then returns it.
 */
public final class FolderSync {
    private static final int PARALLEL = 4;

    public interface Source {
        /** @param cursor the last seen row, which the web repeats, or 0 for the newest rows */
        JsonArray page(long cursor, int size) throws Exception;
        /** Builds the app's message. Called on several threads. */
        JsonObject message(JsonObject row) throws Exception;
    }

    /** What the app currently shows of one message. */
    public static final class Stored {
        final int folder;
        final boolean read;
        final boolean important;
        final boolean withdrawn;
        final int readers;
        final int receivers;
        final boolean senderKnown;

        public Stored(int folder, boolean read, boolean important, boolean withdrawn, int readers, int receivers, boolean senderKnown) {
            this.folder = folder;
            this.read = read;
            this.important = important;
            this.withdrawn = withdrawn;
            this.readers = readers;
            this.receivers = receivers;
            this.senderKnown = senderKnown;
        }

        boolean matches(JsonObject row, int wanted) {
            if (folder != wanted || read != MessageMapper.flag(row, "przeczytana") || important != MessageMapper.flag(row, "wazna") ||
                withdrawn != MessageMapper.flag(row, "wycofana")) return false;
            if (wanted == 1) return withdrawn || senderKnown;
            if (wanted != 2) return true;
            // Unread recipients, then read ones.
            JsonElement counts = row.get("nieprzeczytanePrzeczytanePrzez");
            return counts != null && counts.isJsonPrimitive() && counts.getAsString().equals((receivers - readers) + "/" + readers);
        }
    }

    public static final class Result {
        public final JsonArray messages = new JsonArray();
        /** False when the time was over before the end of the folder. */
        public boolean complete = true;
    }

    private FolderSync() { }

    /** Any failed page or message fails the whole sync. */
    public static Result run(Source source, int folder, Map<String, Stored> stored, LongSupplier clock, long deadline) throws Exception {
        Result result = new Result();
        ExecutorService pool = Executors.newFixedThreadPool(PARALLEL);
        try {
            long cursor = 0;
            while (true) {
                JsonArray page = source.page(cursor, WebFolder.PAGE);
                long last = cursor;
                List<Future<JsonObject>> pending = new ArrayList<>();
                for (JsonElement item : page) {
                    JsonObject row = item.getAsJsonObject();
                    long id = row.get("id").getAsLong();
                    if (id <= 0 || last != 0 && id > last) throw new SessionException(Reason.UNAVAILABLE);
                    if (id == last) continue;
                    last = id;
                    Stored known = stored.get(MessageMapper.text(row, "apiGlobalKey"));
                    if (known != null && known.matches(row, folder)) continue;
                    pending.add(pool.submit(() -> clock.getAsLong() < deadline ? source.message(row) : null));
                }
                for (Future<JsonObject> future : pending) {
                    JsonObject message = future.get();
                    if (message == null) result.complete = false;
                    else result.messages.add(message);
                }
                if (!result.complete || page.size() < WebFolder.PAGE) break;
                if (last == cursor) throw new SessionException(Reason.UNAVAILABLE);
                cursor = last;
                if (clock.getAsLong() >= deadline) {
                    result.complete = false;
                    break;
                }
            }
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof Exception) throw (Exception) ex.getCause();
            throw ex;
        } finally {
            pool.shutdownNow();
        }
        // Without any progress the app must not believe that it is up to date.
        if (!result.complete && result.messages.size() == 0) throw new SessionException(Reason.UNAVAILABLE);
        return result;
    }
}

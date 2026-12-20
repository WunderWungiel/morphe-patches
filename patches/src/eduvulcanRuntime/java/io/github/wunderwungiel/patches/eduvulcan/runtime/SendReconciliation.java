package io.github.wunderwungiel.patches.eduvulcan.runtime;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/** A durable receipt for an attempted submission. Only hashes, submission IDs and times are stored. */
public final class SendReconciliation {
    private static final long DUPLICATE_MS = TimeUnit.MINUTES.toMillis(2);

    public interface Store {
        String load(String key);
        void save(String key, String value);
    }

    static final class Attempt {
        final String key;
        final String globalKey;
        final long confirmedAt;

        Attempt(String key, String globalKey, long confirmedAt) {
            this.key = key;
            this.globalKey = globalKey;
            this.confirmedAt = confirmedAt;
        }
    }

    private final Store store;
    private final LongSupplier clock;

    public SendReconciliation(Store store, LongSupplier clock) {
        this.store = store;
        this.clock = clock;
    }

    /** The app generates new IDs on a retry. The mailbox, recipients, subject, body and reply target identify it. */
    String fingerprint(MailboxBinding binding, JsonObject payload) throws Exception {
        JsonObject identity = payload.deepCopy();
        identity.remove("globalKey");
        if (!identity.has("odpowiedziana")) identity.remove("watekGlobalKey");
        identity.addProperty("account", binding.account);
        identity.addProperty("tenant", binding.tenant);
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(identity.toString().getBytes(StandardCharsets.UTF_8));
        StringBuilder key = new StringBuilder();
        for (byte value : digest) key.append(String.format(Locale.ROOT, "%02x", value & 0xff));
        return key.toString();
    }

    Attempt previous(String key, String globalKey) {
        String exact = store.load("id." + globalKey);
        if (exact != null) {
            JsonObject receipt = JsonParser.parseString(exact).getAsJsonObject();
            if (!key.equals(MessageMapper.text(receipt, "fingerprint"))) throw new IllegalStateException("Submission identity changed");
            return new Attempt(key, globalKey, receipt.get("confirmedAt").getAsLong());
        }
        String value = store.load(key);
        if (value == null) return null;
        JsonObject row = JsonParser.parseString(value).getAsJsonObject();
        Attempt previous = new Attempt(key, MessageMapper.text(row, "globalKey"), row.get("confirmedAt").getAsLong());
        // Pending attempts never expire. Identical confirmed messages can be sent again after the duplicate-tap window.
        if (previous.confirmedAt == 0 || previous.globalKey.equals(globalKey) || clock.getAsLong() - previous.confirmedAt < DUPLICATE_MS) return previous;
        return null;
    }

    Attempt start(String key, String globalKey) {
        Attempt attempt = new Attempt(key, globalKey, 0);
        save(attempt);
        return attempt;
    }

    void confirmed(Attempt attempt) {
        if (attempt.confirmedAt != 0) return;
        save(new Attempt(attempt.key, attempt.globalKey, clock.getAsLong()));
    }

    private void save(Attempt attempt) {
        JsonObject row = new JsonObject();
        row.addProperty("globalKey", attempt.globalKey);
        row.addProperty("fingerprint", attempt.key);
        row.addProperty("confirmedAt", attempt.confirmedAt);
        store.save("id." + attempt.globalKey, row.toString());
        store.save(attempt.key, row.toString());
    }
}

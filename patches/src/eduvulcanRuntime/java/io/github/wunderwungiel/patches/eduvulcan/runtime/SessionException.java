package io.github.wunderwungiel.patches.eduvulcan.runtime;

/** Carries a fixed reason only, so that no account data can reach a log or the app. */
public final class SessionException extends Exception {
    public enum Reason {
        /** The saved login is missing, rejected or needs the owner. */
        LOGIN_NEEDED,
        /** The mailbox does not belong to exactly one active account, or the portal offers another one. */
        IDENTITY,
        /** The network or the portal failed. A later request may succeed. */
        UNAVAILABLE,
        /** The account was removed or changed while the request was running. */
        CLOSED
    }

    public final Reason reason;

    public SessionException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }
}

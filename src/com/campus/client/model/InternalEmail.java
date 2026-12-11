package com.campus.client.model;

/** Immutable representation of an email sent inside CampusConnect. */
public final class InternalEmail {
    private final long emailId;
    private final long senderId;
    private final String subject;
    private final String body;
    private final String sentAt;

    public InternalEmail(long emailId, long senderId, String subject,
                         String body, String sentAt) {
        if (emailId <= 0 || senderId <= 0 || subject == null || subject.isBlank()
                || body == null || body.isBlank() || sentAt == null || sentAt.isBlank()) {
            throw new IllegalArgumentException("The server returned an incomplete internal email.");
        }
        this.emailId = emailId;
        this.senderId = senderId;
        this.subject = subject;
        this.body = body;
        this.sentAt = sentAt;
    }

    public long getEmailId() { return emailId; }
    public long getSenderId() { return senderId; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
    public String getSentAt() { return sentAt; }
}

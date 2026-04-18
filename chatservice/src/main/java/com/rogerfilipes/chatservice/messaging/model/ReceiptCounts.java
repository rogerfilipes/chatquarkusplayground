package com.rogerfilipes.chatservice.messaging.model;

public final class ReceiptCounts {

    public static final ReceiptCounts EMPTY = new ReceiptCounts(0, 0, 0);

    private final long delivered;
    private final long read;
    private final long total;

    public ReceiptCounts(long delivered, long read, long total) {
        this.delivered = delivered;
        this.read = read;
        this.total = total;
    }

    public long getDelivered() {
        return delivered;
    }

    public long getRead() {
        return read;
    }

    public long getTotal() {
        return total;
    }
}

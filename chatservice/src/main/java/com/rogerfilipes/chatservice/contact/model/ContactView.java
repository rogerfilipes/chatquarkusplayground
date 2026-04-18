package com.rogerfilipes.chatservice.contact.model;

import com.rogerfilipes.chatservice.presence.persistence.VisibleStatus;

public final class ContactView {

    private final String contactId;
    private final String displayName;
    private final VisibleStatus visibleStatus;

    public ContactView(String contactId, String displayName, VisibleStatus visibleStatus) {
        this.contactId = contactId;
        this.displayName = displayName;
        this.visibleStatus = visibleStatus;
    }

    public String getContactId() {
        return contactId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public VisibleStatus getVisibleStatus() {
        return visibleStatus;
    }
}

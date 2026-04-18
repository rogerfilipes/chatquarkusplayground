package com.rogerfilipes.chatservice.contact.model;

public final class AddContactRequest {

    private final String contactId;

    public AddContactRequest(String contactId) {
        this.contactId = contactId;
    }

    public String getContactId() {
        return contactId;
    }
}

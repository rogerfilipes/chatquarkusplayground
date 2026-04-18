package com.rogerfilipes.chatservice.messaging.model;

import java.util.List;

import com.rogerfilipes.chatservice.event.MessageNew;

public sealed interface SendResult permits SendResult.Sent, SendResult.Refused {

    final class Sent implements SendResult {

        private final MessageNew message;
        private final List<String> recipients;

        public Sent(MessageNew message, List<String> recipients) {
            this.message = message;
            this.recipients = recipients;
        }

        public MessageNew getMessage() {
            return message;
        }

        public List<String> getRecipients() {
            return recipients;
        }
    }

    final class Refused implements SendResult {

        private final String reason;

        public Refused(String reason) {
            this.reason = reason;
        }

        public String getReason() {
            return reason;
        }
    }
}

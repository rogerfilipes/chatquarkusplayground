package com.rogerfilipes.chatservice.command.handler;

import com.rogerfilipes.chatservice.command.ClientReply;
import com.rogerfilipes.chatservice.command.CommandHandler;
import com.rogerfilipes.chatservice.command.model.MarkRead;
import com.rogerfilipes.chatservice.messaging.ReceiptService;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class MarkReadHandler implements CommandHandler<MarkRead> {

    private final ReceiptService receipts;

    public MarkReadHandler(ReceiptService receipts) {
        this.receipts = receipts;
    }

    @Override
    public Class<MarkRead> commandType() {
        return MarkRead.class;
    }

    @Override
    public void handle(MarkRead cmd, ClientReply reply) {
        receipts.markRead(cmd.getUserId(), cmd.getConversationId(), cmd.getMessageId());
    }
}

package com.rogerfilipes.chatservice.command.handler;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;

import com.rogerfilipes.chatservice.command.ClientReply;
import com.rogerfilipes.chatservice.command.CommandHandler;
import com.rogerfilipes.chatservice.command.model.SendMessage;
import com.rogerfilipes.chatservice.event.ErrorEvent;
import com.rogerfilipes.chatservice.event.MessageAck;
import com.rogerfilipes.chatservice.event.MessageNew;
import com.rogerfilipes.chatservice.messaging.MessageService;
import com.rogerfilipes.chatservice.messaging.model.SendResult.Refused;
import com.rogerfilipes.chatservice.messaging.model.SendResult.Sent;
import com.rogerfilipes.chatservice.routing.RouterPublisher;

@ApplicationScoped
public class SendMessageHandler implements CommandHandler<SendMessage> {

    private final MessageService messages;
    private final RouterPublisher router;
    private final MeterRegistry meters;

    public SendMessageHandler(MessageService messages, RouterPublisher router, MeterRegistry meters) {
        this.messages = messages;
        this.router = router;
        this.meters = meters;
    }

    @Override
    public Class<SendMessage> commandType() {
        return SendMessage.class;
    }

    @Override
    public void handle(SendMessage cmd, ClientReply reply) {
        switch (messages.send(cmd.getUserId(), cmd.getConversationId(), cmd.getContent())) {
            case Refused refused -> {
                meters.counter("chat.messages.refused").increment();
                reply.send(new ErrorEvent(refused.getReason(), cmd.getClientMsgId()));
            }
            case Sent sent -> {
                meters.counter("chat.messages.sent").increment();
                MessageNew message = sent.getMessage();
                reply.send(new MessageAck(
                    cmd.getClientMsgId(), message.getMessageId(), cmd.getConversationId(), message.getSentAt()));
                // Publish only now that send()'s transaction has committed - the recipient's node
                // stamps delivered_at against these receipt rows, so they must be visible first.
                router.publish(message, sent.getRecipients());
            }
        }
    }
}

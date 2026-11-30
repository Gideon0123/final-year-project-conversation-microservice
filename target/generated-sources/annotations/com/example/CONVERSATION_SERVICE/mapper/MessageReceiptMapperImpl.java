package com.example.CONVERSATION_SERVICE.mapper;

import com.example.CONVERSATION_SERVICE.dto.MessageReceiptResponse;
import com.example.CONVERSATION_SERVICE.entity.Message;
import com.example.CONVERSATION_SERVICE.entity.MessageReceipt;
import java.time.LocalDateTime;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-10-06T12:30:47+0100",
    comments = "version: 1.6.3, compiler: javac, environment: Java 21.0.11 (Oracle Corporation)"
)
@Component
public class MessageReceiptMapperImpl implements MessageReceiptMapper {

    @Override
    public MessageReceiptResponse toResponse(MessageReceipt receipt) {
        if ( receipt == null ) {
            return null;
        }

        Long messageId = null;
        Long id = null;
        Long userId = null;
        LocalDateTime deliveredAt = null;
        LocalDateTime readAt = null;

        messageId = receiptMessageId( receipt );
        id = receipt.getId();
        userId = receipt.getUserId();
        deliveredAt = receipt.getDeliveredAt();
        readAt = receipt.getReadAt();

        MessageReceiptResponse messageReceiptResponse = new MessageReceiptResponse( id, messageId, userId, deliveredAt, readAt );

        return messageReceiptResponse;
    }

    private Long receiptMessageId(MessageReceipt messageReceipt) {
        Message message = messageReceipt.getMessage();
        if ( message == null ) {
            return null;
        }
        return message.getId();
    }
}

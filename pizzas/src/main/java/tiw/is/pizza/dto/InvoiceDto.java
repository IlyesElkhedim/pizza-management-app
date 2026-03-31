package tiw.is.pizza.dto;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import tiw.is.pizza.model.Invoice;

public record InvoiceDto(Long id, CommandDto commandDto) {
    public static InvoiceDto fromEntity(Invoice invoice) {
        return new InvoiceDto(invoice.getId(), CommandDto.fromEntity(invoice.getCommand()));
    }

    public static Invoice toEntity(InvoiceDto invoiceDto) {
        Invoice invoice = new Invoice(invoiceDto.id());
        invoice.setCommand(CommandDto.toEntity(invoiceDto.commandDto()));
        return  invoice;
    }

    public static String serialize(InvoiceDto invoiceDto) {
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            return objectMapper.writeValueAsString(invoiceDto);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    public static InvoiceDto deserialize(String json) {
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            return objectMapper.readValue(json, InvoiceDto.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}

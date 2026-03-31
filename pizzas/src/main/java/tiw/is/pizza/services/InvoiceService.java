package tiw.is.pizza.services;

import tiw.is.context.Context;
import tiw.is.pizza.dto.CommandDto;
import tiw.is.pizza.dto.InvoiceDto;
import tiw.is.pizza.entities.Command;
import tiw.is.pizza.model.Invoice;
import tiw.is.pizza.repositories.CommandRepository;
import tiw.is.pizza.repositories.InvoiceRepository;

import java.util.List;

public class InvoiceService {
    private final CommandRepository commandRepo;
    private final InvoiceRepository invoiceRepo;
    private static Long currentId = 0L;

    public InvoiceService(CommandRepository commandRepo, InvoiceRepository invoiceRepo) {
        this.commandRepo = commandRepo;
        this.invoiceRepo = invoiceRepo;
    }

    public InvoiceService(Context context) {
        this.commandRepo = (CommandRepository) context.lookup("/application/beans/CommandRepository");
        this.invoiceRepo = (InvoiceRepository) context.lookup("/application/beans/InvoiceRepository");
    }

    public InvoiceDto createInvoice(CommandDto commandDto) {
        Invoice invoice = new Invoice(currentId++);
        Command command = commandRepo.findById(commandDto.id());
        invoice.setCommand(command);
        invoiceRepo.saveInvoice(invoice);
        return InvoiceDto.fromEntity(invoice);
    }

    public String printInvoice(String id) {
        Invoice invoice = invoiceRepo.findById(Long.valueOf(id));
        return invoice.print();
    }

    public InvoiceDto getInvoice(String id) {
        return InvoiceDto.fromEntity(invoiceRepo.findById(Long.valueOf(id)));
    }

    public List<InvoiceDto> getAllInvoices() {
        return invoiceRepo.findAll().stream().map(InvoiceDto::fromEntity).toList();
    }
}

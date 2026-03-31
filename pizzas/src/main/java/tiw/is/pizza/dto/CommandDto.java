package tiw.is.pizza.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import tiw.is.pizza.entities.Command;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record CommandDto(Long id, String creation, CustomerDto customer, List<PizzaDto> pizzas, boolean ready, float price, String delivery) {
    public static final DateTimeFormatter CREATION_TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    public static final DateTimeFormatter DELIVERY_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss a");

    public static CommandDto fromEntity(Command command) {
        return new CommandDto(
                command.getId(),
                command.getCreationTime().format(CREATION_TIME_FORMATTER),
                CustomerDto.fromEntity(command.getCustomer()),
                command.getPizzas().stream().map(PizzaDto::fromEntity).toList(),
                command.isReady(),
                command.getPrice(),
                command.getDeliveryTime() == null ?
                        null :
                        command.getDeliveryTime().format(DELIVERY_TIME_FORMATTER)
        );
    }

    /**
     * Convertit un CommandDto en une entité Command.
     * <strong>Ne pas utiliser</strong> si l'instance doit être liée à une instance persistée en base.
     * L'id n'est pas copié, car il est généré par la base de données.
     * @return Une nouvelle instance de Command correspondant au DTO mais non persistée (dangling instance)
     */
    public static Command toEntity(CommandDto commandDto) {
        Command command = new Command(CustomerDto.toEntity(commandDto.customer));
        commandDto.pizzas.stream().map(PizzaDto::toEntity).forEach(command::addPizza);
        if(commandDto.delivery() != null) {
            command.setDeliveryTime(LocalDateTime.from(DELIVERY_TIME_FORMATTER.parse(commandDto.delivery())));
        }
        return command;
    }

    public static String serialize(CommandDto commandDto) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.writeValueAsString(commandDto);
        } catch (Exception e) {
            throw new RuntimeException("Error serializing CommandDto", e);
        }
    }
    public static CommandDto deserialize(String json) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.readValue(json, CommandDto.class);
        } catch (Exception e) {
            throw new RuntimeException("Error deserializing CommandDto", e);
        }
    }
}

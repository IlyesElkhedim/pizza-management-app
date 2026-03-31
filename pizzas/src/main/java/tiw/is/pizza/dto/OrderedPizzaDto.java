package tiw.is.pizza.dto;

public record OrderedPizzaDto(PizzaDto pizzaDto, Long commandId, String deliveryTime) {}

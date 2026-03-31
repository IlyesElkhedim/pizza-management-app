package tiw.is.pizza.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import tiw.is.pizza.entities.Ingredient;
import tiw.is.pizza.entities.Pizza;
import tiw.is.pizza.entities.PizzaBaseCreme;
import tiw.is.pizza.entities.PizzaBaseTomate;
import tiw.is.pizza.exceptions.NoSuchPizzaBaseException;

import java.util.List;

public record PizzaDto(int id, String name, String base, List<IngredientDto> ingredients, float price, boolean ready) {
    public static  PizzaDto fromEntity(Pizza pizza) {
        return new PizzaDto(
                pizza.getId(),
                pizza.getName(),
                pizza.getBase(),
                pizza.getIngredients().stream().map(IngredientDto::fromEntity).toList(),
                pizza.getPrice(),
                pizza.isReady()
        );
    }

    /**
     * Convertit un PizzaDto en une entité Pizza.
     * <strong>Ne pas utiliser</strong> si l'instance doit être liée à une instance persistée en base.
     * L'id n'est pas copié, car il est généré automatiquement.
     * @return Une nouvelle instance de Pizza correspondant au DTO mais non persistée (dangling instance)
     * @throws NoSuchPizzaBaseException Si la base de la pizza n'existe pas
     */
    public static Pizza toEntity(PizzaDto pizzaDto) {
        List<Ingredient> ingredients = pizzaDto.ingredients().stream().map(IngredientDto::toEntity).toList();
        // Note : il faut utiliser le constructeur name + ingredients, sinon le nom sera écrasé par l'ajout d'ingrédients
        Pizza pizza = switch (pizzaDto.base()) {
            case "crème" -> new PizzaBaseCreme(pizzaDto.name(), ingredients);
            case "tomate" -> new PizzaBaseTomate(pizzaDto.name(), ingredients);
            default -> throw new NoSuchPizzaBaseException(pizzaDto.base());
        };
        if (pizzaDto.ready) {
            pizza.setReady();
        }
        return pizza;
    }

    public static String serialize(PizzaDto pizzaDto) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.writeValueAsString(pizzaDto);
        } catch (Exception e) {
            throw new RuntimeException("Error serializing PizzaDto", e);
        }
    }
    public static PizzaDto deserialize(String json) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.readValue(json, PizzaDto.class);
        } catch (Exception e) {
            throw new RuntimeException("Error deserializing PizzaDto", e);
        }
    }
}

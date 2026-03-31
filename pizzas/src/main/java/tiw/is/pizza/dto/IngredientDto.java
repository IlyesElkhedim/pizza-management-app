package tiw.is.pizza.dto;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import tiw.is.pizza.entities.Ingredient;

/**
 * Un DTO pour les ingrédients.
 * Utile aussi pour sérialiser/désérialiser les ingrédients en JSON.
 * @param name Le nom de l'ingrédient
 * @param price Le prix de l'ingrédient
 */
public record IngredientDto(String name, float price) {
    public static IngredientDto fromEntity(Ingredient ingredient) {
        return new IngredientDto(ingredient.getName(), ingredient.getPrice());
    }

    /**
     * Convertit un IngredientDto en une entité Ingredient.
     * <strong>Ne pas utiliser</strong> si l'instance doit être liée à une instance persistée en base.
     * @return Une nouvelle instance de Ingredient correspondant au DTO mais non persistée (dangling instance)
     */
    public static Ingredient toEntity(IngredientDto ingredientDto) {
        return new Ingredient(ingredientDto.name(), ingredientDto.price());
    }

    public static String serialize(IngredientDto ingredientDto) {
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            return objectMapper.writeValueAsString(ingredientDto);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
    public static IngredientDto deserialize(String json) {
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            return objectMapper.readValue(json, IngredientDto.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}

package com.lume.backend.repository;

import com.lume.backend.entity.RecipeItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecipeItemRepository extends JpaRepository<RecipeItem, Long> {
    List<RecipeItem> findByRecipeId(Long recipeId);
    List<RecipeItem> findByIngredientId(Long ingredientId);
}

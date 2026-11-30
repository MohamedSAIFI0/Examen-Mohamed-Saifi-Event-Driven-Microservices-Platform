package saifi.net.orderflow.inventory.query.handlers;

import lombok.extern.slf4j.Slf4j;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import saifi.net.orderflow.inventory.common.events.CategoryCreatedEvent;
import saifi.net.orderflow.inventory.query.entities.Category;
import saifi.net.orderflow.inventory.query.repositories.CategoryRepository;

@Service
@Slf4j
@Transactional
public class CategoryEventHandler {

    private final CategoryRepository categoryRepository;

    public CategoryEventHandler(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @EventHandler
    public void on(CategoryCreatedEvent event) {
        log.info("Projection update: CategoryCreatedEvent for id: {}", event.getCategoryId());
        Category category = Category.builder()
                .id(event.getCategoryId())
                .name(event.getName())
                .description(event.getDescription())
                .build();
        categoryRepository.save(category);
    }
}

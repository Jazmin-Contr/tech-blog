package com.tech_blog.prod.domain.services.adapters;

import com.tech_blog.prod.application.dto.requests.posts.CreatePostRequest;
import com.tech_blog.prod.application.dto.requests.posts.UpdatePostRequest;
import com.tech_blog.prod.application.dto.responses.posts.PostResponse;
import com.tech_blog.prod.domain.services.ports.ICategoryServPort;
import com.tech_blog.prod.domain.services.ports.IPostServPort;
import com.tech_blog.prod.domain.services.ports.IUserServPort;
import com.tech_blog.prod.infrastructure.database.entities.PostEntity;
import com.tech_blog.prod.infrastructure.database.entities.UserEntity;
import com.tech_blog.prod.infrastructure.database.repositories.IPostRepository;
import com.tech_blog.prod.infrastructure.database.repositories.IUserRepository;
import com.tech_blog.prod.infrastructure.security.user.AuthUserDetails;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class PostServAdapter implements IPostServPort {

    // Inyección de dependencias
    private final IPostRepository iPostRepository;

    private final IUserServPort iUserServPort;
    private final ICategoryServPort iCategoryServPort;

    // Constructor
    public PostServAdapter(IPostRepository iPostRepository, IUserServPort iUserServPort, ICategoryServPort iCategoryServPort) {
        this.iPostRepository = iPostRepository;
        this.iUserServPort = iUserServPort;
        this.iCategoryServPort = iCategoryServPort;
    }

    // Implementación
    @Override
    public Page<PostResponse> paginatedListPostsByCategoryId(Long categoryId, String sort, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, auxiliaryResolveSort(sort));

        // Si el sort es "most_commented", usamos una query especial
        if (sort != null && sort.equalsIgnoreCase("most_commented")) {
            Page<PostEntity> result = (categoryId != null)
                    ? iPostRepository.findByCategoryIdOrderByCommentsCount(categoryId, PageRequest.of(page, size))
                    : iPostRepository.findAllOrderByCommentsCount(PageRequest.of(page, size));
            return result.map(this::auxiliaryPostEntityToResponse);
        }

        Page<PostEntity> result = (categoryId != null)
                ? iPostRepository.findByCategory_Id(categoryId, pageable)
                : iPostRepository.findAll(pageable);

        return result.map(this::auxiliaryPostEntityToResponse);
    }

    @Override
    public PostResponse getPostById(Long id) {
        return auxiliaryPostEntityToResponse(getPostEntityById(id));
    }

    @Override
    public PostResponse createPost(CreatePostRequest postRequest) {

        var user = iUserServPort.getUserEntityById(postRequest.userId());
        var category = iCategoryServPort.getCategoryEntityById(postRequest.categoryId());

        PostEntity postEntity = new PostEntity();
        postEntity.setTitle(postRequest.title().trim());
        postEntity.setContent(postRequest.content().trim());
        postEntity.setUser(user);
        postEntity.setCategory(category);
        postEntity.setIsFeatured(postRequest.isFeatured() != null && postRequest.isFeatured());
        postEntity.setCreatedAt(LocalDateTime.now());
        postEntity.setUpdatedAt(null);

        postEntity = iPostRepository.save(postEntity);
        return auxiliaryPostEntityToResponse(postEntity);
    }

    @Override
    public PostResponse updatePost(Long id, UpdatePostRequest postRequest, Authentication authentication) {
        UserEntity actor = getActorFromAuthentication(authentication);
        PostEntity postEntity = getPostEntityById(id);

        // Validar propiedad: solo el dueño o superadmin puede editar
        assertCanModifyPost(actor, postEntity);

        postEntity.setTitle(postRequest.title().trim());
        postEntity.setContent(postRequest.content().trim());
        if (postRequest.isFeatured() != null)
            postEntity.setIsFeatured(postRequest.isFeatured());
        postEntity.setUpdatedAt(LocalDateTime.now());

        postEntity = iPostRepository.save(postEntity);
        return auxiliaryPostEntityToResponse(postEntity);
    }

    @Override
    public void deletePost(Long id, Authentication authentication) {
        UserEntity actor = getActorFromAuthentication(authentication);
        PostEntity postEntity = getPostEntityById(id);

        // Validar propiedad: solo el dueño o superadmin puede eliminar
        assertCanModifyPost(actor, postEntity);

        iPostRepository.delete(postEntity);
    }

    @Override
    public PostEntity getPostEntityById(Long id) {
        return iPostRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Post not found: " + id));
    }

    // Métodos auxiliares
    private Sort auxiliaryResolveSort(String sort) {
        if (sort == null || sort.isBlank() || sort.equalsIgnoreCase("recent")) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        if (sort.equalsIgnoreCase("featured")) {
            return Sort.by(Sort.Direction.DESC, "isFeatured").and(Sort.by(Sort.Direction.DESC, "createdAt"));
        }
        return Sort.by(Sort.Direction.DESC, "createdAt");
    }

    private PostResponse auxiliaryPostEntityToResponse(PostEntity postEntity) {
        return new PostResponse(
                postEntity.getId(),
                postEntity.getTitle(),
                postEntity.getContent(),
                postEntity.getIsFeatured(),
                postEntity.getCreatedAt(),
                postEntity.getUpdatedAt(),
                postEntity.getUser().getId(),
                postEntity.getUser().getUsername(),
                postEntity.getCategory().getId(),
                postEntity.getCategory().getName()
        );
    }

    private UserEntity getActorFromAuthentication(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUserDetails principal)) {
            throw new IllegalArgumentException("Unauthenticated");
        }
        return principal.getUserEntity();
    }

    private void assertCanModifyPost(UserEntity actor, PostEntity post) {
        // Superadmin puede modificar cualquier post
        if (Boolean.TRUE.equals(actor.getIsSuperadmin())) {
            return;
        }
        // El dueño puede modificar su propio post
        if (post.getUser().getId().equals(actor.getId())) {
            return;
        }
        throw new IllegalArgumentException("Access denied: you can only modify your own posts");
    }
}
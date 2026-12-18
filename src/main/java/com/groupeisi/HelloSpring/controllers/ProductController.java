package com.groupeisi.HelloSpring.controllers;

import com.groupeisi.HelloSpring.config.OpenApiConfig;
import com.groupeisi.HelloSpring.dto.ErrorResponse;
import com.groupeisi.HelloSpring.dto.ProductRequest;
import com.groupeisi.HelloSpring.dto.ProductResponse;
import com.groupeisi.HelloSpring.services.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Produits", description = "Lecture : USER ou ADMIN. Ecriture : ADMIN uniquement.")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
@ApiResponse(responseCode = "401", description = "Token absent, invalide ou expire",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@ApiResponse(responseCode = "403", description = "Role insuffisant",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(summary = "Lister les produits (USER ou ADMIN)")
    @ApiResponse(responseCode = "200", description = "Liste des produits (tableau vide si aucun)")
    public List<ProductResponse> list() {
        return productService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un produit (USER ou ADMIN)")
    @ApiResponse(responseCode = "200", description = "Produit trouve")
    @ApiResponse(responseCode = "400", description = "Identifiant mal forme",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Produit inexistant",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ProductResponse get(@PathVariable Long id) {
        return productService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Creer un produit (ADMIN)")
    @ApiResponse(responseCode = "201", description = "Produit cree, en-tete Location renseigne")
    @ApiResponse(responseCode = "400", description = "Donnees invalides",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = productService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un produit (ADMIN)")
    @ApiResponse(responseCode = "200", description = "Produit modifie")
    @ApiResponse(responseCode = "400", description = "Donnees invalides ou identifiant mal forme",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Produit inexistant (un PUT ne cree rien)",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un produit (ADMIN)")
    @ApiResponse(responseCode = "204", description = "Produit supprime, sans corps")
    @ApiResponse(responseCode = "400", description = "Identifiant mal forme",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Produit inexistant",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

package com.video.backend.video_backend.controller;

import com.video.backend.video_backend.dto.ImageAlbumDetailResponse;
import com.video.backend.video_backend.dto.ImageAlbumMoverRequest;
import com.video.backend.video_backend.dto.ImageAlbumOrdenRequest;
import com.video.backend.video_backend.dto.ImageAlbumPortadaRequest;
import com.video.backend.video_backend.dto.ImageAlbumSummaryResponse;
import com.video.backend.video_backend.dto.ImageAlbumTituloRequest;
import com.video.backend.video_backend.service.ImageAlbumService;
import com.video.backend.video_backend.util.EstadoAlbum;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/image-albums")
@RequiredArgsConstructor
public class ImageAlbumController {

    private final ImageAlbumService service;

    @GetMapping
    public ResponseEntity<Page<ImageAlbumSummaryResponse>> listar(
            @RequestParam EstadoAlbum estado,
            @RequestParam(required = false) Integer tagId,
            Pageable pageable) {
        return ResponseEntity.ok(service.listar(estado, tagId, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ImageAlbumDetailResponse> obtener(@PathVariable Integer id) {
        return ResponseEntity.ok(service.obtener(id));
    }

    @PatchMapping("/{id}/confirmar")
    public ResponseEntity<ImageAlbumDetailResponse> confirmar(@PathVariable Integer id) {
        return ResponseEntity.ok(service.confirmar(id));
    }

    @PatchMapping("/{id}/rechazar")
    public ResponseEntity<Void> rechazar(@PathVariable Integer id) {
        service.rechazar(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/orden")
    public ResponseEntity<ImageAlbumDetailResponse> reordenar(
            @PathVariable Integer id,
            @RequestBody ImageAlbumOrdenRequest request) {
        return ResponseEntity.ok(service.reordenar(id, request.imageIds()));
    }

    @PatchMapping("/{id}/titulo")
    public ResponseEntity<ImageAlbumDetailResponse> cambiarTitulo(
            @PathVariable Integer id,
            @RequestBody ImageAlbumTituloRequest request) {
        return ResponseEntity.ok(service.cambiarTitulo(id, request.titulo()));
    }

    @PatchMapping("/{id}/portada")
    public ResponseEntity<ImageAlbumDetailResponse> cambiarPortada(
            @PathVariable Integer id,
            @RequestBody ImageAlbumPortadaRequest request) {
        return ResponseEntity.ok(service.cambiarPortada(id, request.imageId()));
    }

    @PatchMapping("/{id}/miembros/{imageId}/aceptar")
    public ResponseEntity<ImageAlbumDetailResponse> aceptarMiembro(
            @PathVariable Integer id,
            @PathVariable Integer imageId) {
        return ResponseEntity.ok(service.aceptarMiembro(id, imageId));
    }

    @PatchMapping("/{id}/miembros/{imageId}/rechazar")
    public ResponseEntity<ImageAlbumDetailResponse> rechazarMiembro(
            @PathVariable Integer id,
            @PathVariable Integer imageId) {
        return ResponseEntity.ok(service.rechazarMiembro(id, imageId));
    }

    @PatchMapping("/{id}/miembros/{imageId}/mover")
    public ResponseEntity<ImageAlbumDetailResponse> moverMiembro(
            @PathVariable Integer id,
            @PathVariable Integer imageId,
            @RequestBody ImageAlbumMoverRequest request) {
        return ResponseEntity.ok(service.moverMiembro(id, imageId, request.albumDestinoId()));
    }
}

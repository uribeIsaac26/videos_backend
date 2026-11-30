package com.video.backend.video_backend.dto;

import com.video.backend.video_backend.util.EstadoAlbum;

import java.time.LocalDateTime;
import java.util.List;

public record ImageAlbumDetailResponse(
        Integer id,
        String titulo,
        Integer tagId,
        String tagName,
        EstadoAlbum estado,
        Integer portadaImageId,
        String portadaUrl,
        Float cohesion,
        Integer totalImagenes,
        Integer pendientes,
        LocalDateTime dateCreation,
        List<ImageAlbumMemberResponse> miembros
) {
}

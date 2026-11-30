package com.video.backend.video_backend.dto;

import com.video.backend.video_backend.util.EstadoAlbum;

public record ImageAlbumMemberResponse(
        Integer imageId,
        String imageUrl,
        String title,
        Integer orden,
        Float similitud,
        EstadoAlbum estado
) {
}

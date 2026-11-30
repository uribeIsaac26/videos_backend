package com.video.backend.video_backend.mapper;

import com.video.backend.video_backend.dto.ImageAlbumDetailResponse;
import com.video.backend.video_backend.dto.ImageAlbumMemberResponse;
import com.video.backend.video_backend.dto.ImageAlbumSummaryResponse;
import com.video.backend.video_backend.entity.ImageAlbum;
import com.video.backend.video_backend.entity.ImageAlbumMember;
import com.video.backend.video_backend.util.EstadoAlbum;
import org.mapstruct.Mapper;

import java.util.Comparator;
import java.util.List;

/**
 * Solo expone miembros no rechazados: los RECHAZADO son memoria interna para el clasificador.
 */
@Mapper(componentModel = "spring")
public interface ImageAlbumMapper {

    default ImageAlbumMemberResponse toMemberResponse(ImageAlbumMember member) {
        Integer imageId = member.getImage().getId();
        return new ImageAlbumMemberResponse(
                imageId,
                imageUrl(imageId),
                member.getImage().getTitle(),
                member.getOrden(),
                member.getSimilitud(),
                member.getEstado()
        );
    }

    default ImageAlbumSummaryResponse toSummary(ImageAlbum album) {
        List<ImageAlbumMember> activos = miembrosActivos(album);
        Integer portadaId = album.getPortada() != null ? album.getPortada().getId() : null;
        return new ImageAlbumSummaryResponse(
                album.getId(),
                album.getTitulo(),
                album.getTag().getId(),
                album.getTag().getName(),
                album.getEstado(),
                portadaId,
                portadaId != null ? imageUrl(portadaId) : null,
                album.getCohesion(),
                activos.size(),
                contarPendientes(activos),
                album.getDateCreation()
        );
    }

    default ImageAlbumDetailResponse toDetail(ImageAlbum album) {
        List<ImageAlbumMember> activos = miembrosActivos(album);
        Integer portadaId = album.getPortada() != null ? album.getPortada().getId() : null;
        return new ImageAlbumDetailResponse(
                album.getId(),
                album.getTitulo(),
                album.getTag().getId(),
                album.getTag().getName(),
                album.getEstado(),
                portadaId,
                portadaId != null ? imageUrl(portadaId) : null,
                album.getCohesion(),
                activos.size(),
                contarPendientes(activos),
                album.getDateCreation(),
                activos.stream().map(this::toMemberResponse).toList()
        );
    }

    private static List<ImageAlbumMember> miembrosActivos(ImageAlbum album) {
        return album.getMiembros().stream()
                .filter(m -> m.getEstado() != EstadoAlbum.RECHAZADO)
                .sorted(Comparator.comparing(ImageAlbumMember::getOrden,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private static int contarPendientes(List<ImageAlbumMember> activos) {
        return (int) activos.stream().filter(m -> m.getEstado() == EstadoAlbum.PENDIENTE).count();
    }

    private static String imageUrl(Integer imageId) {
        return "/api/images/" + imageId + "/image";
    }
}

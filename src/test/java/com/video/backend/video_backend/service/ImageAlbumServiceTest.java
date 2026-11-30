package com.video.backend.video_backend.service;

import com.video.backend.video_backend.entity.Image;
import com.video.backend.video_backend.entity.ImageAlbum;
import com.video.backend.video_backend.entity.ImageAlbumMember;
import com.video.backend.video_backend.entity.Tag;
import com.video.backend.video_backend.mapper.ImageAlbumMapper;
import com.video.backend.video_backend.repository.ImageAlbumMemberRepository;
import com.video.backend.video_backend.repository.ImageAlbumRepository;
import com.video.backend.video_backend.util.EstadoAlbum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageAlbumServiceTest {

    @Mock
    private ImageAlbumRepository albumRepository;

    @Mock
    private ImageAlbumMemberRepository memberRepository;

    private ImageAlbumService service;

    @BeforeEach
    void setUp() {
        // Mapper sin implementacion generada: solo tiene metodos default.
        ImageAlbumMapper mapper = new ImageAlbumMapper() { };
        service = new ImageAlbumService(albumRepository, memberRepository, mapper);
    }

    @Test
    void confirmarCambiaAlbumYMiembrosPendientes() {
        ImageAlbum album = album(1, 10, EstadoAlbum.PENDIENTE, 100, 101);
        album.getMiembros().get(1).setEstado(EstadoAlbum.RECHAZADO);
        when(albumRepository.findById(1)).thenReturn(Optional.of(album));

        service.confirmar(1);

        assertThat(album.getEstado()).isEqualTo(EstadoAlbum.CONFIRMADO);
        assertThat(album.getMiembros().get(0).getEstado()).isEqualTo(EstadoAlbum.CONFIRMADO);
        assertThat(album.getMiembros().get(1).getEstado()).isEqualTo(EstadoAlbum.RECHAZADO);
    }

    @Test
    void reordenarRechazaListaIncompleta() {
        ImageAlbum album = album(1, 10, EstadoAlbum.PENDIENTE, 100, 101, 102);
        when(albumRepository.findById(1)).thenReturn(Optional.of(album));

        assertThatThrownBy(() -> service.reordenar(1, List.of(102, 100)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reordenarAplicaNuevoOrden() {
        ImageAlbum album = album(1, 10, EstadoAlbum.PENDIENTE, 100, 101, 102);
        when(albumRepository.findById(1)).thenReturn(Optional.of(album));

        var detalle = service.reordenar(1, List.of(102, 100, 101));

        assertThat(detalle.miembros()).extracting("imageId").containsExactly(102, 100, 101);
    }

    @Test
    void rechazarMiembroDejaOrdenContiguoYReasignaPortada() {
        ImageAlbum album = album(1, 10, EstadoAlbum.CONFIRMADO, 100, 101, 102);
        album.setPortada(album.getMiembros().get(0).getImage());
        when(albumRepository.findById(1)).thenReturn(Optional.of(album));

        var detalle = service.rechazarMiembro(1, 100);

        assertThat(detalle.miembros()).extracting("imageId").containsExactly(101, 102);
        assertThat(detalle.miembros()).extracting("orden").containsExactly(0, 1);
        assertThat(detalle.portadaImageId()).isEqualTo(101);
    }

    @Test
    void moverMiembroRechazaAlbumDeOtroTag() {
        ImageAlbum origen = album(1, 10, EstadoAlbum.PENDIENTE, 100, 101);
        ImageAlbum destino = album(2, 20, EstadoAlbum.PENDIENTE, 200);
        when(albumRepository.findById(1)).thenReturn(Optional.of(origen));
        when(albumRepository.findById(2)).thenReturn(Optional.of(destino));

        assertThatThrownBy(() -> service.moverMiembro(1, 100, 2))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static ImageAlbum album(int id, int tagId, EstadoAlbum estado, int... imageIds) {
        Tag tag = new Tag();
        tag.setId(tagId);
        tag.setName("tag-" + tagId);

        ImageAlbum album = new ImageAlbum();
        album.setId(id);
        album.setTag(tag);
        album.setEstado(estado);
        for (int i = 0; i < imageIds.length; i++) {
            Image image = new Image();
            image.setId(imageIds[i]);
            image.setTitle("img-" + imageIds[i]);

            ImageAlbumMember member = new ImageAlbumMember();
            member.setAlbum(album);
            member.setImage(image);
            member.setOrden(i);
            member.setEstado(estado == EstadoAlbum.CONFIRMADO ? EstadoAlbum.CONFIRMADO : EstadoAlbum.PENDIENTE);
            album.getMiembros().add(member);
        }
        return album;
    }
}

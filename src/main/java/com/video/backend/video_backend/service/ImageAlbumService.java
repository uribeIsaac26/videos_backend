package com.video.backend.video_backend.service;

import com.video.backend.video_backend.dto.ImageAlbumDetailResponse;
import com.video.backend.video_backend.dto.ImageAlbumSummaryResponse;
import com.video.backend.video_backend.entity.Image;
import com.video.backend.video_backend.entity.ImageAlbum;
import com.video.backend.video_backend.entity.ImageAlbumMember;
import com.video.backend.video_backend.entity.Tag;
import com.video.backend.video_backend.excepcion.ImageAlbumNotFoundException;
import com.video.backend.video_backend.mapper.ImageAlbumMapper;
import com.video.backend.video_backend.repository.ImageAlbumMemberRepository;
import com.video.backend.video_backend.repository.ImageAlbumRepository;
import com.video.backend.video_backend.util.EstadoAlbum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reglas de estado de los albumes de imagenes. Invariantes que comparte con el clasificador
 * (generar_albumes.py):
 * - una imagen tiene como maximo una membresia no RECHAZADO;
 * - el orden de los miembros no rechazados es contiguo desde 0;
 * - los miembros RECHAZADO se conservan para que el clasificador no vuelva a proponer la imagen a ese album.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ImageAlbumService {

    private static final int MAX_TITULO = 255;

    private final ImageAlbumRepository albumRepository;
    private final ImageAlbumMemberRepository memberRepository;
    private final ImageAlbumMapper mapper;

    @Transactional(readOnly = true)
    public Page<ImageAlbumSummaryResponse> listar(EstadoAlbum estado, Integer tagId, Pageable pageable) {
        Page<ImageAlbum> albums = tagId == null
                ? albumRepository.findByEstado(estado, pageable)
                : albumRepository.findByEstadoAndTag_Id(estado, tagId, pageable);
        return albums.map(mapper::toSummary);
    }

    @Transactional(readOnly = true)
    public ImageAlbumDetailResponse obtener(Integer id) {
        return mapper.toDetail(buscarAlbum(id));
    }

    @Transactional
    public ImageAlbumDetailResponse confirmar(Integer id) {
        ImageAlbum album = buscarAlbum(id);
        if (album.getEstado() == EstadoAlbum.RECHAZADO) {
            throw new IllegalArgumentException("No se puede confirmar un album rechazado");
        }
        album.setEstado(EstadoAlbum.CONFIRMADO);
        album.getMiembros().stream()
                .filter(m -> m.getEstado() == EstadoAlbum.PENDIENTE)
                .forEach(m -> m.setEstado(EstadoAlbum.CONFIRMADO));
        return mapper.toDetail(album);
    }

    @Transactional
    public void rechazar(Integer id) {
        ImageAlbum album = buscarAlbum(id);
        album.setEstado(EstadoAlbum.RECHAZADO);
    }

    @Transactional
    public ImageAlbumDetailResponse reordenar(Integer id, List<Integer> imageIds) {
        ImageAlbum album = buscarAlbumEditable(id);
        if (imageIds == null) {
            throw new IllegalArgumentException("La lista de imagenes es obligatoria");
        }
        Map<Integer, ImageAlbumMember> activos = miembrosActivos(album).stream()
                .collect(Collectors.toMap(m -> m.getImage().getId(), Function.identity()));
        Set<Integer> recibidos = new HashSet<>(imageIds);
        if (recibidos.size() != imageIds.size() || !recibidos.equals(activos.keySet())) {
            throw new IllegalArgumentException("El nuevo orden debe incluir exactamente las imagenes del album, sin repetir");
        }
        for (int i = 0; i < imageIds.size(); i++) {
            activos.get(imageIds.get(i)).setOrden(i);
        }
        return mapper.toDetail(album);
    }

    @Transactional
    public ImageAlbumDetailResponse cambiarTitulo(Integer id, String titulo) {
        ImageAlbum album = buscarAlbumEditable(id);
        String limpio = titulo == null ? null : titulo.trim();
        if (limpio != null && limpio.isEmpty()) {
            limpio = null;
        }
        if (limpio != null && limpio.length() > MAX_TITULO) {
            throw new IllegalArgumentException("El titulo no puede superar " + MAX_TITULO + " caracteres");
        }
        album.setTitulo(limpio);
        return mapper.toDetail(album);
    }

    @Transactional
    public ImageAlbumDetailResponse cambiarPortada(Integer id, Integer imageId) {
        ImageAlbum album = buscarAlbumEditable(id);
        ImageAlbumMember miembro = buscarMiembroActivo(album, imageId);
        album.setPortada(miembro.getImage());
        return mapper.toDetail(album);
    }

    @Transactional
    public ImageAlbumDetailResponse aceptarMiembro(Integer id, Integer imageId) {
        ImageAlbum album = buscarAlbumEditable(id);
        ImageAlbumMember miembro = buscarMiembroActivo(album, imageId);
        miembro.setEstado(EstadoAlbum.CONFIRMADO);
        return mapper.toDetail(album);
    }

    @Transactional
    public ImageAlbumDetailResponse rechazarMiembro(Integer id, Integer imageId) {
        ImageAlbum album = buscarAlbumEditable(id);
        ImageAlbumMember miembro = buscarMiembroActivo(album, imageId);
        miembro.setEstado(EstadoAlbum.RECHAZADO);
        miembro.setOrden(null);
        normalizarOrdenYPortada(album);
        return mapper.toDetail(album);
    }

    @Transactional
    public ImageAlbumDetailResponse moverMiembro(Integer id, Integer imageId, Integer albumDestinoId) {
        if (albumDestinoId == null) {
            throw new IllegalArgumentException("El album destino es obligatorio");
        }
        if (Objects.equals(id, albumDestinoId)) {
            throw new IllegalArgumentException("El album destino debe ser distinto al de origen");
        }
        ImageAlbum origen = buscarAlbumEditable(id);
        ImageAlbum destino = buscarAlbum(albumDestinoId);
        if (destino.getEstado() == EstadoAlbum.RECHAZADO) {
            throw new IllegalArgumentException("No se puede mover una imagen a un album rechazado");
        }
        ImageAlbumMember miembroOrigen = buscarMiembroActivo(origen, imageId);
        if (!Objects.equals(origen.getTag().getId(), destino.getTag().getId())) {
            cambiarTagDeImagen(miembroOrigen.getImage(), origen.getTag(), destino.getTag());
        }
        miembroOrigen.setEstado(EstadoAlbum.RECHAZADO);
        miembroOrigen.setOrden(null);
        normalizarOrdenYPortada(origen);

        int siguienteOrden = miembrosActivos(destino).size();
        ImageAlbumMember miembroDestino = destino.getMiembros().stream()
                .filter(m -> Objects.equals(m.getImage().getId(), imageId))
                .findFirst()
                .orElseGet(() -> {
                    ImageAlbumMember nuevo = new ImageAlbumMember();
                    nuevo.setAlbum(destino);
                    nuevo.setImage(miembroOrigen.getImage());
                    nuevo.setSimilitud(miembroOrigen.getSimilitud());
                    destino.getMiembros().add(nuevo);
                    return nuevo;
                });
        miembroDestino.setEstado(EstadoAlbum.CONFIRMADO);
        miembroDestino.setOrden(siguienteOrden);
        if (destino.getPortada() == null) {
            destino.setPortada(miembroDestino.getImage());
        }

        albumRepository.save(destino);
        return mapper.toDetail(destino);
    }

    /**
     * Borrado en cascada antes de eliminar una imagen: borra todas sus filas de miembro (cualquier estado,
     * incluido el album de sueltas) y la quita como portada, con sentencias directas en la BD (no depende del
     * orden de flush de Hibernate ni de que la portada sea miembro). Luego, en cada album afectado:
     * sin filas → se elimina; con filas → orden contiguo y portada = primer miembro activo si quedo vacia.
     */
    @Transactional
    public void quitarImagenDeAlbumes(Integer imageId) {
        Set<Integer> afectados = new HashSet<>(memberRepository.findAlbumIdsByImageId(imageId));
        afectados.addAll(albumRepository.findIdsByPortadaId(imageId));
        if (afectados.isEmpty()) {
            return;
        }

        int filas = memberRepository.deleteByImageId(imageId);
        albumRepository.clearPortada(imageId);
        log.info("Imagen {}: {} fila(s) de album borradas, {} album(es) afectados", imageId, filas, afectados.size());

        for (Integer albumId : afectados) {
            albumRepository.findById(albumId).ifPresent(album -> {
                if (album.getMiembros().isEmpty()) {
                    albumRepository.delete(album);
                    log.info("Album {} eliminado: se quedo sin imagenes", albumId);
                } else {
                    normalizarOrdenYPortada(album);
                }
            });
        }
        albumRepository.flush();
    }

    /**
     * Mover entre albumes de distinto tag: la imagen gana el tag del destino y pierde el del origen
     * (conserva los demas). Se compara por id porque Tag usa equals de todos sus campos.
     */
    private void cambiarTagDeImagen(Image image, Tag tagOrigen, Tag tagDestino) {
        image.getTags().removeIf(t -> Objects.equals(t.getId(), tagOrigen.getId()));
        boolean yaTieneDestino = image.getTags().stream()
                .anyMatch(t -> Objects.equals(t.getId(), tagDestino.getId()));
        if (!yaTieneDestino) {
            image.getTags().add(tagDestino);
        }
        log.info("Imagen {} movida de tag {} a tag {}", image.getId(), tagOrigen.getId(), tagDestino.getId());
    }

    private void normalizarOrdenYPortada(ImageAlbum album) {
        List<ImageAlbumMember> activos = miembrosActivos(album);
        for (int i = 0; i < activos.size(); i++) {
            activos.get(i).setOrden(i);
        }
        boolean portadaValida = album.getPortada() != null && activos.stream()
                .anyMatch(m -> Objects.equals(m.getImage().getId(), album.getPortada().getId()));
        if (!portadaValida) {
            album.setPortada(activos.isEmpty() ? null : activos.get(0).getImage());
        }
    }

    private List<ImageAlbumMember> miembrosActivos(ImageAlbum album) {
        return album.getMiembros().stream()
                .filter(m -> m.getEstado() != EstadoAlbum.RECHAZADO)
                .sorted(Comparator.comparing(ImageAlbumMember::getOrden,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private ImageAlbumMember buscarMiembroActivo(ImageAlbum album, Integer imageId) {
        return album.getMiembros().stream()
                .filter(m -> m.getEstado() != EstadoAlbum.RECHAZADO)
                .filter(m -> Objects.equals(m.getImage().getId(), imageId))
                .findFirst()
                .orElseThrow(() -> new ImageAlbumNotFoundException("La imagen no pertenece al album"));
    }

    private ImageAlbum buscarAlbum(Integer id) {
        return albumRepository.findById(id).orElseThrow(ImageAlbumNotFoundException::new);
    }

    private ImageAlbum buscarAlbumEditable(Integer id) {
        ImageAlbum album = buscarAlbum(id);
        if (album.getEstado() == EstadoAlbum.RECHAZADO) {
            throw new IllegalArgumentException("El album esta rechazado y no se puede modificar");
        }
        return album;
    }
}

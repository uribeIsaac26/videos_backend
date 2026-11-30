package com.video.backend.video_backend.repository;

import com.video.backend.video_backend.entity.ImageAlbum;
import com.video.backend.video_backend.util.EstadoAlbum;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ImageAlbumRepository extends JpaRepository<ImageAlbum, Integer> {
    Page<ImageAlbum> findByEstado(EstadoAlbum estado, Pageable pageable);

    Page<ImageAlbum> findByEstadoAndTag_Id(EstadoAlbum estado, Integer tagId, Pageable pageable);

    @Query("SELECT a.id FROM ImageAlbum a WHERE a.portada.id = :imageId")
    List<Integer> findIdsByPortadaId(@Param("imageId") Integer imageId);

    /** Quita la imagen como portada de todos los albumes, directo en la BD. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE ImageAlbum a SET a.portada = null WHERE a.portada.id = :imageId")
    int clearPortada(@Param("imageId") Integer imageId);
}

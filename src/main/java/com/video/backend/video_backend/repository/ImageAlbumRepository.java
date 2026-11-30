package com.video.backend.video_backend.repository;

import com.video.backend.video_backend.entity.ImageAlbum;
import com.video.backend.video_backend.util.EstadoAlbum;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ImageAlbumRepository extends JpaRepository<ImageAlbum, Integer> {
    Page<ImageAlbum> findByEstado(EstadoAlbum estado, Pageable pageable);

    Page<ImageAlbum> findByEstadoAndTag_Id(EstadoAlbum estado, Integer tagId, Pageable pageable);
}

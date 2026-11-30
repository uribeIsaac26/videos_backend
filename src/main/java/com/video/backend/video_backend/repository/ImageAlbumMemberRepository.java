package com.video.backend.video_backend.repository;

import com.video.backend.video_backend.entity.ImageAlbumMember;
import com.video.backend.video_backend.util.EstadoAlbum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ImageAlbumMemberRepository extends JpaRepository<ImageAlbumMember, Integer> {

    @Query("SELECT m FROM ImageAlbumMember m WHERE m.image.id = :imageId")
    List<ImageAlbumMember> findByImageId(@Param("imageId") Integer imageId);

    @Query("SELECT DISTINCT m.album.id FROM ImageAlbumMember m WHERE m.image.id = :imageId")
    List<Integer> findAlbumIdsByImageId(@Param("imageId") Integer imageId);

    /** Borra todas las filas de la imagen (cualquier estado) directo en la BD. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM ImageAlbumMember m WHERE m.image.id = :imageId")
    int deleteByImageId(@Param("imageId") Integer imageId);

    @Query("SELECT COUNT(m) > 0 FROM ImageAlbumMember m " +
            "WHERE m.image.id = :imageId AND m.estado <> :estado AND m.album.id <> :albumId")
    boolean existsActivaEnOtroAlbum(@Param("imageId") Integer imageId,
                                    @Param("albumId") Integer albumId,
                                    @Param("estado") EstadoAlbum estadoExcluido);
}

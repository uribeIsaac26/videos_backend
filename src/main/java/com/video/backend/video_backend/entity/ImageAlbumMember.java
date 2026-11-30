package com.video.backend.video_backend.entity;

import com.video.backend.video_backend.util.EstadoAlbum;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Imagen dentro de un album. Los miembros RECHAZADO se conservan para que el clasificador no
 * vuelva a proponer la imagen a ese album; el orden solo es contiguo entre los no rechazados.
 */
@Entity
@Table(name = "image_album_member",
        uniqueConstraints = @UniqueConstraint(columnNames = {"album_id", "image_id"}))
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ImageAlbumMember {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "album_id", nullable = false)
    private ImageAlbum album;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "image_id", nullable = false)
    private Image image;

    @Column(name = "orden")
    private Integer orden;

    @Column(name = "similitud")
    private Float similitud;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoAlbum estado = EstadoAlbum.PENDIENTE;

    @Column(name = "date_creation")
    private LocalDateTime dateCreation;

    @PrePersist
    protected void onCreate() {
        if (dateCreation == null) {
            dateCreation = LocalDateTime.now();
        }
    }
}

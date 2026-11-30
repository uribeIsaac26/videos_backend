package com.video.backend.video_backend.entity;

import com.video.backend.video_backend.util.EstadoAlbum;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Album de imagenes de una misma sesion. Lo crea el clasificador (generar_albumes.py) en estado
 * PENDIENTE y el usuario lo confirma o rechaza desde el frontend.
 */
@Entity
@Table(name = "image_album")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ImageAlbum {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tag_id", nullable = false)
    private Tag tag;

    @Column(name = "titulo")
    private String titulo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "portada_image_id")
    private Image portada;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoAlbum estado = EstadoAlbum.PENDIENTE;

    @Column(name = "cohesion")
    private Float cohesion;

    @Column(name = "date_creation")
    private LocalDateTime dateCreation;

    @OneToMany(mappedBy = "album", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("orden ASC")
    private List<ImageAlbumMember> miembros = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (dateCreation == null) {
            dateCreation = LocalDateTime.now();
        }
    }
}

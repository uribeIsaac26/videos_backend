package com.video.backend.video_backend.excepcion;

public class ImageAlbumNotFoundException extends RuntimeException {
    public ImageAlbumNotFoundException() {
        super("Album no encontrado");
    }

    public ImageAlbumNotFoundException(String message) {
        super(message);
    }
}

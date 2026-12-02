package com.bancotiempo.pasaportesaberes.application.port.out;

public interface AlmacenFotosPerfil {
    String guardarFotoPerfil(Long usuarioId, byte[] contenido, String tipoContenido);

    String crearUrlFirmada(String rutaObjeto);

    void eliminarFotoPerfil(Long usuarioId, String rutaObjeto);
}

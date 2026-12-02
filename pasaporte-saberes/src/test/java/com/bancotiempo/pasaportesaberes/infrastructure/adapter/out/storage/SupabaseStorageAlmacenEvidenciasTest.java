package com.bancotiempo.pasaportesaberes.infrastructure.adapter.out.storage;

import com.bancotiempo.pasaportesaberes.application.ErrorAplicacionException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SupabaseStorageAlmacenEvidenciasTest {
    @Test
    void rechazaImagenSinFirmaValidaAntesDeEnviarLaSolicitud() {
        SupabaseStorageAlmacenEvidencias almacen =
                new SupabaseStorageAlmacenEvidencias(
                        "https://example.supabase.co",
                        "evidencias",
                        "clave-no-usada-en-la-prueba",
                        1024
                );

        assertThrows(ErrorAplicacionException.class, () -> almacen.guardar(
                17L,
                new byte[]{1, 2, 3},
                "image/jpeg"
        ));
    }

    @Test
    void rechazaFotoDePerfilSinFirmaValida() {
        SupabaseStorageAlmacenEvidencias almacen =
                new SupabaseStorageAlmacenEvidencias(
                        "https://example.supabase.co",
                        "evidencias",
                        "clave-no-usada-en-la-prueba",
                        1024
                );

        assertThrows(ErrorAplicacionException.class, () -> almacen.guardarFotoPerfil(
                17L,
                new byte[]{1, 2, 3},
                "image/jpeg"
        ));
    }

    @Test
    void informaCuandoFaltaConfigurarElAlmacenamientoDeFotos() {
        SupabaseStorageAlmacenEvidencias almacen =
                new SupabaseStorageAlmacenEvidencias("", "evidencias", "", 1024);

        ErrorAplicacionException exception = assertThrows(
                ErrorAplicacionException.class,
                () -> almacen.guardarFotoPerfil(
                17L,
                new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF},
                "image/jpeg"
                )
        );
        assertEquals("Falta configurar SUPABASE_URL", exception.getMessage());
    }
}

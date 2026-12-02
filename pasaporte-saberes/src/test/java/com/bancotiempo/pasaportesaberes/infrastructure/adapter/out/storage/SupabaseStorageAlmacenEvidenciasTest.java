package com.bancotiempo.pasaportesaberes.infrastructure.adapter.out.storage;

import com.bancotiempo.pasaportesaberes.application.ErrorAplicacionException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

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

    @Test
    void noPermiteEliminarUnaFotoDeOtroUsuario() {
        SupabaseStorageAlmacenEvidencias almacen =
                new SupabaseStorageAlmacenEvidencias(
                        "https://example.supabase.co",
                        "evidencias",
                        "clave-no-usada-en-la-prueba",
                        1024
                );

        assertThrows(IllegalArgumentException.class, () ->
                almacen.eliminarFotoPerfil(
                        42L,
                        "perfiles/17/foto.png"
                )
        );
    }

    @Test
    void eliminaElObjetoAnteriorDelBucketDePerfiles() throws IOException {
        AtomicReference<String> metodo = new AtomicReference<>();
        AtomicReference<String> cuerpo = new AtomicReference<>();
        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/storage/v1/object/evidencias", exchange -> {
            metodo.set(exchange.getRequestMethod());
            cuerpo.set(new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            ));
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        servidor.start();

        try {
            SupabaseStorageAlmacenEvidencias almacen =
                    new SupabaseStorageAlmacenEvidencias(
                            "http://127.0.0.1:" + servidor.getAddress().getPort(),
                            "evidencias",
                            "clave-no-usada-en-la-prueba",
                            1024
                    );

            almacen.eliminarFotoPerfil(
                    42L,
                    "perfiles/42/22222222-2222-4222-8222-222222222222.png"
            );

            assertEquals("DELETE", metodo.get());
            assertEquals(
                    "{\"prefixes\":[\"perfiles/42/22222222-2222-4222-8222-222222222222.png\"]}",
                    cuerpo.get()
            );
        } finally {
            servidor.stop(0);
        }
    }
}

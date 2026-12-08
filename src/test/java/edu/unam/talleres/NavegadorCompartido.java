package edu.unam.talleres;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;

/**
 * ADR-013 e): una única instancia perezosa y thread-safe de {@link Playwright} y
 * del navegador Chromium para toda la suite de pruebas {@code *IT}. Cada prueba
 * conserva su propio {@code BrowserContext} y {@code Page}.
 */
final class NavegadorCompartido {

    private NavegadorCompartido() {
    }

    static Browser navegador() {
        return Inicializacion.NAVEGADOR;
    }

    private static final class Inicializacion {

        private static final Playwright PLAYWRIGHT = Playwright.create();

        private static final Browser NAVEGADOR = iniciar();

        private static Browser iniciar() {
            Browser navegador = PLAYWRIGHT.chromium()
                    .launch(new BrowserType.LaunchOptions().setHeadless(true));
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                navegador.close();
                PLAYWRIGHT.close();
            }, "cierre-chromium-compartido"));
            return navegador;
        }
    }
}
